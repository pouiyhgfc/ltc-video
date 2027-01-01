package nl.ltc.deel

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable

private val ltcKleurSchema = darkColorScheme(
    primary = LtcKleuren.accent,
    onPrimary = LtcKleuren.vlak0,
    secondary = LtcKleuren.accent,
    onSecondary = LtcKleuren.vlak0,
    background = LtcKleuren.vlak0,
    onBackground = LtcKleuren.tekst,
    surface = LtcKleuren.vlak0,
    onSurface = LtcKleuren.tekst,
    surfaceVariant = LtcKleuren.vlak3,
    onSurfaceVariant = LtcKleuren.neutraal,
    surfaceContainerLowest = LtcKleuren.vlak0,
    surfaceContainerLow = LtcKleuren.vlak1,
    surfaceContainer = LtcKleuren.vlak2,
    surfaceContainerHigh = LtcKleuren.vlak3,
    surfaceContainerHighest = LtcKleuren.vlak4,
    surfaceTint = LtcKleuren.neutraal,
    outline = LtcKleuren.neutraal,
    outlineVariant = LtcKleuren.lijn,
)

/** Altijd donker: de app heeft bewust geen licht thema. */
@Composable
fun LtcTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = ltcKleurSchema, typography = ltcLetters, content = content)
}
