package nl.ltc.deel

import android.content.ContentResolver
import android.content.ContentUris
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import android.provider.MediaStore.Files.FileColumns
import android.provider.OpenableColumns
import androidx.core.content.IntentCompat
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

val ALLE_BESTANDEN: Uri = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)

data class Document(val uri: Uri, val naam: String, val map: String, val grootte: Long, val gewijzigd: Long) {
    /** Naam en grootte samen: zo herkent de app hetzelfde bestand ook als het uit WhatsApp of Bestanden komt. */
    val sleutel: String get() = "$naam-$grootte"
    val titel: String get() = naam.substringBeforeLast('.').ifEmpty { naam }
}

/** Alle bestanden die op [einde] eindigen, zoals ".pdf", nieuwste eerst. */
fun ContentResolver.leesDocumenten(einde: String): List<Document> {
    val velden = arrayOf(FileColumns._ID, FileColumns.DISPLAY_NAME, FileColumns.RELATIVE_PATH, FileColumns.SIZE, FileColumns.DATE_MODIFIED)
    return query(ALLE_BESTANDEN, velden, "${FileColumns.DISPLAY_NAME} LIKE ?", arrayOf("%$einde"), "${FileColumns.DATE_MODIFIED} DESC")?.use { c ->
        buildList(c.count) {
            while (c.moveToNext()) if (c.getLong(3) > 0) add(Document(ContentUris.withAppendedId(ALLE_BESTANDEN, c.getLong(0)), c.getString(1).orEmpty(), c.getString(2).orEmpty(), c.getLong(3), c.getLong(4) * 1000))
        }
    }.orEmpty()
}

/** Wat een andere app ons geeft, of onze eigen lijst: via "Openen met" of via "Share". */
fun Intent.document(): Uri? = data ?: IntentCompat.getParcelableExtra(this, Intent.EXTRA_STREAM, Uri::class.java)

fun Context.leesDocument(uri: Uri): Document {
    var naam = uri.lastPathSegment.orEmpty().substringAfterLast('/')
    var grootte = 0L
    try {
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                naam = c.getString(0) ?: naam
                grootte = c.getLong(1)
            }
        }
    } catch (_: RuntimeException) {
        // de andere app bepaalt wat er terugkomt; openen kan dan vaak toch
    }
    return Document(uri, naam, "", grootte, 0)
}

/** Waar je was: [plek] in de taal van de app zelf, [deel] van 0 tot 1. */
data class Leesplek(val plek: String, val deel: Float, val wanneer: Long)

class LeesGeheugen private constructor(context: Context) {
    private val bewaard = context.getSharedPreferences("lezen", Context.MODE_PRIVATE)
    private val _plekken = MutableStateFlow(lees())
    val plekken: StateFlow<Map<String, Leesplek>> = _plekken

    operator fun get(sleutel: String): Leesplek? = _plekken.value[sleutel]

    fun onthoud(sleutel: String, plek: String, deel: Float) {
        val nieuw = Leesplek(plek, deel, System.currentTimeMillis())
        val alle = _plekken.value + (sleutel to nieuw)
        // de laatste 300 is genoeg, en zo groeit het nooit door
        val teOud = if (alle.size > 300) alle.minBy { it.value.wanneer }.key else null
        _plekken.value = if (teOud == null) alle else alle - teOud
        bewaard.edit {
            putString(sleutel, "${nieuw.wanneer}|${nieuw.deel}|$plek")
            if (teOud != null) remove(teOud)
        }
    }

    fun vergeet(sleutel: String) {
        _plekken.value -= sleutel
        bewaard.edit { remove(sleutel) }
    }

    private fun lees(): Map<String, Leesplek> = bewaard.all.mapNotNull { (sleutel, tekst) ->
        val delen = (tekst as? String)?.split('|', limit = 3) ?: return@mapNotNull null
        if (delen.size == 3) sleutel to Leesplek(delen[2], delen[1].toFloatOrNull() ?: 0f, delen[0].toLongOrNull() ?: 0) else null
    }.toMap()

    companion object {
        @Volatile private var zelf: LeesGeheugen? = null
        fun van(context: Context): LeesGeheugen = zelf ?: synchronized(this) { zelf ?: LeesGeheugen(context.applicationContext).also { zelf = it } }
    }
}
