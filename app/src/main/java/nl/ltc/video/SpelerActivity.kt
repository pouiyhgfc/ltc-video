package nl.ltc.video

import android.app.PictureInPictureParams
import android.content.ContentUris
import android.content.res.Configuration
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Rational
import android.view.WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.OptIn
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.lifecycleScope
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.Timeline
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import java.lang.ref.WeakReference
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import nl.ltc.deel.LtcActivity
import nl.ltc.deel.meld
import nl.ltc.deel.openElders
import nl.ltc.deel.toonLtc

/** Speelt een video: uit LTC Video zelf (met de andere video's uit de lijst erachter), of via "Openen met" uit een andere app. */
class SpelerActivity : LtcActivity() {
    private var speler: ExoPlayer? = null
    private val geheugen by lazy { KijkGeheugen.van(this) }
    private var titel by mutableStateOf("")
    private var klein by mutableStateOf(false)
    private var gingVerder by mutableStateOf(false)
    private val kiesOndertitel = registerForActivityResult(ActivityResultContracts.OpenDocument()) { if (it != null) zetOndertitel(it) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val video = intent.data ?: return finish()
        // een nieuwe video neemt het over van een video die nog in klein beeld staat
        actief?.get()?.takeIf { it !== this }?.finish()
        actief = WeakReference(this)
        window.attributes = window.attributes.apply { layoutInDisplayCutoutMode = LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS }

        val lijst = intent.getLongArrayExtra(LIJST)?.map { ContentUris.withAppendedId(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, it) }.orEmpty().ifEmpty { listOf(video) }
        val begin = savedInstanceState?.getInt(WELKE) ?: lijst.indexOf(video).coerceAtLeast(0)
        val plek = if (intent.getBooleanExtra(VANAF_BEGIN, false) && savedInstanceState == null) 0 else geheugen.plek(lijst[begin].toString())
        gingVerder = plek > 0
        val s = maakSpeler(this)
        speler = s
        s.addListener(Luisteraar())
        s.setMediaItems(lijst.map { MediaItem.Builder().setUri(it).setMediaId(it.toString()).build() }, begin, plek)
        s.prepare()
        s.play()
        zetTitel()
        toonLtc {
            SpelerScherm(
                s, titel, gingVerder, klein,
                onTerug = ::finish,
                onAndereApp = { s.pause(); huidige()?.let { openElders(it, intent.type ?: "video/*") } },
                onKlein = ::naarKlein,
                onOndertitel = { s.pause(); runCatching { kiesOndertitel.launch(arrayOf("*/*")) }.onFailure { meld("This phone has no file picker") } },
            )
        }
    }

    private inner class Luisteraar : Player.Listener {
        override fun onPositionDiscontinuity(oud: Player.PositionInfo, nieuw: Player.PositionInfo, reden: Int) {
            val vorige = oud.mediaItem ?: return
            if (oud.mediaItemIndex == nieuw.mediaItemIndex) return
            val s = speler ?: return
            s.currentTimeline.takeIf { oud.mediaItemIndex < it.windowCount }?.getWindow(oud.mediaItemIndex, Timeline.Window())?.let { geheugen.onthoud(vorige.mediaId, oud.positionMs, it.durationMs) }
        }

        override fun onMediaItemTransition(item: MediaItem?, reden: Int) {
            zetTitel()
            if (reden != Player.MEDIA_ITEM_TRANSITION_REASON_SEEK || item == null) return
            val plek = geheugen.plek(item.mediaId)
            gingVerder = plek > 0
            if (plek > 0) speler?.seekTo(plek)
        }
    }

    private fun huidige(): Uri? = speler?.currentMediaItem?.localConfiguration?.uri

    private fun zetTitel() {
        val wat = huidige() ?: return
        lifecycleScope.launch { titel = titelVan(withContext(Dispatchers.IO) { naamVan(wat) }) }
    }

    @OptIn(UnstableApi::class)
    private fun zetOndertitel(bestand: Uri) {
        lifecycleScope.launch {
            val s = speler ?: return@launch
            val ondertitel = withContext(Dispatchers.IO) { ondertitel(bestand) } ?: return@launch meld("This isn't a subtitle file. Choose a file ending in .srt, .ass or .vtt")
            val welke = s.currentMediaItemIndex
            val plek = s.currentPosition
            s.trackSelectionParameters = s.trackSelectionParameters.buildUpon().setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false).clearOverridesOfType(C.TRACK_TYPE_TEXT).build()
            // de hele rij opnieuw: één item vervangen kan niet, want dan ziet de speler dezelfde video en slaat hij de ondertitel over
            s.setMediaItems(List(s.mediaItemCount) { i -> s.getMediaItemAt(i).let { if (i == welke) it.buildUpon().setSubtitleConfigurations(listOf(ondertitel)).build() else it } }, welke, plek)
            s.prepare()
            s.play()
        }
    }

    private fun naarKlein() {
        val maat = speler?.videoSize
        // Android staat alleen verhoudingen toe tussen 1:2,39 en 2,39:1
        val vorm = if (maat == null || maat.width == 0 || maat.height == 0) Rational(16, 9) else Rational((maat.width * 100 / maat.height).coerceIn(42, 239), 100)
        val wens = PictureInPictureParams.Builder().setAspectRatio(vorm).setTitle(titel)
        runCatching { enterPictureInPictureMode(wens.build()) }.onFailure { meld("Picture-in-picture is off on this phone") }
    }

    override fun onPictureInPictureModeChanged(aan: Boolean, nieuw: Configuration) {
        super.onPictureInPictureModeChanged(aan, nieuw)
        klein = aan
    }

    /** Al hier, en niet pas bij afsluiten: daarna kan Android de app zonder waarschuwing weghalen. */
    override fun onPause() {
        super.onPause()
        bewaarPlek()
    }

    /** Uit klein beeld komt er geen onPause meer, wel een onStop. */
    override fun onStop() {
        super.onStop()
        speler?.pause()
        bewaarPlek()
    }

    private fun bewaarPlek() {
        speler?.let { s -> s.currentMediaItem?.let { geheugen.onthoud(it.mediaId, s.currentPosition, s.duration) } }
    }

    override fun onSaveInstanceState(uit: Bundle) {
        super.onSaveInstanceState(uit)
        speler?.let { uit.putInt(WELKE, it.currentMediaItemIndex) }
    }

    override fun onDestroy() {
        super.onDestroy()
        speler?.release()
        speler = null
        if (actief?.get() === this) actief = null
    }

    companion object {
        const val LIJST = "lijst"
        const val VANAF_BEGIN = "vanafBegin"
        private const val WELKE = "welke"
        private var actief: WeakReference<SpelerActivity>? = null
    }
}
