package nl.ltc.video

import android.content.Context
import androidx.core.content.edit
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Waar je was in een video, en wanneer je daar het laatst keek. */
data class Kijkplek(val plek: Long, val duur: Long, val wanneer: Long) {
    val deel: Float get() = if (duur > 0) (plek.toFloat() / duur).coerceIn(0f, 1f) else 0f
}

/** Waar een video verder moet gaan: 0 als hij kort is, net begonnen was of bijna klaar. */
fun verderVanaf(plek: Long, duur: Long): Long = if (duur >= 3 * 60_000 && plek >= 10_000 && plek < duur * 95 / 100) plek else 0

class KijkGeheugen private constructor(context: Context) {
    private val bewaard = context.getSharedPreferences("kijken", Context.MODE_PRIVATE)
    private val _plekken = MutableStateFlow(lees())
    val plekken: StateFlow<Map<String, Kijkplek>> = _plekken

    fun plek(video: String): Long = _plekken.value[video]?.plek ?: 0

    fun onthoud(video: String, plek: Long, duur: Long) {
        val verder = verderVanaf(plek, duur)
        // de laatste 200 is genoeg, en zo groeit het nooit door
        bewaar(if (verder > 0) _plekken.value + (video to Kijkplek(verder, duur, System.currentTimeMillis())) else _plekken.value - video)
    }

    fun vergeet(video: String) = bewaar(_plekken.value - video)

    private fun bewaar(nieuw: Map<String, Kijkplek>) {
        val houd = nieuw.entries.sortedByDescending { it.value.wanneer }.take(200).associate { it.toPair() }
        _plekken.value = houd
        bewaard.edit {
            clear()
            houd.forEach { (video, p) -> putString(video, "${p.plek},${p.duur},${p.wanneer}") }
        }
    }

    private fun lees(): Map<String, Kijkplek> = bewaard.all.mapNotNull { (video, tekst) ->
        val delen = (tekst as? String)?.split(',')?.mapNotNull { it.toLongOrNull() }
        if (delen?.size == 3) video to Kijkplek(delen[0], delen[1], delen[2]) else null
    }.toMap()

    companion object {
        @Volatile private var zelf: KijkGeheugen? = null
        fun van(context: Context): KijkGeheugen = zelf ?: synchronized(this) { zelf ?: KijkGeheugen(context.applicationContext).also { zelf = it } }
    }
}
