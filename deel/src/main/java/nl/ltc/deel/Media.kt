package nl.ltc.deel

import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.database.ContentObserver
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.debounce

/** Meteen één keer, en daarna steeds als er iets verandert. Een download geeft er veel achter elkaar: die tellen als één. */
@OptIn(FlowPreview::class)
fun ContentResolver.wijzigingen(waar: Uri): Flow<Unit> = callbackFlow {
    val waarnemer = object : ContentObserver(null) {
        override fun onChange(zelf: Boolean) { trySend(Unit) }
    }
    registerContentObserver(waar, true, waarnemer)
    awaitClose { unregisterContentObserver(waarnemer) }
}.conflate().debounce(600)

/** Naar de prullenbak van Android (30 dagen terug te halen), of er weer uit. Nooit definitief wissen. */
class Prullenbak internal constructor(private val vraag: (List<Uri>, Boolean) -> Unit) {
    fun weg(wat: List<Uri>) = vraag(wat, true)
    fun terug(wat: List<Uri>) = vraag(wat, false)
}

@Composable
fun rememberPrullenbak(onGelukt: (List<Uri>, weg: Boolean) -> Unit): Prullenbak {
    val context = LocalContext.current
    val gelukt by rememberUpdatedState(onGelukt)
    var bezig by remember { mutableStateOf<Pair<List<Uri>, Boolean>?>(null) }
    val start = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { uitslag ->
        if (uitslag.resultCode == android.app.Activity.RESULT_OK) bezig?.let { gelukt(it.first, it.second) }
        bezig = null
    }
    return remember(context) {
        Prullenbak { wat, weg ->
            bezig = wat to weg
            runCatching { start.launch(IntentSenderRequest.Builder(MediaStore.createTrashRequest(context.contentResolver, wat, weg)).build()) }
                .onFailure { context.meld("This file no longer exists") }
        }
    }
}

/** Hetzelfde voor gewone bestanden (pdf, boek); dat kan alleen met toegang tot alle bestanden. */
fun ContentResolver.prullenbak(wat: Uri, weg: Boolean): Boolean = runCatching {
    // zonder dit ziet Android een bestand in de prullenbak niet, en is terugzetten onmogelijk
    val ook = Bundle().apply { putInt(MediaStore.QUERY_ARG_MATCH_TRASHED, MediaStore.MATCH_INCLUDE) }
    update(wat, ContentValues().apply { put(MediaStore.MediaColumns.IS_TRASHED, if (weg) 1 else 0) }, ook) > 0
}.getOrDefault(false)

fun Context.meld(tekst: String) = Toast.makeText(this, tekst, Toast.LENGTH_LONG).show()

fun Context.deel(wat: Uri, type: String) = kies(
    Intent(Intent.ACTION_SEND).setType(type).putExtra(Intent.EXTRA_STREAM, wat).also { it.clipData = android.content.ClipData.newRawUri(null, wat) }.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION),
)

/** Openen in een andere app; deze app zelf staat niet in de lijst. */
fun Context.openElders(wat: Uri, type: String) {
    val zelf = packageManager.queryIntentActivities(Intent(Intent.ACTION_VIEW).setDataAndType(wat, type), 0).filter { it.activityInfo.packageName == packageName }
        .map { android.content.ComponentName(packageName, it.activityInfo.name) }
    kies(Intent(Intent.ACTION_VIEW).setDataAndType(wat, type).addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION), zelf.toTypedArray())
}

private fun Context.kies(wat: Intent, zonder: Array<android.content.ComponentName> = emptyArray()) {
    try {
        startActivity(Intent.createChooser(wat, null).putExtra(Intent.EXTRA_EXCLUDE_COMPONENTS, zonder))
    } catch (_: SecurityException) {
        meld("The app this came from doesn't allow sharing it")
    }
}
