package dev.PLACEHOLDER.app.extractor

import kotlinx.serialization.json.*
import org.junit.Assert.*
import org.junit.Test

class SubscriberNumbersTest {
    @Test fun legacyChannelHeaderSubtitleAlsoKeepsItsMultiplier() {
        val raw = """{"header":{"c4TabbedHeaderRenderer":{"subtitle":{"simpleText":"3 Mn abone"}}}}"""
        val normalized = com.grack.nanojson.JsonParser.`object`().from(normalizeSubscriberMetadata(raw))
        val text = org.schabi.newpipe.extractor.services.youtube.YoutubeParsingHelper.getTextFromObject(
            normalized.getObject("header").getObject("c4TabbedHeaderRenderer").getObject("subtitle"))
        assertEquals(3_000_000L, org.schabi.newpipe.extractor.utils.Utils.mixedNumberWordToLong(text))
    }
    @Test fun realChannelReaderPreservesMillionsWhenSubscriberTextContainsTheHandle() {
        val raw = """{"subscriberCountText":{"simpleText":"@creator"},"videoCountText":{"simpleText":"3 Mn abone"}}"""
        val parsed = com.grack.nanojson.JsonParser.`object`().from(normalizeSubscriberMetadata(raw))
        val reader = org.schabi.newpipe.extractor.services.youtube.extractors.YoutubeChannelInfoItemExtractor(parsed)
        assertEquals(3_000_000L, reader.subscriberCount)
    }
    @Test fun realVideoCountLabelsAreNotRewrittenAsSubscribers() {
        val raw = """{"subscriberCountText":{"simpleText":"@creator"},"videoCountText":{"simpleText":"3 Mn video"}}"""
        val result = Json.parseToJsonElement(normalizeSubscriberMetadata(raw)).jsonObject
        assertEquals("3 Mn video", result["videoCountText"]!!.jsonObject["simpleText"]!!.jsonPrimitive.content)
    }
    @Test fun embeddedChannelMetadataKeepsItsUnitsWithoutChangingHtmlOrTitle() {
        val html = """<html><script>var ytInitialData = {"subscriberCountText":{"simpleText":"3 Mn abone"},"title":{"simpleText":"brace } inside title"}};</script></html>"""
        val result = normalizeSubscriberMetadata(html)
        assertTrue(result.startsWith("<html><script>var ytInitialData = "))
        assertTrue(result.endsWith(";</script></html>"))
        assertTrue(result.contains("3000000 subscribers"))
        assertTrue(result.contains("brace } inside title"))
    }
    @Test fun embeddedTitlesCannotPrematurelyCloseTheScript() {
        val html = """<script>var ytInitialData = {"subscriberCountText":{"simpleText":"3 Mn abone"},"title":{"simpleText":"\u003c/script\u003e"}};</script>"""
        val normalized = normalizeSubscriberMetadata(html)
        assertEquals(1, Regex("</script>").findAll(normalized).count())
        assertTrue(normalized.contains("3000000 subscribers"))
    }
    @Test fun unicodeSpacesAndBareSubscriberUnitsKeepTheirMultiplier() {
        assertEquals(3_000_000L, localizedSubscriberNumber("3\u00a0Mn abone"))
        assertEquals(3_200_000L, localizedSubscriberNumber("3,2\u202fMn", allowBare = true))
        assertEquals(2_500_000L, localizedSubscriberNumber("2,5 Mio. Abonnenten"))
        assertEquals(3_000_000L, localizedSubscriberNumber("3 M de suscriptores"))
        assertNull(localizedSubscriberNumber("3 Mn görüntüleme", allowBare = true))
    }
    @Test fun splitSubscriberRunsAreReadAsOneLabel() {
        val raw = """{"subscriberCountText":{"runs":[{"text":"3"},{"text":" Mn abone"}]},"title":{"simpleText":"3 Mn abone"}}"""
        val result = Json.parseToJsonElement(normalizeSubscriberMetadata(raw)).jsonObject
        assertEquals("3000000 subscribers", result["subscriberCountText"]!!.jsonObject["simpleText"]!!.jsonPrimitive.content)
        assertEquals("3 Mn abone", result["title"]!!.jsonObject["simpleText"]!!.jsonPrimitive.content)
    }
    @Test fun localizedUnitsDoNotBecomeSmallIntegers() {
        assertEquals(387_000L, localizedSubscriberNumber("387 B abone"))
        assertEquals(1_230_000L, localizedSubscriberNumber("1,23 Mn abone"))
        assertEquals(2_000_000_000L, localizedSubscriberNumber("2 Mr abone"))
        assertNull(localizedSubscriberNumber("387 subscribers"))
        assertNull(localizedSubscriberNumber("387 B görüntüleme"))
    }
    @Test fun onlySubscriberMetadataIsNormalized() {
        val raw = """{"subscriberCountText":{"simpleText":"387 B abone"},"title":{"simpleText":"387 B abone"},"contentMetadataViewModel":{"metadataRows":[{"metadataParts":[{"text":{"content":"1,2 Mn abone"}},{"text":{"content":"123 video"}}]}]}}"""
        val normalized = Json.parseToJsonElement(normalizeSubscriberMetadata(raw)).jsonObject
        assertEquals("387000 subscribers", normalized["subscriberCountText"]!!.jsonObject["simpleText"]!!.jsonPrimitive.content)
        assertEquals("387 B abone", normalized["title"]!!.jsonObject["simpleText"]!!.jsonPrimitive.content)
        assertTrue(normalizeSubscriberMetadata(raw).contains("1200000 subscribers"))
        assertTrue(normalizeSubscriberMetadata(raw).contains("123 video"))
    }
}
