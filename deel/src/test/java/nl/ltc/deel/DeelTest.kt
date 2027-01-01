package nl.ltc.deel

import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DeelTest {
    private val alleenDownloads = mapOf("" to false, "Download/" to true)

    @Test fun `alleen downloads en alles eronder`() {
        assertTrue(magMap("Download/", alleenDownloads))
        assertTrue(magMap("Download/reis/", alleenDownloads))
        assertFalse(magMap("DCIM/Camera/", alleenDownloads))
        assertFalse(magMap("Android/media/com.whatsapp/WhatsApp/Media/WhatsApp Video/", alleenDownloads))
        // een map die toevallig zo begint, is geen map eronder
        assertFalse(magMap("Download2/", alleenDownloads))
    }

    @Test fun `een map eronder kan een eigen keuze hebben`() {
        val regels = zetMap("Download/Telegram/", false, alleenDownloads)
        assertFalse(magMap("Download/Telegram/oud/", regels))
        assertTrue(magMap("Download/", regels))
        assertTrue(magMap("Download/Telegram/", zetMap("Download/", true, regels)))
    }

    @Test fun `zonder regels is alles uit`() = assertFalse(magMap("Download/", emptyMap()))

    @Test fun `zoeken let niet op accenten, hoofdletters of volgorde`() {
        assertTrue(past("cafe parijs", "Parijs - Café.mp4"))
        assertFalse(past("cafe rome", "Parijs - Café.mp4"))
        assertTrue(past("", "iets"))
    }

    @Test fun teksten() {
        assertEquals("1:05", duurTekst(65_000))
        assertEquals("2:03:04", duurTekst(7_384_000))
        assertEquals("0:00", duurTekst(-5))
        assertEquals("reis", mapNaam("Download/reis/"))
        assertEquals("Phone", mapNaam(""))
        val dag = LocalDate.of(2027, 1, 1)
        fun moment(s: String) = java.time.Instant.parse(s).toEpochMilli()
        assertEquals("today 10:30", momentTekst(moment("2027-01-01T10:30:00Z"), dag, ZoneOffset.UTC))
        assertEquals("yesterday 23:59", momentTekst(moment("2026-12-31T23:59:00Z"), dag, ZoneOffset.UTC))
        assertEquals("30 Dec 2026", momentTekst(moment("2026-12-30T08:00:00Z"), dag, ZoneOffset.UTC).replace(".", ""))
    }
}
