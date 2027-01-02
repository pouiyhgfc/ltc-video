package nl.ltc.deel

/**
 * Wat er klaarstaat volgens `update.txt` bij de nieuwste release: regels `naam=waarde`, een lege regel, en dan wat er nieuw is.
 * Geen JSON, zodat dit zonder Android te testen is.
 */
data class Uitgave(val code: Long, val versie: String, val bestand: String, val grootte: Long, val som: String, val nieuw: String) {
    companion object {
        /** null als er iets ontbreekt of vreemd is: dan doen we alsof er geen update is. */
        fun lees(tekst: String): Uitgave? {
            val regels = tekst.replace("\r", "").split("\n")
            val kop = regels.takeWhile { it.isNotBlank() }.associate { it.substringBefore('=').trim() to it.substringAfter('=', "").trim() }
            val versie = kop["versie"]?.takeIf { it.matches(Regex("""\d+(\.\d+){0,3}""")) } ?: return null
            val bestand = kop["bestand"]?.takeIf { it.matches(Regex("""[A-Za-z0-9-]+\.apk""")) } ?: return null
            val som = kop["sha256"]?.lowercase()?.takeIf { it.matches(Regex("[0-9a-f]{64}")) } ?: return null
            val code = kop["code"]?.toLongOrNull()?.takeIf { it > 0 } ?: return null
            val grootte = kop["grootte"]?.toLongOrNull()?.takeIf { it > 0 } ?: return null
            return Uitgave(code, versie, bestand, grootte, som, regels.dropWhile { it.isNotBlank() }.joinToString("\n").trim())
        }
    }
}

private const val UUR = 3_600_000L

/** Hooguit één keer per dag, en na een mislukte poging pas na een uur weer. Een klok die is teruggezet, telt niet. */
fun magKijken(nu: Long, gelukt: Long, geprobeerd: Long): Boolean =
    (nu - gelukt !in 0 until 24 * UUR) && (nu - geprobeerd !in 0 until UUR)
