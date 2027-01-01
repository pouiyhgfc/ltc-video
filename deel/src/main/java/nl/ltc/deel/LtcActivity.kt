package nl.ltc.deel

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import java.util.Locale

/** De apps zijn Engels, ook op een telefoon in een andere taal. Brits Engels: dag voor maand en een 24-uursklok. */
val TAAL: Locale = Locale.forLanguageTag("en-GB")

/** Alleen de taal: wie hier de hele Configuration meegeeft, zet ook staand of liggend vast. */
fun ComponentActivity.inHetEngels() = applyOverrideConfiguration(Configuration().apply { setLocale(TAAL) })

/** Zwart tot aan de randen, met altijd een lichte klok en batterij. */
fun ComponentActivity.toonLtc(inhoud: @Composable () -> Unit) {
    val donker = SystemBarStyle.dark(Color.TRANSPARENT)
    enableEdgeToEdge(statusBarStyle = donker, navigationBarStyle = donker)
    setContent { LtcTheme(inhoud) }
}

abstract class LtcActivity : ComponentActivity() {
    override fun attachBaseContext(basis: Context) {
        super.attachBaseContext(basis)
        inHetEngels()
    }
}
