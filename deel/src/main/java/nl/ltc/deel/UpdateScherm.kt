package nl.ltc.deel

import android.content.Context
import android.text.format.Formatter
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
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

/**
 * Rustige regel onder de kop van het beginscherm als er een update is, en het vanzelf kijken als je de app opent.
 * Vindt hij er een terwijl je bezig bent, dan komt de regel pas als je de app weer opent: er verspringt niets onder je vinger.
 */
@Composable
fun UpdateRegel() {
    val context = LocalContext.current
    val updates = remember { Updates.van(context) }
    val stand by updates.stand.collectAsStateWithLifecycle()
    var toon by remember { mutableStateOf(updates.magMelden()) }
    var open by rememberSaveable { mutableStateOf(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        toon = updates.magMelden()
        updates.kijk()
    }
    val nieuw = stand.nieuw
    LaunchedEffect(nieuw == null) { if (nieuw == null) open = false } // ingetrokken: springt later niet vanzelf weer open
    if (toon && stand.aan && nieuw != null) Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 4.dp)
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(LtcKleuren.vlak2)
            .clickable { open = true }
            .heightIn(min = 52.dp)
            .padding(horizontal = 16.dp),
    ) {
        Text("Version ${nieuw.versie} is ready", style = MaterialTheme.typography.bodyMedium, color = LtcKleuren.tekst, modifier = Modifier.weight(1f))
        Text("View", style = MaterialTheme.typography.titleSmall, color = LtcKleuren.accent)
    }
    if (open && nieuw != null) UpdateBlad(updates, stand, nieuw, onLater = { updates.later(); toon = false; open = false }, onSluit = { open = false })
}

/** Wat er nieuw is, en de knop om bij te werken. Sluiten stopt een download niet. */
@Composable
private fun UpdateBlad(updates: Updates, stand: UpdateStand, nieuw: Uitgave, onLater: () -> Unit, onSluit: () -> Unit) {
    val context = LocalContext.current
    Blad("Version ${nieuw.versie}", onSluit) {
        Column(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxWidth().padding(horizontal = 22.dp)) {
            if (nieuw.nieuw.isNotEmpty()) Text(nieuw.nieuw, style = MaterialTheme.typography.bodyMedium, color = LtcKleuren.tekst)
            val deel = stand.deel
            when {
                deel != null -> {
                    Uitleg(if (deel < 1f) "Downloading, ${(deel * 100).toInt()}%" else "Opening")
                    Box(Modifier.fillMaxWidth().height(6.dp).clip(CircleShape).background(LtcKleuren.vlak4)) {
                        Box(Modifier.fillMaxWidth(deel).height(6.dp).background(LtcKleuren.accent))
                    }
                }
                stand.melding != null -> Uitleg(stand.melding)
                else -> Uitleg("${context.mb(nieuw.grootte)}. Your settings stay. The first time, Android asks if this app may install updates.")
            }
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                if (deel != null) StilleKnop("Stop", { updates.stop() })
                else {
                    HoofdKnop("Update", updates::installeer)
                    StilleKnop("Later", onLater)
                }
            }
        }
    }
}

/** Voor het instellingenscherm: aan of uit, en nu kijken. */
@Composable
fun UpdateInstelling() {
    val context = LocalContext.current
    val updates = remember { Updates.van(context) }
    val stand by updates.stand.collectAsStateWithLifecycle()
    var open by rememberSaveable { mutableStateOf(false) }
    val nieuw = stand.nieuw
    LaunchedEffect(nieuw == null) { if (nieuw == null) open = false } // ingetrokken: springt later niet vanzelf weer open
    Kopje("Updates")
    Rij(
        titel = "Look for updates",
        onder = if (stand.aan) "On: once a day, on GitHub" else "Off: only when you check yourself",
        onClick = { updates.zetAan(!stand.aan) },
        modifier = Modifier.semantics { role = Role.Checkbox; toggleableState = if (stand.aan) ToggleableState.On else ToggleableState.Off },
        links = { Icon(painterResource(R.drawable.ic_ververs), null, tint = LtcKleuren.neutraal) },
        rechts = { Vinkje(stand.aan) },
    )
    Rij(
        titel = if (nieuw != null) "Version ${nieuw.versie} is ready" else "Check now",
        onder = when {
            stand.kijkt -> "Checking"
            nieuw != null -> "You have ${updates.versie}"
            stand.melding != null -> "${stand.melding} (${updates.versie})"
            else -> "You have version ${updates.versie}"
        },
        onClick = { if (nieuw != null) open = true else updates.kijk(meteen = true) },
        links = { Icon(painterResource(R.drawable.ic_bestand), null, tint = if (nieuw != null) LtcKleuren.accent else LtcKleuren.neutraal) },
    )
    if (open && nieuw != null) UpdateBlad(updates, stand, nieuw, onLater = { updates.later(); open = false }, onSluit = { open = false })
}

private fun Context.mb(grootte: Long) = Formatter.formatShortFileSize(this, grootte)
