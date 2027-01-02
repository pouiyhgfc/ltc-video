package nl.ltc.deel

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.PackageManager.ApplicationInfoFlags
import android.content.pm.PackageManager.PackageInfoFlags
import androidx.core.content.FileProvider
import androidx.core.content.edit
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Eigen naam, zodat hij niet botst met een FileProvider van de app zelf. Deelt alleen de map met de gedownloade update. */
class UpdateBestanden : FileProvider()

/** [nieuw]: nieuwer dan deze app. [gekeken]: wanneer het kijken voor het laatst lukte, of 0. [deel]: 0 tot 1 tijdens het downloaden, anders null. */
data class UpdateStand(val aan: Boolean, val gekeken: Long = 0, val nieuw: Uitgave? = null, val kijkt: Boolean = false, val deel: Float? = null, val melding: String? = null)

/**
 * Updates vanuit de app zelf. Kijkt hooguit één keer per dag op GitHub, en installeert alleen als jij dat kiest.
 * Gaat er iets mis bij het vanzelf kijken, dan merk je daar niets van.
 * Het adres staat als `ltc.updates` in het manifest van de app.
 */
class Updates private constructor(private val app: Context) {
    private val opslag: SharedPreferences = app.getSharedPreferences("updates", Context.MODE_PRIVATE)
    private val werk = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val eigen: PackageInfo = app.packageManager.getPackageInfo(app.packageName, PackageInfoFlags.of(PackageManager.GET_SIGNING_CERTIFICATES.toLong()))
    private val bron: String = app.packageManager.getApplicationInfo(app.packageName, ApplicationInfoFlags.of(PackageManager.GET_META_DATA.toLong())).metaData.getString("ltc.updates")!!
    private val map = File(app.cacheDir, "updates")
    private var download: Job? = null

    val versie: String get() = eigen.versionName.orEmpty()

    private val _stand = MutableStateFlow(UpdateStand(aan = opslag.getBoolean(AAN, true), gekeken = opslag.getLong(GELUKT, 0), nieuw = bewaard()))
    val stand: StateFlow<UpdateStand> = _stand

    init {
        // wat er nog staat van een vorige update is nu niet meer nodig
        if (_stand.value.nieuw == null) werk.launch { map.deleteRecursively() }
    }

    private fun bewaard() = opslag.getString(GEVONDEN, null)?.let(Uitgave::lees)?.takeIf { it.code > eigen.longVersionCode }

    fun zetAan(aan: Boolean) {
        opslag.edit { putBoolean(AAN, aan) }
        _stand.update { it.copy(aan = aan, melding = null) }
    }

    /** "Later": vandaag niet meer laten zien. */
    fun later() = opslag.edit { putLong(LATER, System.currentTimeMillis()) }

    /** Of de regel op het beginscherm nu mag. */
    fun magMelden(): Boolean = _stand.value.run { aan && nieuw != null } && System.currentTimeMillis() - opslag.getLong(LATER, 0) !in 0 until DAG

    /** [meteen]: jij drukte op de knop, dus ook als het vandaag al gedaan is, en met een antwoord. */
    fun kijk(meteen: Boolean = false) {
        val nu = System.currentTimeMillis()
        val s = _stand.value
        if (s.kijkt || s.deel != null) return
        if (!meteen && !(s.aan && magKijken(nu, opslag.getLong(GELUKT, 0), opslag.getLong(GEPROBEERD, 0)))) return
        _stand.update { it.copy(kijkt = true, melding = null) }
        werk.launch {
            opslag.edit { putLong(GEPROBEERD, nu) }
            val melding = try {
                ververs()
                null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) { // ook een SecurityException, als Android het netwerk voor deze app dichtzet
                "Couldn't check. Are you online?"
            }
            _stand.update { it.copy(kijkt = false, nieuw = bewaard(), gekeken = opslag.getLong(GELUKT, 0), melding = melding.takeIf { meteen }) }
        }
    }

    /** Haalt op wat er nu klaarstaat. */
    private fun ververs() {
        val tekst = haal("${bron}latest/download/update.txt") { stroom -> stroom.readNBytes(MAX_TEKST).decodeToString() }
        // niet te lezen telt als mislukt, anders staat er ten onrechte dat je bij bent
        if (Uitgave.lees(tekst) == null) throw IOException("update.txt klopt niet")
        opslag.edit { putString(GEVONDEN, tekst); putLong(GELUKT, System.currentTimeMillis()) }
    }

    /** Downloadt, kijkt na en geeft de update dan aan Android. Staat hij al klaar, dan gaat het meteen. */
    fun installeer() {
        val uitgave = _stand.value.nieuw ?: return
        if (_stand.value.deel != null) return
        _stand.update { it.copy(deel = 0f, melding = null) }
        download = werk.launch {
            val melding = try {
                val apk = File(map, "${uitgave.code}.apk")
                if (!apk.exists() || som(apk) != uitgave.som) haalApk(uitgave, apk)
                if (!klopt(apk, uitgave)) {
                    apk.delete()
                    "This update isn't from the maker of this app, so it wasn't installed."
                } else {
                    openInstallatie(apk)
                    null
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (map.usableSpace in 1 until uitgave.grootte * 2) "Not enough space on your phone. Nothing changed." else "The download didn't work. Nothing changed."
            } finally {
                _stand.update { it.copy(deel = null) }
            }
            _stand.update { it.copy(melding = melding) }
            // misschien is de uitgave intussen vervangen of ingetrokken: dan werkt de volgende poging wel
            if (melding != null) try { ververs() } catch (e: Exception) { if (e is CancellationException) throw e }
            val weg = melding != null && bewaard() == null
            _stand.update { it.copy(nieuw = bewaard(), gekeken = opslag.getLong(GELUKT, 0), melding = if (weg) "That update was withdrawn. You're up to date." else melding) }
        }
    }

    fun stop() = download?.cancel()

    private suspend fun haalApk(uitgave: Uitgave, doel: File) {
        map.deleteRecursively()
        map.mkdirs()
        val half = File(map, "half")
        val teller = MessageDigest.getInstance("SHA-256")
        val baan = currentCoroutineContext()
        haal("${bron}download/v${uitgave.versie}/${uitgave.bestand}") { stroom ->
            half.outputStream().use { uit ->
                val stuk = ByteArray(64 * 1024)
                var al = 0L
                while (true) {
                    val n = stroom.read(stuk)
                    if (n < 0) break
                    baan.ensureActive()
                    al += n
                    if (al > uitgave.grootte) throw IOException("te groot")
                    uit.write(stuk, 0, n)
                    teller.update(stuk, 0, n)
                    _stand.update { it.copy(deel = al.toFloat() / uitgave.grootte) }
                }
            }
        }
        if (teller.digest().hex() != uitgave.som || !half.renameTo(doel)) throw IOException("beschadigd")
    }

    /** Is dit echt een nieuwere versie van deze app, met dezelfde sleutel? Android kijkt dat bij het installeren zelf ook na. */
    private fun klopt(apk: File, uitgave: Uitgave): Boolean {
        // de eerste versies van Android 13 lezen de sleutel van een bestand alleen als je ook de oude vlag vraagt
        @Suppress("DEPRECATION") val vlaggen = PackageManager.GET_SIGNING_CERTIFICATES or PackageManager.GET_SIGNATURES
        val nieuw = app.packageManager.getPackageArchiveInfo(apk.path, PackageInfoFlags.of(vlaggen.toLong())) ?: return false
        // zegt Android toch niets over de sleutel, dan houden we niets tegen: bij het installeren weigert hij een verkeerde zelf
        val makers = nieuw.makers()
        return nieuw.packageName == app.packageName && nieuw.longVersionCode == uitgave.code && nieuw.longVersionCode > eigen.longVersionCode && (makers == null || makers == eigen.makers())
    }

    private fun PackageInfo.makers() = signingInfo?.apkContentsSigners?.map { it.toCharsString() }?.toSet()

    /** Het gewone installatiescherm van Android: dat laat zien wat er gebeurt en heeft na afloop een knop om de app te openen. */
    private fun openInstallatie(apk: File) = app.startActivity(
        Intent(Intent.ACTION_VIEW)
            .setDataAndType(FileProvider.getUriForFile(app, "${app.packageName}.updates", apk), "application/vnd.android.package-archive")
            // leeg beginnen: anders komt een half afgemaakt scherm van de vorige keer weer naar voren
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK),
    )

    companion object {
        private const val AAN = "aan"
        private const val GEVONDEN = "gevonden"
        private const val GELUKT = "gelukt"
        private const val GEPROBEERD = "geprobeerd"
        private const val LATER = "later"
        private const val DAG = 24 * 3_600_000L
        private const val MAX_TEKST = 16 * 1024

        @Volatile private var een: Updates? = null

        fun van(context: Context): Updates = een ?: synchronized(this) { een ?: Updates(context.applicationContext).also { een = it } }
    }
}

private fun <T> haal(adres: String, lees: (InputStream) -> T): T {
    val lijn = URL(adres).openConnection() as HttpURLConnection
    try {
        lijn.connectTimeout = 15_000
        lijn.readTimeout = 30_000
        lijn.useCaches = false
        if (lijn.responseCode != 200) throw IOException("antwoord ${lijn.responseCode}")
        return lijn.inputStream.use { lees(it) }
    } finally {
        lijn.disconnect()
    }
}

private fun som(bestand: File): String {
    val teller = MessageDigest.getInstance("SHA-256")
    bestand.inputStream().use { s ->
        val stuk = ByteArray(64 * 1024)
        while (true) {
            val n = s.read(stuk)
            if (n < 0) break
            teller.update(stuk, 0, n)
        }
    }
    return teller.digest().hex()
}

private fun ByteArray.hex() = joinToString("") { "%02x".format(it) }
