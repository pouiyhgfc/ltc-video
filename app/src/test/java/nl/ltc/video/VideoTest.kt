package nl.ltc.video

import org.junit.Assert.assertEquals
import org.junit.Test

class VideoTest {
    @Test fun `alleen halverwege een lange video gaat verder`() {
        val uur = 3_600_000L
        assertEquals(1_800_000L, verderVanaf(1_800_000, uur))
        assertEquals(0L, verderVanaf(5_000, uur))
        assertEquals(0L, verderVanaf(uur - 60_000, uur))
        assertEquals(0L, verderVanaf(60_000, 120_000))
        assertEquals(0L, verderVanaf(60_000, -1))
    }

    @Test fun `ondertitels in oude en nieuwe tekens`() {
        assertEquals("één café", leesTekst("één café".toByteArray(Charsets.UTF_8)))
        assertEquals("één café", leesTekst("één café".toByteArray(charset("windows-1252"))))
        assertEquals("سلام", leesTekst("سلام".toByteArray(Charsets.UTF_8)))
    }

    @Test fun `titel zonder het einde`() {
        assertEquals("Film.2024", titelVan("Film.2024.mkv"))
        assertEquals("los", titelVan("los"))
        assertEquals(".mp4", titelVan(".mp4"))
    }
}
