package nl.ltc.deel

import android.content.Context
import android.graphics.Bitmap
import android.util.LruCache
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val geheugen = object : LruCache<String, Bitmap>(48 * 1024) {
    override fun sizeOf(key: String, value: Bitmap) = value.byteCount / 1024
}
private val zonderPlaatje = java.util.Collections.synchronizedSet(HashSet<String>())
// een paar tegelijk: meer maakt het scrollen juist trager
private val lader = Dispatchers.IO.limitedParallelism(3)

/** Een plaatje dat in de achtergrond wordt gemaakt en even bewaard blijft. Tot die tijd, of als het niet lukt, staat [anders] er. */
@Composable
fun Plaatje(sleutel: String, modifier: Modifier = Modifier, schaal: ContentScale = ContentScale.Crop, anders: @Composable BoxScope.() -> Unit, maak: suspend (Context) -> Bitmap?) {
    val context = LocalContext.current.applicationContext
    val beeld by produceState(geheugen[sleutel], sleutel) {
        value = geheugen[sleutel]
        if (value == null && sleutel !in zonderPlaatje) value = withContext(lader) {
            val nieuw = try {
                maak(context)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }
            if (nieuw != null) geheugen.put(sleutel, nieuw) else zonderPlaatje.add(sleutel)
            nieuw
        }
    }
    Box(contentAlignment = Alignment.Center, modifier = modifier.background(LtcKleuren.vlak3)) {
        val b = beeld
        if (b == null) anders() else Image(b.asImageBitmap(), null, contentScale = schaal, modifier = Modifier.fillMaxSize())
    }
}
