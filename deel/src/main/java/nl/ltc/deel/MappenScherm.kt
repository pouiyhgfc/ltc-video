package nl.ltc.deel

import android.provider.MediaStore
import android.provider.Settings
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** De instellingen van een app met mappen: de versie met updates, welke mappen meedoen en verwijderen. [aantallen]: per map met inhoud hoeveel erin zit, ook van mappen die uit staan. */
@Composable
fun MappenScherm(keuze: MapKeuze, aantallen: Map<String, Int>, wat: Pair<String, String>, uitleg: String, metVerwijderRecht: Boolean, onTerug: () -> Unit) {
    val regels by keuze.regels.collectAsStateWithLifecycle()
    // de volgorde blijft staan zolang je kiest, anders springt een rij weg onder je vinger
    val mappen = remember(aantallen.keys) { aantallen.keys.sortedWith(compareByDescending<String> { magMap(it, regels) }.thenByDescending { aantallen[it] ?: 0 }) }
    VolScherm("Settings", onTerug) {
        LazyColumn(Modifier.weight(1f)) {
            // bovenaan: onder een lange lijst met mappen vind je de versie niet terug
            item { UpdateInstelling() }
            item {
                Kopje("Folders")
                Uitleg(uitleg, Modifier.padding(start = 18.dp, end = 18.dp, bottom = 8.dp))
            }
            items(mappen, key = { it }) { map ->
                val aan = magMap(map, regels)
                val n = aantallen[map] ?: 0
                Rij(
                    titel = mapNaam(map),
                    onder = "$n ${if (n == 1) wat.first else wat.second} · ${mapPad(map)}",
                    onClick = { keuze.zet(map, !aan) },
                    kleur = if (aan) LtcKleuren.tekst else LtcKleuren.neutraal,
                    modifier = Modifier.semantics { role = Role.Checkbox; toggleableState = if (aan) ToggleableState.On else ToggleableState.Off },
                    links = { Icon(painterResource(R.drawable.ic_map), null, tint = if (aan) LtcKleuren.accent else LtcKleuren.neutraal) },
                    rechts = { Vinkje(aan) },
                )
            }
            if (metVerwijderRecht) item { VerwijderRecht() }
        }
    }
}

/** Zonder dit recht vraagt Android bij elke verwijdering om bevestiging. */
@Composable
private fun VerwijderRecht() {
    val context = LocalContext.current
    var aan by remember { mutableStateOf(MediaStore.canManageMedia(context)) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { aan = MediaStore.canManageMedia(context) }
    Kopje("Deleting")
    Rij(
        titel = "Without Android asking",
        onder = if (aan) "On: you can still undo it afterwards" else "Off: Android asks you to confirm every time",
        onClick = { context.openAppInstellingen(Settings.ACTION_REQUEST_MANAGE_MEDIA) },
        links = { Icon(painterResource(R.drawable.ic_verwijderen), null, tint = LtcKleuren.neutraal) },
        rechts = { Vinkje(aan) },
    )
}
