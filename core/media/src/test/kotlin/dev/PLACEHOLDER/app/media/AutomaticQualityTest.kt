package dev.PLACEHOLDER.app.media

import dev.PLACEHOLDER.app.model.*
import org.junit.Assert.*
import org.junit.Test

class AutomaticQualityTest {
    @Test fun hardwareScreenAndMemorySetAnAutomaticCeiling() {
        val supported = setOf(480, 720, 1080, 1440, 2160, 4320)
        assertEquals(VideoQuality.P480, automaticDeviceQuality(true, 2160, supported))
        assertEquals(VideoQuality.P480, automaticDeviceQuality(false, 480, supported))
        assertEquals(VideoQuality.P1080, automaticDeviceQuality(false, 1080, supported))
        assertEquals(VideoQuality.P1080, automaticDeviceQuality(false, 1440, supported))
        assertEquals(VideoQuality.P1080, automaticDeviceQuality(false, 2160, supported))
        assertEquals(VideoQuality.P720, automaticDeviceQuality(false, 2160, setOf(720)))
        assertEquals(VideoQuality.P1080, startupPlaybackQuality(VideoQuality.P4320))
    }
    @Test fun savedHighQualityCannotBypassTheReleaseCeiling() {
        for (quality in listOf(VideoQuality.P1440, VideoQuality.P2160, VideoQuality.P2880, VideoQuality.P4320)) {
            assertEquals(VideoQuality.P1080, releasedPlaybackQuality(quality))
        }
        assertEquals(VideoQuality.AUTO, releasedPlaybackQuality(VideoQuality.AUTO))
        assertEquals(VideoQuality.P480, releasedPlaybackQuality(VideoQuality.P480))
    }
    @Test fun directFallbackUsesMeasuredBandwidthWithinTheDeviceCeiling() {
        val video = VideoItem("id", "Title", "Creator", "https://example.test/video")
        val plan = PlaybackPlan(video, listOf(144 to 200_000, 480 to 1_000_000, 1080 to 4_000_000, 2160 to 15_000_000).map { (height, bitrate) ->
            VideoTrack("https://example.test/$height", "video/mp4", height, false, bitrate = bitrate)
        }, emptyList())
        assertEquals(VideoQuality.P144, directAutomaticQuality(plan, VideoQuality.P4320, 800_000))
        assertEquals(VideoQuality.P1080, directAutomaticQuality(plan, VideoQuality.P4320, 8_000_000))
        assertEquals(VideoQuality.P1080, directAutomaticQuality(plan, VideoQuality.P4320, 40_000_000))
        assertEquals(VideoQuality.P1080, directAutomaticQuality(plan, VideoQuality.P1080, 40_000_000))
    }
}
