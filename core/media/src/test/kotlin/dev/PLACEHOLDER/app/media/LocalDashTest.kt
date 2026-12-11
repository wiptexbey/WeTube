package dev.PLACEHOLDER.app.media

import dev.PLACEHOLDER.app.model.AudioTrack
import dev.PLACEHOLDER.app.model.Mp4Ranges
import dev.PLACEHOLDER.app.model.PlaybackPlan
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.model.VideoTrack
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.w3c.dom.Element

class LocalDashTest {
    @Test fun highResolutionWebmAndAv1StayInSeparateAdaptationSets() {
        val source = plan.copy(videoTracks = plan.videoTracks +
            track(2160, 3840, 15_000_000).copy(mimeType = "video/webm", codecs = "vp09.00.51.08") +
            track(4320, 7680, 35_000_000).copy(codecs = "av01.0.16M.08"))
        val dash = requireNotNull(source.localDash(null))
        val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(dash.manifest.byteInputStream())
        assertEquals(4, xml.getElementsByTagName("AdaptationSet").length)
        assertEquals(5, xml.getElementsByTagName("Representation").length)
        org.junit.Assert.assertTrue(dash.manifest.contains("height=\"2160\""))
        org.junit.Assert.assertTrue(dash.manifest.contains("height=\"4320\""))
        org.junit.Assert.assertNotNull(source.localDash(null, 2160))
    }

    private val ranges = Mp4Ranges(0, 699, 700, 999)
    private val plan = PlaybackPlan(
        video = VideoItem(
            "id",
            "title",
            "channel",
            "https://example.test/watch",
            durationSeconds = 90,
        ),
        videoTracks = listOf(
            track(480, 854, 800_000),
            track(1080, 1920, 4_000_000),
        ),
        audioTracks = listOf(
            AudioTrack(
                "https://example.test/audio",
                "audio/mp4",
                128,
                codecs = "mp4a.40.2",
                ranges = ranges,
            ),
        ),
    )

    @Test fun `manifest contains both video qualities and preserves signed URL query parameters`() {
        val dash = requireNotNull(plan.localDash(null))
        val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(dash.manifest.byteInputStream())
        val representations = xml.getElementsByTagName("Representation")
        assertEquals(3, representations.length)
        assertEquals("1080", (representations.item(1) as Element).getAttribute("height"))
        assertEquals(
            "700-999",
            (xml.getElementsByTagName("SegmentBase").item(0) as Element)
                .getAttribute("indexRange"),
        )
        val firstBaseUrl = xml.getElementsByTagName("BaseURL").item(0).textContent
        assertEquals(plan.videoTracks.first().url, firstBaseUrl)
    }

    @Test fun `unsupported tracks and requested audio language leave direct playback available`() {
        assertNull(plan.localDash("tr"))
        assertNull(plan.copy(isLive = true).localDash(null))
        val invalidTrack = plan.videoTracks.first().copy(ranges = null)
        assertNull(
            plan.copy(videoTracks = listOf(invalidTrack, plan.videoTracks.last())).localDash(null),
        )
    }

    @Test fun `manual quality only uses local DASH when the exact height is present`() {
        val dash = requireNotNull(plan.localDash(null, requiredHeight = 1080))
        val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(dash.manifest.byteInputStream())
        val representations = xml.getElementsByTagName("Representation")
        assertEquals(3, representations.length)
        assertEquals("1080", (representations.item(1) as Element).getAttribute("height"))
        assertEquals(plan.videoTracks.first().url, dash.baseUrl)
        assertNull(dash.fixedHeight)
        assertNull(plan.localDash(null, requiredHeight = 720))
    }

    @Test fun `manual quality uses the short edge of portrait video`() {
        val portrait = plan.copy(videoTracks = listOf(track(1920, 1080, 4_000_000)))
        val dash = requireNotNull(portrait.localDash(null, requiredHeight = 1080))
        val xml = DocumentBuilderFactory.newInstance().newDocumentBuilder()
            .parse(dash.manifest.byteInputStream())
        val video = xml.getElementsByTagName("Representation").item(0) as Element
        assertEquals("1080", video.getAttribute("width"))
        assertEquals("1920", video.getAttribute("height"))
    }

    private fun track(height: Int, width: Int, bitrate: Int) = VideoTrack(
        "https://example.test/$height?token=abc&expire=999",
        "video/mp4", height, true, "avc1.640028", bitrate, width, 30, ranges,
    )
}
