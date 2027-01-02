package nl.ltc.video

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Size
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.compose.viewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import nl.ltc.deel.Balk
import nl.ltc.deel.Blokjes
import nl.ltc.deel.Knop
import nl.ltc.deel.Kop
import nl.ltc.deel.Kopje
import nl.ltc.deel.Leeg
import nl.ltc.deel.LtcActivity
import nl.ltc.deel.LtcKleuren
import nl.ltc.deel.MapKeuze
import nl.ltc.deel.MappenScherm
import nl.ltc.deel.MenuBlad
import nl.ltc.deel.MenuRegel
import nl.ltc.deel.MetRecht
import nl.ltc.deel.Plaatje
import nl.ltc.deel.Rij
import nl.ltc.deel.UpdateRegel
import nl.ltc.deel.ZoekKop
import nl.ltc.deel.deel
import nl.ltc.deel.duurTekst
import nl.ltc.deel.grootteTekst
import nl.ltc.deel.magMap
import nl.ltc.deel.mapNaam
import nl.ltc.deel.momentTekst
import nl.ltc.deel.openElders
import nl.ltc.deel.past
import nl.ltc.deel.rememberPrullenbak
import nl.ltc.deel.toonLtc
import nl.ltc.deel.wijzigingen
import nl.ltc.deel.R as Deel

class MainActivity : LtcActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        toonLtc {
            MetRecht(Manifest.permission.READ_MEDIA_VIDEO, "LTC Video", "The app shows videos from the folders you choose, starting with just Downloads. It needs access to your videos for that. Your videos never leave your phone.") { VideoApp() }
        }
    }
}

class VideoModel(app: Application) : AndroidViewModel(app) {
    /** null zolang er nog niet gelezen is */
    val alles = MutableStateFlow<List<Video>?>(null)
    val keuze = MapKeuze(app, mapOf("" to false, "Download/" to true))
    val geheugen = KijkGeheugen.van(app)

    init {
        viewModelScope.launch(Dispatchers.IO) {
            val lezer = app.contentResolver
            alles.value = lezer.leesVideos()
            lezer.wijzigingen(MediaStore.Video.Media.EXTERNAL_CONTENT_URI).collect { alles.value = lezer.leesVideos() }
        }
    }
}

fun Context.speelVideo(video: Video, lijst: List<Video>, vanafBegin: Boolean = false) = startActivity(
    Intent(this, SpelerActivity::class.java).setData(video.uri)
        // ruim genoeg voor een avond kijken, en klein genoeg om door te geven
        .putExtra(SpelerActivity.LIJST, lijst.drop((lijst.indexOf(video) - 100).coerceAtLeast(0)).take(300).map { it.id }.toLongArray())
        .putExtra(SpelerActivity.VANAF_BEGIN, vanafBegin),
)

@Composable
private fun VideoApp(model: VideoModel = viewModel()) {
    val context = LocalContext.current
    val alles by model.alles.collectAsStateWithLifecycle()
    val regels by model.keuze.regels.collectAsStateWithLifecycle()
    val plekken by model.geheugen.plekken.collectAsStateWithLifecycle()
    var map by rememberSaveable { mutableStateOf("") }
    var zoekt by rememberSaveable { mutableStateOf<String?>(null) }
    var mappenOpen by rememberSaveable { mutableStateOf(false) }
    var menu by remember { mutableStateOf<Video?>(null) }
    var weggegooid by remember { mutableStateOf<List<Uri>>(emptyList()) }
    val prullenbak = rememberPrullenbak { wat, weg -> weggegooid = if (weg) wat else emptyList() }
    LaunchedEffect(weggegooid) { if (weggegooid.isNotEmpty()) { delay(8_000); weggegooid = emptyList() } }

    val zichtbaar = remember(alles, regels) { alles.orEmpty().filter { magMap(it.map, regels) } }
    val mappen = remember(zichtbaar) { zichtbaar.groupingBy { it.map }.eachCount().entries.sortedByDescending { it.value }.map { it.key } }
    val gekozenMap = map.takeIf { it in mappen }.orEmpty()
    val lijst = remember(zichtbaar, gekozenMap, zoekt) {
        val vraag = zoekt.orEmpty()
        zichtbaar.filter { (gekozenMap.isEmpty() || it.map == gekozenMap) && (vraag.isBlank() || past(vraag, it.naam, mapNaam(it.map))) }
    }
    val verder = remember(zichtbaar, plekken) { zichtbaar.filter { it.uri.toString() in plekken }.sortedByDescending { plekken[it.uri.toString()]?.wanneer }.take(12) }

    BackHandler(gekozenMap.isNotEmpty()) { map = "" }
    BackHandler(zoekt != null) { zoekt = null }

    Box(Modifier.fillMaxSize().background(LtcKleuren.vlak0)) {
        Column {
            if (zoekt != null) ZoekKop(zoekt.orEmpty(), "Search for a video", { zoekt = it }, { zoekt = null })
            else Kop("Videos") {
                Knop(Deel.drawable.ic_zoeken, "Search", { zoekt = "" })
                Knop(Deel.drawable.ic_instellingen, "Settings", { mappenOpen = true })
            }
            UpdateRegel()
            when {
                alles == null -> Unit
                zichtbaar.isEmpty() -> Leeg(
                    "No videos yet",
                    if (alles.isNullOrEmpty()) "Put a video in Downloads and it shows up here." else "There are no videos in the folders that are on. You can turn on other folders yourself.",
                    "Choose folders",
                ) { mappenOpen = true }
                else -> LazyColumn(contentPadding = PaddingValues(bottom = 90.dp)) {
                    if (zoekt == null && gekozenMap.isEmpty() && verder.isNotEmpty()) item(key = "verder") {
                        Kopje("Continue watching")
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp), contentPadding = PaddingValues(horizontal = 18.dp, vertical = 4.dp)) {
                            items(verder, key = { it.id }) { video -> VerderKaart(video, plekken[video.uri.toString()]) { context.speelVideo(video, listOf(video)) } }
                        }
                    }
                    if (mappen.size > 1) item(key = "mappen") {
                        Blokjes(listOf("" to "All") + mappen.map { it to mapNaam(it) }, gekozenMap, { map = it }, Modifier.padding(top = 8.dp))
                    }
                    if (lijst.isEmpty()) item { Text("Nothing found", style = MaterialTheme.typography.bodyMedium, color = LtcKleuren.neutraal, modifier = Modifier.padding(18.dp)) }
                    items(lijst, key = { it.id }) { video ->
                        Rij(
                            titel = titelVan(video.naam),
                            onder = "${grootteTekst(context, video.grootte)} · ${momentTekst(video.toegevoegd)}",
                            titelRegels = 2,
                            onClick = { context.speelVideo(video, lijst) },
                            onMeer = { menu = video },
                            links = { Beeld(video, plekken[video.uri.toString()], Modifier.width(118.dp)) },
                        )
                    }
                }
            }
        }
        if (weggegooid.isNotEmpty()) Balk("Moved to trash", "Undo", Modifier.align(Alignment.BottomCenter).navigationBarsPadding()) { prullenbak.terug(weggegooid) }
        if (mappenOpen) {
            BackHandler { mappenOpen = false }
            val aantallen = remember(alles) { alles.orEmpty().groupingBy { it.map }.eachCount() }
            MappenScherm(model.keuze, aantallen, "video" to "videos", "The app only shows videos from folders that are on. It leaves the rest alone.", metVerwijderRecht = true) { mappenOpen = false }
        }
    }
    menu?.let { video ->
        val bekeken = video.uri.toString() in plekken
        MenuBlad(titelVan(video.naam), { menu = null }, buildList {
            if (bekeken) {
                add(MenuRegel("From the start", Deel.drawable.ic_ververs) { context.speelVideo(video, lijst, vanafBegin = true) })
                add(MenuRegel("Remove from Continue watching", Deel.drawable.ic_sluiten) { model.geheugen.vergeet(video.uri.toString()) })
            }
            add(MenuRegel("Share", Deel.drawable.ic_delen) { context.deel(video.uri, "video/*") })
            add(MenuRegel("Open in another app", Deel.drawable.ic_extern) { context.openElders(video.uri, "video/*") })
            add(MenuRegel("Move to trash", Deel.drawable.ic_verwijderen) { prullenbak.weg(listOf(video.uri)) })
        })
    }
}

@Composable
private fun VerderKaart(video: Video, plek: Kijkplek?, onClick: () -> Unit) {
    Column(Modifier.width(190.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onClick)) {
        Beeld(video, plek, Modifier.fillMaxWidth())
        Text(titelVan(video.naam), style = MaterialTheme.typography.labelLarge, color = LtcKleuren.tekst, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(top = 7.dp, bottom = 4.dp))
    }
}

@Composable
private fun Beeld(video: Video, plek: Kijkplek?, modifier: Modifier) {
    Box(modifier.aspectRatio(16f / 9).clip(RoundedCornerShape(10.dp))) {
        Plaatje("${video.id}-${video.grootte}", Modifier.fillMaxSize(), anders = { Icon(painterResource(Deel.drawable.ic_film), null, tint = LtcKleuren.neutraal, modifier = Modifier.size(26.dp)) }) {
            it.contentResolver.loadThumbnail(video.uri, Size(480, 270), null)
        }
        if (video.duur > 0) Text(
            duurTekst(video.duur),
            style = MaterialTheme.typography.labelSmall,
            color = Color.White,
            modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp).background(Color.Black.copy(alpha = 0.72f), RoundedCornerShape(5.dp)).padding(horizontal = 5.dp, vertical = 2.dp),
        )
        if (plek != null) Voortgang(plek.deel)
    }
}

@Composable
private fun BoxScope.Voortgang(deel: Float) {
    Box(Modifier.align(Alignment.BottomStart).fillMaxWidth().height(3.5.dp).background(Color.Black.copy(alpha = 0.6f))) {
        Box(Modifier.fillMaxWidth(deel).height(3.5.dp).background(LtcKleuren.accent))
    }
}
