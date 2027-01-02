package nl.ltc.deel

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UitgaveTest {
    private val som = "ab".repeat(32)
    private val goed = "code=5\nversie=1.3\nbestand=LTC-Video.apk\ngrootte=1234\nsha256=$som\n\nNieuw:\n- iets = anders\n"

    @Test fun `alles wordt gelezen`() =
        assertEquals(Uitgave(5, "1.3", "LTC-Video.apk", 1234, som, "Nieuw:\n- iets = anders"), Uitgave.lees(goed))

    @Test fun `regeleinden van Windows en geen tekst`() =
        assertEquals("", Uitgave.lees(goed.substringBefore("\n\n").replace("\n", "\r\n"))!!.nieuw)

    @Test fun `iets dat ontbreekt of niet klopt, is geen update`() {
        for (regel in goed.substringBefore("\n\n").split("\n")) assertNull(regel, Uitgave.lees(goed.replace("$regel\n", "")))
        assertNull(Uitgave.lees(goed.replace("1.3", "../1.3")))
        assertNull(Uitgave.lees(goed.replace("LTC-Video.apk", "../ander/LTC-Video.apk")))
        assertNull(Uitgave.lees(goed.replace(som, "ab")))
        assertNull(Uitgave.lees("<html>Aanmelden bij wifi</html>"))
        assertNull(Uitgave.lees(""))
    }

    @Test fun `hooguit een keer per dag, en na een fout na een uur`() {
        val uur = 3_600_000L
        val nu = 1_000 * uur
        assertTrue(magKijken(nu, 0, 0))
        assertFalse(magKijken(nu, nu - 23 * uur, nu - 23 * uur))
        assertTrue(magKijken(nu, nu - 24 * uur, nu - 24 * uur))
        assertFalse(magKijken(nu, nu - 30 * uur, nu - uur / 2))
        assertTrue(magKijken(nu, nu - 30 * uur, nu - uur))
        assertTrue("klok teruggezet", magKijken(nu, nu + 5 * uur, nu + 5 * uur))
    }
}
