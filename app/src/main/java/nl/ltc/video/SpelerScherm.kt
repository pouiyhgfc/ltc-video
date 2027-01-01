package nl.ltc.video

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
import android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
import android.content.res.Configuration
import android.media.AudioManager
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.annotation.OptIn
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.awaitTouchSlopOrCancellation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.drag
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.text.CueGroup
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.SeekParameters
import androidx.media3.ui.CaptionStyleCompat
import androidx.media3.ui.SubtitleView
import androidx.media3.ui.compose.ContentFrame
import androidx.media3.ui.compose.SURFACE_TYPE_TEXTURE_VIEW
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlinx.coroutines.delay
import nl.ltc.deel.Blad
import nl.ltc.deel.HoofdKnop
import nl.ltc.deel.Knop
import nl.ltc.deel.Kopje
import nl.ltc.deel.LtcKleuren
import nl.ltc.deel.MenuBlad
import nl.ltc.deel.MenuRegel
import nl.ltc.deel.Rij
import nl.ltc.deel.Vinkje
import nl.ltc.deel.duurTekst
import nl.ltc.deel.R as Deel

private const val SPRONG_MS = 10_000L
// zo veel video schuif je langs als je over het hele scherm veegt
private const val VEEG_MS = 90_000f
private val SNELHEDEN = listOf(0.5f to "0.5×", 0.75f to "0.75×", 1f to "1×", 1.25f to "1.25×", 1.5f to "1.5×", 2f to "2×")

private enum class Open { GEEN, SPOREN, SNELHEID, MEER }

/** Wat het scherm van de speler moet weten, bijgewerkt als er iets verandert. */
private class SpelerStaat(private val speler: ExoPlayer) : Player.Listener {
    var wilSpelen by mutableStateOf(true)
    var speelt by mutableStateOf(false)
    var laadt by mutableStateOf(true)
    var klaar by mutableStateOf(false)
    var fout by mutableStateOf<String?>(null)
    var liggend by mutableStateOf<Boolean?>(null)
    var duur by mutableLongStateOf(0L)
    var vorige by mutableStateOf(false)
    var volgende by mutableStateOf(false)
    var sporen by mutableStateOf(Tracks.EMPTY)
    var tekst by mutableStateOf(CueGroup.EMPTY_TIME_ZERO)

    override fun onEvents(player: Player, events: Player.Events) = lees()
    override fun onCues(cues: CueGroup) { tekst = cues }
    override fun onPlayWhenReadyChanged(aan: Boolean, reden: Int) { klaar = reden == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM }
    override fun onPositionDiscontinuity(oud: Player.PositionInfo, nieuw: Player.PositionInfo, reden: Int) { klaar = false }

    fun lees() {
        if (speler.playbackState == Player.STATE_ENDED) klaar = true
        wilSpelen = speler.playWhenReady && !klaar
        speelt = speler.isPlaying
        laadt = speler.playbackState == Player.STATE_BUFFERING
        fout = speler.foutTekst()
        duur = speler.duration.coerceAtLeast(0)
        vorige = speler.hasPreviousMediaItem()
        volgende = speler.hasNextMediaItem()
        sporen = speler.currentTracks
        speler.videoSize.let { if (it.width > 0) liggend = it.width > it.height }
    }

    fun speelOfPauze() {
        if (klaar) speler.seekTo(0)
        if (wilSpelen) speler.pause() else speler.play()
    }

    fun spring(ms: Long) = speler.seekTo((speler.currentPosition + ms).coerceIn(0, if (duur > 0) duur else Long.MAX_VALUE))

    /** Na een kapotte video gaat de speler pas verder als je hem opnieuw klaarzet. */
    fun ander(stap: Int) {
        if (stap > 0) speler.seekToNextMediaItem() else speler.seekToPreviousMediaItem()
        speler.prepare()
        speler.play()
    }
}

@OptIn(UnstableApi::class)
@Composable
internal fun SpelerScherm(
    speler: ExoPlayer, titel: String, gingVerder: Boolean, klein: Boolean,
    onTerug: () -> Unit, onAndereApp: () -> Unit, onKlein: () -> Unit, onOndertitel: () -> Unit,
) {
    val staat = remember(speler) { SpelerStaat(speler) }
    DisposableEffect(speler) {
        speler.addListener(staat)
        staat.lees()
        onDispose { speler.removeListener(staat) }
    }
    val activity = LocalActivity.current
    var bediening by remember { mutableStateOf(true) }
    var opSlot by remember { mutableStateOf(false) }
    var sleept by remember { mutableStateOf(false) }
    var blad by remember { mutableStateOf(Open.GEEN) }
    var aanraking by remember { mutableIntStateOf(0) }
    var snelheid by remember { mutableFloatStateOf(1f) }
    var houdtVast by remember { mutableStateOf(false) }
    var vullen by remember { mutableStateOf(false) }
    var melding by remember { mutableStateOf("") }
    val zichtbaar = !klein && (bediening || (!opSlot && (!staat.wilSpelen || staat.fout != null)))

    // laden telt niet mee: je ziet altijd even welke video het is en of je verdergaat
    LaunchedEffect(zichtbaar, staat.speelt, sleept, blad, aanraking) {
        if (zichtbaar && (staat.speelt || opSlot) && !sleept && blad == Open.GEEN) {
            delay(3_000)
            bediening = false
        }
    }
    LaunchedEffect(melding, aanraking) {
        delay(900)
        melding = ""
    }
    LaunchedEffect(snelheid, houdtVast) { speler.setPlaybackSpeed(if (houdtVast) 2f else snelheid) }
    Scherm(aan = staat.speelt, balken = zichtbaar && !opSlot, liggend = staat.liggend)
    BackHandler(opSlot) { bediening = true }

    fun spring(ms: Long) {
        staat.spring(ms)
        melding = if (ms > 0) "+10 s" else "−10 s"
        aanraking++
    }

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(speler, opSlot) {
                detectTapGestures(
                    onPress = {
                        tryAwaitRelease()
                        houdtVast = false
                    },
                    onLongPress = { if (staat.speelt && !opSlot) houdtVast = true },
                    onDoubleTap = { plek ->
                        when {
                            opSlot -> bediening = true
                            plek.x < size.width / 3 -> spring(-SPRONG_MS)
                            plek.x > size.width * 2 / 3 -> spring(SPRONG_MS)
                            else -> staat.speelOfPauze()
                        }
                    },
                    onTap = { if (staat.wilSpelen || opSlot) bediening = !bediening },
                )
            }
            .pointerInput(speler, opSlot) {
                if (opSlot || activity == null) return@pointerInput
                val geluid = activity.getSystemService(Context.AUDIO_SERVICE) as AudioManager
                // aan de randen hoort een veeg bij Android zelf
                val rand = 40.dp.toPx()
                awaitEachGesture {
                    val begin = awaitFirstDown()
                    if (begin.position.y < rand || begin.position.y > size.height - rand || begin.position.x < rand / 2 || begin.position.x > size.width - rand / 2) return@awaitEachGesture
                    var eerste = begin.positionChange()
                    val los = awaitTouchSlopOrCancellation(begin.id) { punt, over -> if (!houdtVast) { punt.consume(); eerste = over } } ?: return@awaitEachGesture
                    when {
                        abs(eerste.x) > abs(eerste.y) -> {
                            if (staat.duur <= 0) return@awaitEachGesture
                            val van = speler.currentPosition
                            var naar = van
                            var weg = 0f
                            sleept = true
                            speler.setScrubbingModeEnabled(true)
                            try {
                                drag(los.id) {
                                    weg += it.positionChange().x
                                    it.consume()
                                    naar = (van + (weg / size.width * VEEG_MS).toLong()).coerceIn(0, staat.duur)
                                    melding = duurTekst(naar) + "  (" + (if (naar >= van) "+" else "−") + duurTekst(abs(naar - van)) + ")"
                                    aanraking++
                                    speler.seekTo(naar)
                                }
                            } finally {
                                speler.setScrubbingModeEnabled(false)
                                speler.setSeekParameters(SeekParameters.EXACT)
                                speler.seekTo(naar)
                                sleept = false
                            }
                        }
                        begin.position.x < size.width / 2 -> {
                            var licht = activity.helderheid()
                            drag(los.id) {
                                licht = (licht - it.positionChange().y / (size.height * 0.8f)).coerceIn(0.01f, 1f)
                                it.consume()
                                activity.window.attributes = activity.window.attributes.apply { screenBrightness = licht }
                                melding = "Brightness ${(licht * 100).roundToInt()}%"
                                aanraking++
                            }
                        }
                        else -> {
                            val hoogst = geluid.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
                            var hard = geluid.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat()
                            drag(los.id) {
                                hard = (hard - it.positionChange().y / (size.height * 0.8f) * hoogst).coerceIn(0f, hoogst.toFloat())
                                it.consume()
                                geluid.setStreamVolume(AudioManager.STREAM_MUSIC, hard.roundToInt(), 0)
                                melding = "Volume ${(hard / hoogst * 100).roundToInt()}%"
                                aanraking++
                            }
                        }
                    }
                }
            },
    ) {
        // TextureView, net als in LTC Galerij: daar bewezen op de telefoon
        ContentFrame(speler, Modifier.fillMaxSize(), SURFACE_TYPE_TEXTURE_VIEW, contentScale = if (vullen && !klein) ContentScale.Crop else ContentScale.Fit)
        Ondertitels(staat.tekst, hoger = zichtbaar && !opSlot)
        if (staat.laadt && staat.fout == null) CircularProgressIndicator(color = LtcKleuren.accent)
        val kort = if (houdtVast) "2× speed" else melding
        if (kort.isNotEmpty() && !klein) {
            Text(
                kort,
                style = MaterialTheme.typography.titleSmall,
                color = LtcKleuren.tekst,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = 84.dp).background(Color.Black.copy(alpha = 0.6f), CircleShape).padding(horizontal = 18.dp, vertical = 9.dp),
            )
        }
        staat.fout?.takeIf { !klein }?.let { fout ->
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(18.dp), modifier = Modifier.padding(36.dp)) {
                Text(fout, style = MaterialTheme.typography.bodyLarge, color = LtcKleuren.tekst, textAlign = TextAlign.Center)
                HoofdKnop("Try another app", onAndereApp)
            }
        }
        AnimatedVisibility(zichtbaar && !houdtVast, enter = fadeIn(tween(120)), exit = fadeOut(tween(180))) {
            if (opSlot) OpSlot { opSlot = false; aanraking++ }
            else Bediening(
                speler, staat, titel, gingVerder, snelheid, vullen, sleept,
                onTerug = onTerug,
                onBlad = { blad = it },
                onVullen = { vullen = !vullen },
                onSlot = { opSlot = true; aanraking++ },
                onSpring = ::spring,
                onSleept = { sleept = it },
                onRaak = { aanraking++ },
            )
        }
    }
    val dicht = { blad = Open.GEEN }
    if (!klein) when (blad) {
        Open.GEEN -> Unit
        Open.SPOREN -> SporenBlad(speler, staat.sporen, { dicht(); onOndertitel() }, dicht)
        Open.SNELHEID -> Blad("Speed", dicht) {
            for ((waarde, naam) in SNELHEDEN) Rij(naam, "", { snelheid = waarde; dicht() }, kleur = if (waarde == snelheid) LtcKleuren.accent else LtcKleuren.tekst, rechts = { Vinkje(waarde == snelheid) })
        }
        Open.MEER -> MenuBlad("", dicht, listOf(
            MenuRegel("Picture-in-picture", Deel.drawable.ic_klein_beeld) { onKlein() },
            MenuRegel("Open in another app", Deel.drawable.ic_extern) { onAndereApp() },
        ))
    }
}

/** Zolang je niets veegt, geldt de helderheid van de telefoon. */
private fun Activity.helderheid(): Float {
    val eigen = window.attributes.screenBrightness
    return if (eigen >= 0) eigen else Settings.System.getInt(contentResolver, Settings.System.SCREEN_BRIGHTNESS, 128).coerceIn(0, 255) / 255f
}

@OptIn(UnstableApi::class)
@Composable
private fun Ondertitels(tekst: CueGroup, hoger: Boolean) {
    AndroidView(
        factory = { context ->
            SubtitleView(context).apply {
                setStyle(CaptionStyleCompat(android.graphics.Color.WHITE, android.graphics.Color.TRANSPARENT, android.graphics.Color.TRANSPARENT, CaptionStyleCompat.EDGE_TYPE_OUTLINE, android.graphics.Color.BLACK, android.graphics.Typeface.DEFAULT_BOLD))
                setFractionalTextSize(SubtitleView.DEFAULT_TEXT_SIZE_FRACTION * 1.05f)
            }
        },
        update = {
            it.setCues(tekst.cues)
            it.setBottomPaddingFraction(if (hoger) 0.24f else 0.07f)
        },
        modifier = Modifier.fillMaxSize(),
    )
}

@OptIn(UnstableApi::class)
@Composable
private fun SporenBlad(speler: ExoPlayer, sporen: Tracks, onBestand: () -> Unit, onSluit: () -> Unit) {
    fun groepen(soort: Int) = sporen.groups.filter { it.type == soort }.flatMap { groep -> (0 until groep.length).filter { groep.isTrackSupported(it) }.map { groep to it } }
    fun kies(groep: Tracks.Group?, spoor: Int, soort: Int) {
        speler.trackSelectionParameters = speler.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(soort, groep == null)
            .clearOverridesOfType(soort)
            .apply { if (groep != null) setOverrideForType(TrackSelectionOverride(groep.mediaTrackGroup, spoor)) }
            .build()
        onSluit()
    }
    val teksten = groepen(C.TRACK_TYPE_TEXT)
    val geluiden = groepen(C.TRACK_TYPE_AUDIO)
    Blad("", onSluit) {
        Kopje("Subtitles")
        val geen = teksten.none { (groep, spoor) -> groep.isTrackSelected(spoor) }
        Rij("Off", "", { kies(null, 0, C.TRACK_TYPE_TEXT) }, rechts = { Vinkje(geen) })
        teksten.forEachIndexed { i, (groep, spoor) ->
            Rij(spoorNaam(groep.getTrackFormat(spoor), i + 1), "", { kies(groep, spoor, C.TRACK_TYPE_TEXT) }, rechts = { Vinkje(groep.isTrackSelected(spoor)) })
        }
        Rij("Choose file", "A separate subtitle file, such as .srt", onBestand, links = { Icon(painterResource(Deel.drawable.ic_bestand), null, tint = LtcKleuren.neutraal) })
        if (geluiden.size > 1) {
            Kopje("Audio")
            geluiden.forEachIndexed { i, (groep, spoor) ->
                Rij(spoorNaam(groep.getTrackFormat(spoor), i + 1), "", { kies(groep, spoor, C.TRACK_TYPE_AUDIO) }, rechts = { Vinkje(groep.isTrackSelected(spoor)) })
            }
        }
    }
}

/** Het scherm blijft aan zolang de video speelt, en ligt of staat zoals de video. */
@Composable
private fun Scherm(aan: Boolean, balken: Boolean, liggend: Boolean?) {
    val vlak = LocalView.current
    val activity = LocalActivity.current
    DisposableEffect(vlak, aan) {
        vlak.keepScreenOn = aan
        onDispose { vlak.keepScreenOn = false }
    }
    LaunchedEffect(liggend) {
        if (liggend != null) activity?.requestedOrientation = if (liggend) SCREEN_ORIENTATION_SENSOR_LANDSCAPE else SCREEN_ORIENTATION_SENSOR_PORTRAIT
    }
    LaunchedEffect(balken) {
        val venster = activity?.window ?: return@LaunchedEffect
        val regelaar = WindowCompat.getInsetsController(venster, vlak)
        regelaar.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (balken) regelaar.show(WindowInsetsCompat.Type.systemBars()) else regelaar.hide(WindowInsetsCompat.Type.systemBars())
    }
}

@Composable
private fun OpSlot(onOpen: () -> Unit) {
    Box(Modifier.fillMaxSize().padding(36.dp), contentAlignment = Alignment.BottomCenter) {
        HoofdKnop("Unlock", onOpen)
    }
}

@kotlin.OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Bediening(
    speler: ExoPlayer,
    staat: SpelerStaat,
    titel: String,
    gingVerder: Boolean,
    snelheid: Float,
    vullen: Boolean,
    sleept: Boolean,
    onTerug: () -> Unit,
    onBlad: (Open) -> Unit,
    onVullen: () -> Unit,
    onSlot: () -> Unit,
    onSpring: (Long) -> Unit,
    onSleept: (Boolean) -> Unit,
    onRaak: () -> Unit,
) {
    val activity = LocalActivity.current
    val ligt = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var vanafBegin by remember(gingVerder, titel) { mutableStateOf(gingVerder) }
    // vaste ruimte voor de balken, zodat er niets verspringt als ze verdwijnen
    val randen = WindowInsets.systemBarsIgnoringVisibility.union(WindowInsets.displayCutout)
    Box(
        Modifier.fillMaxSize().background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0.7f), 0.3f to Color.Transparent, 0.6f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f))),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.TopCenter).fillMaxWidth().windowInsetsPadding(randen).padding(horizontal = 6.dp)) {
            Knop(Deel.drawable.ic_terug, "Back", onTerug)
            Text(titel, style = MaterialTheme.typography.titleSmall, color = LtcKleuren.tekst, maxLines = 1, overflow = TextOverflow.MiddleEllipsis, modifier = Modifier.weight(1f).padding(horizontal = 6.dp))
            if (staat.fout == null) {
                TextButton(onClick = { onBlad(Open.SNELHEID) }) {
                    Text(SNELHEDEN.first { it.first == snelheid }.second, style = MaterialTheme.typography.titleSmall, color = if (snelheid == 1f) LtcKleuren.tekst else LtcKleuren.accent)
                }
                Knop(Deel.drawable.ic_ondertitel, "Subtitles and audio", { onBlad(Open.SPOREN) })
                Knop(Deel.drawable.ic_meer, "More", { onBlad(Open.MEER) })
            }
        }
        // tijdens slepen wil je het beeld zien
        if (!sleept) Row(horizontalArrangement = Arrangement.spacedBy(if (ligt) 26.dp else 8.dp), verticalAlignment = Alignment.CenterVertically, modifier = Modifier.align(Alignment.Center)) {
            if (staat.vorige || staat.volgende) Knop(Deel.drawable.ic_vorige, "Previous video", { staat.ander(-1); onRaak() }, aan = staat.vorige)
            if (staat.fout == null) {
                Sprong("−10", "Back 10 seconds") { onSpring(-SPRONG_MS) }
                IconButton(onClick = { staat.speelOfPauze(); onRaak() }, modifier = Modifier.size(76.dp).background(Color.Black.copy(alpha = 0.45f), CircleShape)) {
                    // tijdens het laden draait hier al een cirkel
                    if (!staat.laadt) Icon(painterResource(if (staat.wilSpelen) Deel.drawable.ic_pauze else if (staat.klaar) Deel.drawable.ic_ververs else Deel.drawable.ic_afspelen), if (staat.wilSpelen) "Pause" else "Play", tint = LtcKleuren.tekst, modifier = Modifier.size(42.dp))
                }
                Sprong("+10", "Forward 10 seconds") { onSpring(SPRONG_MS) }
            } else Spacer(Modifier.size(220.dp))
            if (staat.vorige || staat.volgende) Knop(Deel.drawable.ic_volgende, "Next video", { staat.ander(1); onRaak() }, aan = staat.volgende)
        }
        if (staat.fout != null) return@Box
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().windowInsetsPadding(randen).padding(horizontal = 10.dp)) {
            if (vanafBegin) {
                TextButton(onClick = { speler.seekTo(0); vanafBegin = false; onRaak() }) {
                    Text("From the start", style = MaterialTheme.typography.titleSmall, color = LtcKleuren.accent)
                }
            }
            TijdBalk(speler, staat, onSleept)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Knop(Deel.drawable.ic_slot, "Lock screen", onSlot)
                Row {
                    Knop(Deel.drawable.ic_vullen, "Fill screen", { onVullen(); onRaak() }, if (vullen) LtcKleuren.accent else LtcKleuren.tekst)
                    Knop(Deel.drawable.ic_draaien, "Rotate", {
                        activity?.requestedOrientation = if (ligt) SCREEN_ORIENTATION_SENSOR_PORTRAIT else SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                        onRaak()
                    })
                }
            }
        }
    }
}

@Composable
private fun Sprong(tekst: String, uitleg: String, onClick: () -> Unit) {
    TextButton(onClick = onClick, modifier = Modifier.size(64.dp).background(Color.Black.copy(alpha = 0.45f), CircleShape)) {
        Text(tekst, style = MaterialTheme.typography.titleSmall, color = LtcKleuren.tekst, maxLines = 1, softWrap = false, modifier = Modifier.semantics { contentDescription = uitleg })
    }
}

/** Slepen laat het beeld meteen meelopen; loslaten zet hem precies goed. Uit LTC Galerij. */
@OptIn(UnstableApi::class)
@Composable
private fun TijdBalk(speler: ExoPlayer, staat: SpelerStaat, onSleept: (Boolean) -> Unit) {
    var plek by remember { mutableLongStateOf(speler.currentPosition) }
    var sleep by remember { mutableStateOf<Long?>(null) }
    var speeldeVoorSlepen by remember { mutableStateOf(false) }
    LaunchedEffect(speler) {
        while (true) {
            plek = speler.currentPosition
            delay(200)
        }
    }
    DisposableEffect(speler) {
        onDispose {
            if (sleep != null) {
                speler.setScrubbingModeEnabled(false)
                onSleept(false)
            }
        }
    }
    val duur = staat.duur
    val nu = sleep ?: plek
    Row(verticalAlignment = Alignment.CenterVertically) {
        Tijd(duurTekst(nu))
        Slider(
            value = if (duur > 0) (nu.toFloat() / duur).coerceIn(0f, 1f) else 0f,
            onValueChange = {
                if (sleep == null) {
                    speeldeVoorSlepen = speler.playWhenReady
                    onSleept(true)
                    speler.pause()
                    speler.setScrubbingModeEnabled(true)
                }
                sleep = (it * duur).toLong()
                speler.seekTo((it * duur).toLong())
            },
            onValueChangeFinished = {
                speler.setScrubbingModeEnabled(false)
                sleep?.let {
                    speler.setSeekParameters(SeekParameters.EXACT)
                    speler.seekTo(it)
                    plek = it
                }
                sleep = null
                onSleept(false)
                if (speeldeVoorSlepen) speler.play()
            },
            enabled = duur > 0,
            colors = SliderDefaults.colors(thumbColor = LtcKleuren.accent, activeTrackColor = LtcKleuren.accent, inactiveTrackColor = LtcKleuren.neutraal.copy(alpha = 0.5f)),
            modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
        )
        Tijd(duurTekst(duur))
    }
}

@Composable
private fun Tijd(tekst: String) {
    Text(tekst, style = MaterialTheme.typography.labelMedium, color = LtcKleuren.tekst, textAlign = TextAlign.Center, modifier = Modifier.widthIn(min = 44.dp))
}
