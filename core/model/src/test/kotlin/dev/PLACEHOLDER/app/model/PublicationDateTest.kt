package dev.PLACEHOLDER.app.model
import org.junit.Assert.*
import org.junit.Test
import java.time.*
import java.util.Locale
class PublicationDateTest {
    private val locale = Locale.forLanguageTag("tr-TR")
    private val zone = ZoneId.of("Europe/Istanbul")
    private fun item(text: String? = null, known: Boolean = false) = VideoItem("id", "Title", "Channel", "https://example.test", publishedText = text,
        publishedAtMs = Instant.parse("2026-11-20T07:09:28Z").toEpochMilli(), publishedTimeKnown = known)
    @Test fun datesAreShortAndOnlyConfirmedTimesAppearInDetails() {
        val short = publicationLabel(item(known = true), locale = locale, zone = zone)!!
        assertFalse(short.contains(":")); assertFalse(short.contains("Europe"))
        assertTrue(publicationLabel(item(known = true), true, locale, zone)!!.contains("10:09"))
        assertFalse(publicationLabel(item(), true, locale, zone)!!.contains(":"))
    }
    @Test fun relativeDatesStayHumanAndIsoDebugDetailsAreRemoved() {
        assertEquals("2 gün önce", publicationLabel(item("2 gün önce"), true, locale, zone))
        val parsed = item().copy(publishedAtMs = null, publishedText = "2026-11-20T10:09:28+03:00[Europe/Istanbul]")
        assertFalse(publicationLabel(parsed, false, locale, zone)!!.contains("["))
        assertTrue(publicationLabel(parsed, true, locale, zone)!!.contains("10:09"))
        assertNull(publicationLabel(item().copy(publishedAtMs = null, publishedText = null), locale = locale, zone = zone))
    }
}
