package nl.ltc.deel

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/**
 * Figtree (SIL Open Font License, zie assets/OFL-Figtree.txt), per dikte een eigen bestand. Eén variabel bestand is kleiner,
 * maar Xiaomi past de dikte daarvan niet toe: dan is alle tekst zo dun als de dunste stand.
 * Licht op zwart oogt dunner dan het is, daarom begint gewone tekst bij Medium.
 */
private val Figtree = FontFamily(
    Font(R.font.figtree_medium, FontWeight.Medium),
    Font(R.font.figtree_semibold, FontWeight.SemiBold),
    Font(R.font.figtree_bold, FontWeight.Bold),
)

private fun TextStyle.ltc(gewicht: FontWeight = FontWeight.Medium) =
    copy(fontFamily = Figtree, fontWeight = gewicht, letterSpacing = 0.sp)

internal val ltcLetters = Typography().run {
    Typography(
        displayLarge = displayLarge.ltc(),
        displayMedium = displayMedium.ltc(),
        displaySmall = displaySmall.ltc(),
        headlineLarge = headlineLarge.ltc(FontWeight.Bold),
        // schermtitel
        headlineMedium = headlineMedium.ltc(FontWeight.Bold).copy(fontSize = 30.sp, letterSpacing = (-0.4).sp),
        headlineSmall = headlineSmall.ltc(FontWeight.Bold),
        // maandkop
        titleLarge = titleLarge.ltc(FontWeight.Bold).copy(fontSize = 18.sp, lineHeight = 24.sp),
        titleMedium = titleMedium.ltc(FontWeight.Bold),
        titleSmall = titleSmall.ltc(FontWeight.Bold),
        bodyLarge = bodyLarge.ltc(),
        bodyMedium = bodyMedium.ltc().copy(fontSize = 15.sp, lineHeight = 21.sp),
        bodySmall = bodySmall.ltc(),
        labelLarge = labelLarge.ltc(FontWeight.Bold),
        labelMedium = labelMedium.ltc(FontWeight.SemiBold).copy(fontSize = 13.sp),
        labelSmall = labelSmall.ltc(FontWeight.SemiBold),
    )
}
