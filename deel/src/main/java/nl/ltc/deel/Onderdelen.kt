package nl.ltc.deel

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** De bovenste rij van elk scherm, altijd even hoog. */
@Composable
fun Kop(titel: String, onTerug: (() -> Unit)? = null, knoppen: @Composable RowScope.() -> Unit = {}) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .heightIn(min = 64.dp)
            .padding(start = if (onTerug == null) 18.dp else 6.dp, end = 6.dp),
    ) {
        if (onTerug != null) Knop(R.drawable.ic_terug, "Back", onTerug)
        Text(
            text = titel,
            style = if (onTerug == null) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
            color = LtcKleuren.tekst,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        knoppen()
    }
}

/** De kop terwijl je zoekt: het veld krijgt meteen het toetsenbord. */
@Composable
fun ZoekKop(vraag: String, uitleg: String, onVraag: (String) -> Unit, onSluit: () -> Unit, rechts: @Composable RowScope.() -> Unit = {}) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.fillMaxWidth().statusBarsPadding().heightIn(min = 64.dp).padding(horizontal = 6.dp),
    ) {
        Knop(R.drawable.ic_terug, "Close search", onSluit)
        TekstVeld(vraag, onVraag, uitleg, Modifier.weight(1f), ImeAction.Search, meteen = true)
        rechts()
        if (vraag.isNotEmpty()) Knop(R.drawable.ic_sluiten, "Clear", { onVraag("") })
    }
}

@Composable
fun TekstVeld(tekst: String, onTekst: (String) -> Unit, uitleg: String, modifier: Modifier = Modifier, actie: ImeAction = ImeAction.Done, getal: Boolean = false, meteen: Boolean = false, onKlaar: () -> Unit = {}) {
    // meteen typen: het toetsenbord komt op zodra het veld er is
    val veldPlek = remember { FocusRequester() }
    if (meteen) LaunchedEffect(Unit) { runCatching { veldPlek.requestFocus() } }
    val toetsenbord = LocalSoftwareKeyboardController.current
    BasicTextField(
        value = tekst,
        onValueChange = onTekst,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(color = LtcKleuren.tekst),
        cursorBrush = SolidColor(LtcKleuren.accent),
        keyboardOptions = KeyboardOptions(imeAction = actie, keyboardType = if (getal) KeyboardType.Number else KeyboardType.Unspecified),
        keyboardActions = KeyboardActions(onAny = { toetsenbord?.hide(); onKlaar() }),
        modifier = modifier.focusRequester(veldPlek),
        decorationBox = { veld ->
            Box(Modifier.fillMaxWidth().background(LtcKleuren.vlak3, RoundedCornerShape(14.dp)).padding(horizontal = 14.dp, vertical = 12.dp)) {
                if (tekst.isEmpty()) Text(uitleg, style = MaterialTheme.typography.bodyLarge, color = LtcKleuren.neutraal, maxLines = 1)
                veld()
            }
        },
    )
}

@Composable
fun Knop(@DrawableRes icoon: Int, naam: String, onClick: () -> Unit, kleur: Color = LtcKleuren.tekst, aan: Boolean = true) {
    IconButton(onClick = onClick, enabled = aan) { Icon(painterResource(icoon), naam, tint = if (aan) kleur else LtcKleuren.lijn) }
}

/** Een heel scherm over het andere heen. */
@Composable
fun VolScherm(titel: String, onTerug: () -> Unit, knoppen: @Composable RowScope.() -> Unit = {}, inhoud: @Composable ColumnScope.() -> Unit) {
    Column(Modifier.fillMaxSize().background(LtcKleuren.vlak0).clickable(enabled = false) {}.navigationBarsPadding()) {
        Kop(titel, onTerug, knoppen)
        inhoud()
    }
}

@Composable
fun HoofdKnop(tekst: String, onClick: () -> Unit, modifier: Modifier = Modifier, aan: Boolean = true) =
    RondeKnop(tekst, onClick, modifier, aan, LtcKleuren.accent, LtcKleuren.vlak0)

@Composable
fun StilleKnop(tekst: String, onClick: () -> Unit, modifier: Modifier = Modifier, aan: Boolean = true) =
    RondeKnop(tekst, onClick, modifier, aan, LtcKleuren.vlak3, LtcKleuren.tekst)

@Composable
private fun RondeKnop(tekst: String, onClick: () -> Unit, modifier: Modifier, aan: Boolean, vlak: Color, letter: Color) {
    Button(
        onClick = onClick,
        enabled = aan,
        shape = CircleShape,
        contentPadding = PaddingValues(horizontal = 22.dp, vertical = 13.dp),
        colors = ButtonDefaults.buttonColors(
            containerColor = vlak,
            contentColor = letter,
            disabledContainerColor = LtcKleuren.vlak2,
            disabledContentColor = LtcKleuren.neutraal,
        ),
        modifier = modifier,
    ) { Text(tekst, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis) }
}

/** Een rij met plaatje, twee regels en iets rechts. Lang drukken doet hetzelfde als de drie puntjes. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
@Composable
fun Rij(
    titel: String,
    onder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onMeer: (() -> Unit)? = null,
    kleur: Color = LtcKleuren.tekst,
    titelRegels: Int = 1,
    links: @Composable () -> Unit = {},
    rechts: @Composable RowScope.() -> Unit = {},
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        modifier = modifier
            .fillMaxWidth()
            .combinedClickableMetMeer(onClick, onMeer)
            .heightIn(min = 64.dp)
            .padding(start = 18.dp, end = if (onMeer == null) 18.dp else 4.dp, top = 7.dp, bottom = 7.dp),
    ) {
        links()
        Column(Modifier.weight(1f)) {
            Text(titel, style = MaterialTheme.typography.titleSmall.copy(fontSize = MaterialTheme.typography.bodyMedium.fontSize), color = kleur, maxLines = titelRegels, overflow = TextOverflow.Ellipsis)
            if (onder.isNotEmpty()) Text(onder, style = MaterialTheme.typography.labelMedium, color = LtcKleuren.neutraal, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        rechts()
        if (onMeer != null) Knop(R.drawable.ic_meer, "More", onMeer, LtcKleuren.neutraal)
    }
}

@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
private fun Modifier.combinedClickableMetMeer(onClick: () -> Unit, onMeer: (() -> Unit)?): Modifier =
    this then Modifier.combinedClickable(onLongClick = onMeer, onClick = onClick)

/** Keuze uit een paar korte opties naast elkaar; schuift als het er te veel zijn. */
@Composable
fun <T> Blokjes(opties: List<Pair<T, String>>, gekozen: T, onKies: (T) -> Unit, modifier: Modifier = Modifier) {
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = modifier.horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 6.dp)) {
        for ((waarde, naam) in opties) {
            val aan = waarde == gekozen
            Text(
                naam,
                style = MaterialTheme.typography.labelLarge,
                color = if (aan) LtcKleuren.vlak0 else LtcKleuren.tekst,
                maxLines = 1,
                modifier = Modifier
                    .clip(CircleShape)
                    .background(if (aan) LtcKleuren.accent else LtcKleuren.vlak3)
                    .clickable { onKies(waarde) }
                    .semantics { selected = aan; role = Role.Tab }
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
}

class MenuRegel(val naam: String, @DrawableRes val icoon: Int, val aan: Boolean = true, val doe: () -> Unit)

/** Menu onderaan, met grote rijen die je met je duim haalt. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MenuBlad(titel: String, onSluit: () -> Unit, regels: List<MenuRegel>) {
    Blad(titel, onSluit) {
        for (regel in regels) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.fillMaxWidth().clickable(enabled = regel.aan) { onSluit(); regel.doe() }.heightIn(min = 56.dp).padding(horizontal = 22.dp),
            ) {
                val kleur = if (regel.aan) LtcKleuren.tekst else LtcKleuren.neutraal
                Icon(painterResource(regel.icoon), null, tint = kleur)
                Text(regel.naam, style = MaterialTheme.typography.bodyLarge, color = kleur)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Blad(titel: String, onSluit: () -> Unit, inhoud: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(onDismissRequest = onSluit, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true), containerColor = LtcKleuren.vlak2, contentColor = LtcKleuren.tekst) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 14.dp)) {
            if (titel.isNotEmpty()) Text(titel, style = MaterialTheme.typography.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(start = 22.dp, end = 22.dp, bottom = 10.dp))
            inhoud()
        }
    }
}

@Composable
fun Vinkje(aan: Boolean, modifier: Modifier = Modifier) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(24.dp)
            .then(if (aan) Modifier.background(LtcKleuren.accent, CircleShape) else Modifier.border(1.8.dp, LtcKleuren.neutraal, CircleShape)),
    ) {
        if (aan) Icon(painterResource(R.drawable.ic_vink), null, tint = LtcKleuren.vlak0, modifier = Modifier.size(20.dp))
    }
}

@Composable
fun Uitleg(tekst: String, modifier: Modifier = Modifier, midden: Boolean = false) {
    Text(tekst, style = MaterialTheme.typography.bodyMedium, color = LtcKleuren.neutraal, textAlign = if (midden) TextAlign.Center else null, modifier = modifier)
}

@Composable
fun Kopje(tekst: String, zijkant: Dp = 18.dp) {
    Text(tekst, style = MaterialTheme.typography.titleMedium, color = LtcKleuren.tekst, modifier = Modifier.padding(start = zijkant, end = zijkant, top = 16.dp, bottom = 6.dp))
}

/** Niets te zien: zeg waarom, en geef de knop die het oplost. */
@Composable
fun Leeg(titel: String, uitleg: String, knop: String? = null, onKnop: () -> Unit = {}) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically),
        modifier = Modifier.fillMaxSize().padding(36.dp),
    ) {
        Text(titel, style = MaterialTheme.typography.titleLarge, color = LtcKleuren.tekst, textAlign = TextAlign.Center)
        Uitleg(uitleg, midden = true)
        if (knop != null) {
            Spacer(Modifier.size(6.dp))
            HoofdKnop(knop, onKnop)
        }
    }
}

/** Een korte melding onderaan met hooguit één knop. */
@Composable
fun Balk(tekst: String, knop: String? = null, modifier: Modifier = Modifier, onKnop: () -> Unit = {}) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = modifier.fillMaxWidth().padding(12.dp).background(LtcKleuren.vlak4, RoundedCornerShape(16.dp)).heightIn(min = 54.dp).padding(start = 18.dp, end = 6.dp),
    ) {
        Text(tekst, style = MaterialTheme.typography.bodyMedium, color = LtcKleuren.tekst, modifier = Modifier.weight(1f).padding(vertical = 10.dp))
        if (knop != null) Text(knop, style = MaterialTheme.typography.titleSmall, color = LtcKleuren.accent, modifier = Modifier.clip(CircleShape).clickable(onClick = onKnop).padding(horizontal = 14.dp, vertical = 12.dp))
    }
}
