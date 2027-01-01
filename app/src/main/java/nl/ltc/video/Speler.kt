package nl.ltc.video

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.Format
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import io.github.anilbeesetti.nextlib.media3ext.ffdecoder.NextRenderersFactory
import java.io.File
import java.nio.ByteBuffer
import java.nio.charset.CharacterCodingException
import java.nio.charset.Charset
import java.util.Locale
import nl.ltc.deel.TAAL

/**
 * Dezelfde speler als in LTC Galerij, met de extra decoders van Next Player (nextlib, FFmpeg) voor wat de telefoon zelf niet kan,
 * zoals AC3- en DTS-geluid in films. Andere muziek stopt zolang de video speelt, en de video stopt bij een telefoontje of als je
 * je oordopjes losmaakt.
 */
@OptIn(UnstableApi::class)
internal fun maakSpeler(context: Context): ExoPlayer =
    ExoPlayer.Builder(context)
        .setRenderersFactory(
            NextRenderersFactory(context).setEnableDecoderFallback(true).setExtensionRendererMode(DefaultRenderersFactory.EXTENSION_RENDERER_MODE_ON),
        )
        .setAudioAttributes(AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(), true)
        .setHandleAudioBecomingNoisy(true)
        // een video die klaar is, blijft staan: de volgende start je zelf
        .setPauseAtEndOfMediaItems(true)
        .build()

/** Waarom een video niet speelt, of null als hij gewoon speelt. Alleen geluid zonder beeld telt ook als fout. */
@OptIn(UnstableApi::class)
internal fun Player.foutTekst(): String? {
    val fout = playerError
    val nietTeTonen = currentTracks.containsType(C.TRACK_TYPE_VIDEO) && !currentTracks.isTypeSupported(C.TRACK_TYPE_VIDEO, true)
    return when {
        nietTeTonen || fout?.errorCode in DECODER_FOUTEN -> "This phone can't play this video."
        fout?.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND || fout?.errorCode == PlaybackException.ERROR_CODE_IO_NO_PERMISSION -> "This video no longer exists."
        fout != null -> "This video can't be played. It may be damaged or not fully downloaded."
        else -> null
    }
}

private val DECODER_FOUTEN = PlaybackException.ERROR_CODE_DECODER_INIT_FAILED..PlaybackException.ERROR_CODE_DECODING_RESOURCES_RECLAIMED

internal fun Context.naamVan(wat: Uri): String {
    if (wat.scheme == "file") return wat.lastPathSegment.orEmpty()
    return try {
        contentResolver.query(wat, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) it.getString(0) else null }
    } catch (_: RuntimeException) {
        null // de andere app bepaalt wat er terugkomt; zonder naam speelt hij ook
    }.orEmpty()
}

/** Hoe een geluids- of ondertitelspoor heet: de taal in het Nederlands, met wat de maker erbij zette. */
@OptIn(UnstableApi::class)
internal fun spoorNaam(f: Format, nummer: Int): String {
    val taal = f.language?.takeIf { it != "und" }?.let { Locale.forLanguageTag(it).getDisplayLanguage(TAAL).replaceFirstChar(Char::uppercase) }
    val label = f.label?.takeIf { it.isNotBlank() && !it.equals(taal, ignoreCase = true) }
    val kanalen = if (f.channelCount >= 6) "surround" else null
    return listOfNotNull(taal ?: label ?: "Track $nummer", label.takeIf { taal != null }, kanalen).joinToString(" · ")
}

/** Oudere ondertitels zijn niet in UTF-8 geschreven; dan worden é en ë vreemde tekens. Zulke bestanden lezen we als Windows-tekst. */
internal fun leesTekst(bytes: ByteArray): String = try {
    Charsets.UTF_8.newDecoder().decode(ByteBuffer.wrap(bytes)).toString()
} catch (_: CharacterCodingException) {
    val utf16 = bytes.size > 1 && (bytes[0] == 0xFF.toByte() && bytes[1] == 0xFE.toByte() || bytes[0] == 0xFE.toByte() && bytes[1] == 0xFF.toByte())
    String(bytes, if (utf16) Charsets.UTF_16 else Charset.forName("windows-1252"))
}

/** Maakt van een gekozen bestand een ondertitel die de speler snapt, of null als het er geen is. */
internal fun Context.ondertitel(bestand: Uri): MediaItem.SubtitleConfiguration? {
    val naam = naamVan(bestand)
    val einde = naam.substringAfterLast('.', "").lowercase()
    val soort = when (einde) {
        "srt" -> MimeTypes.APPLICATION_SUBRIP
        "ass", "ssa" -> MimeTypes.TEXT_SSA
        "vtt" -> MimeTypes.TEXT_VTT
        "ttml", "dfxp" -> MimeTypes.APPLICATION_TTML
        else -> return null
    }
    val bytes = runCatching { contentResolver.openInputStream(bestand)?.use { it.readBytes() } }.getOrNull() ?: return null
    val kopie = File(cacheDir, "ondertitel-${bestand.hashCode()}.$einde").apply { writeText(leesTekst(bytes)) }
    return MediaItem.SubtitleConfiguration.Builder(Uri.fromFile(kopie)).setMimeType(soort).setLabel(naam).setSelectionFlags(C.SELECTION_FLAG_DEFAULT).build()
}
