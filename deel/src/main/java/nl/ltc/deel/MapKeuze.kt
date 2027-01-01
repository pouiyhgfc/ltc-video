package nl.ltc.deel

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Welke mappen de app laat zien. Mappen zijn paden vanaf de hoofdmap van de telefoon, met een / aan het eind: "Download/reis/".
 * Een keuze geldt ook voor alles eronder, tenzij een map daaronder een eigen keuze heeft. De lege naam is "al het andere".
 */
fun magMap(map: String, regels: Map<String, Boolean>): Boolean =
    regels.filterKeys { map.startsWith(it) }.maxByOrNull { it.key.length }?.value ?: false

/** Een map aan- of uitzetten wist de eigen keuzes van de mappen eronder: wat je ziet, is wat je kiest. */
fun zetMap(map: String, aan: Boolean, regels: Map<String, Boolean>): Map<String, Boolean> =
    regels.filterKeys { !it.startsWith(map) } + (map to aan)

class MapKeuze(context: Context, private val standaard: Map<String, Boolean>) {
    private val bewaard = context.getSharedPreferences("mappen", Context.MODE_PRIVATE)
    private val _regels = MutableStateFlow(lees())
    val regels: StateFlow<Map<String, Boolean>> = _regels

    fun zet(map: String, aan: Boolean) = bewaar(zetMap(map, aan, _regels.value))

    fun herstel() = bewaar(standaard)

    private fun lees(): Map<String, Boolean> = bewaard.all.mapNotNull { (map, aan) -> (aan as? Boolean)?.let { map to it } }.toMap().ifEmpty { standaard }

    private fun bewaar(nieuw: Map<String, Boolean>) {
        _regels.value = nieuw
        bewaard.edit {
            clear()
            nieuw.forEach { (map, aan) -> putBoolean(map, aan) }
        }
    }
}

/** "Download/reis/" wordt "reis", en de hoofdmap zelf "Phone". */
fun mapNaam(map: String): String = map.trimEnd('/').substringAfterLast('/').ifEmpty { "Phone" }

/** Download › reis */
fun mapPad(map: String): String = map.trimEnd('/').replace("/", " › ").ifEmpty { "Phone" }
