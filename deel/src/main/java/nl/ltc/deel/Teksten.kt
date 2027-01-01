package nl.ltc.deel

import android.content.Context
import android.text.format.Formatter
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** 1:05 of 2:03:04 */
fun duurTekst(ms: Long): String {
    val seconden = (ms / 1000).coerceAtLeast(0)
    val eind = "%02d".format(seconden % 60)
    return if (seconden < 3600) "${seconden / 60}:$eind" else "${seconden / 3600}:${"%02d".format(seconden / 60 % 60)}:$eind"
}

fun grootteTekst(context: Context, bytes: Long): String = Formatter.formatShortFileSize(context, bytes)

private val DATUM = DateTimeFormatter.ofPattern("d MMM yyyy", TAAL)
private val TIJD = DateTimeFormatter.ofPattern("HH:mm", TAAL)

/** Vandaag en gisteren met naam, anders de datum. */
fun momentTekst(moment: Long, vandaag: LocalDate = LocalDate.now(), zone: ZoneId = ZoneId.systemDefault()): String {
    val tijd = Instant.ofEpochMilli(moment).atZone(zone)
    return when (tijd.toLocalDate()) {
        vandaag -> "today ${TIJD.format(tijd)}"
        vandaag.minusDays(1) -> "yesterday ${TIJD.format(tijd)}"
        else -> DATUM.format(tijd)
    }
}

/** Zoeken zonder te letten op hoofdletters of accenten; alle woorden moeten voorkomen, in welke volgorde ook. */
fun past(vraag: String, vararg velden: String): Boolean {
    val alles = velden.joinToString(" ") { it.kaal() }
    return vraag.kaal().split(' ').all { it in alles }
}

private val ACCENTEN = Regex("\\p{Mn}+")
fun String.kaal(): String = ACCENTEN.replace(java.text.Normalizer.normalize(this, java.text.Normalizer.Form.NFD), "").lowercase(TAAL).trim()
