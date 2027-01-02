package nl.ltc.deel

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Environment
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/** Toont [inhoud] pas als de app bij de video's of muziek mag ([recht] is het recht dat Android daarvoor kent). */
@Composable
fun MetRecht(recht: String, app: String, uitleg: String, inhoud: @Composable () -> Unit) {
    val context = LocalContext.current
    fun heeft() = context.checkSelfPermission(recht) == PackageManager.PERMISSION_GRANTED
    var mag by remember { mutableStateOf(heeft()) }
    var geweigerd by rememberSaveable { mutableStateOf(false) }
    val vraag = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        mag = it
        geweigerd = !it
    }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { mag = heeft() }
    if (mag) return inhoud()
    // na twee keer weigeren vraagt Android het niet meer: dan helpt alleen het scherm met instellingen
    if (geweigerd) ToegangScherm(app, "$uitleg On the next screen, choose Permissions and turn it on.", "Open settings") { context.openAppInstellingen(Settings.ACTION_APPLICATION_DETAILS_SETTINGS) }
    else ToegangScherm(app, uitleg, "Allow access") { vraag.launch(recht) }
}

/** Pdf's en boeken laat Android alleen zien aan apps met toegang tot alle bestanden. */
@Composable
fun MetAlleBestanden(app: String, uitleg: String, inhoud: @Composable () -> Unit) {
    val context = LocalContext.current
    var mag by remember { mutableStateOf(Environment.isExternalStorageManager()) }
    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) { mag = Environment.isExternalStorageManager() }
    if (mag) return inhoud()
    ToegangScherm(app, uitleg, "Allow access") { context.openAppInstellingen(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION) }
}

fun Context.openAppInstellingen(actie: String) {
    runCatching { startActivity(Intent(actie, Uri.fromParts("package", packageName, null))) }
        .onFailure { startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null))) }
}

@Composable
private fun ToegangScherm(app: String, uitleg: String, knop: String, onKnop: () -> Unit) {
    Box(Modifier.fillMaxSize().background(LtcKleuren.vlak0)) {
        Column(verticalArrangement = Arrangement.spacedBy(18.dp, Alignment.CenterVertically), modifier = Modifier.fillMaxSize().padding(30.dp)) {
            Text(app, style = MaterialTheme.typography.headlineMedium, color = LtcKleuren.tekst)
            Uitleg(uitleg)
            HoofdKnop(knop, onKnop)
        }
        // ook zonder toegang: anders hoort iemand die geen toegang geeft nooit van een update
        Box(Modifier.statusBarsPadding()) { UpdateRegel() }
    }
}
