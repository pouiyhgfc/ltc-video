package nl.ltc.deel

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

class TabKnop<T>(val tab: T, val naam: String, @DrawableRes val icoon: Int)

@Composable
fun <T> TabBalk(tabs: List<TabKnop<T>>, gekozen: T, onKies: (T) -> Unit) {
    Row(Modifier.fillMaxWidth().background(LtcKleuren.vlak1).navigationBarsPadding().height(66.dp), verticalAlignment = Alignment.CenterVertically) {
        for (t in tabs) {
            val aan = t.tab == gekozen
            val kleur = if (aan) LtcKleuren.accent else LtcKleuren.neutraal
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                modifier = Modifier.weight(1f).height(66.dp).selectable(aan, role = Role.Tab) { onKies(t.tab) },
            ) {
                Icon(painterResource(t.icoon), null, tint = kleur)
                Text(t.naam, style = MaterialTheme.typography.labelMedium, color = kleur, maxLines = 1)
            }
        }
    }
}
