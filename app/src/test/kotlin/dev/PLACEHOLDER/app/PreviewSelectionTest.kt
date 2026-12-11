package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.*
import org.junit.Assert.*
import org.junit.Test

class PreviewSelectionTest {
    private val video = VideoItem("id", "Video", "Channel", "https://www.youtube.com/watch?v=abcdefghijk")
    @Test fun combinedLowResolutionAvoidsASecondAudioRequest() {
        val plan = PlaybackPlan(video, listOf(
            VideoTrack("https://test/video", "video/mp4", 360, true),
            VideoTrack("https://test/combined", "video/mp4", 360, false),
        ), listOf(AudioTrack("https://test/audio", "audio/mp4", 128000)))
        val result = previewSelection(plan)
        assertEquals("https://test/combined", result.url)
        assertNull(result.audioUrl)
    }
    @Test fun higherResolutionAndAdaptiveOnlyVideosStillHaveAPreview() {
        val high = PlaybackPlan(video, listOf(VideoTrack("https://test/720", "video/mp4", 720, false)), emptyList())
        assertEquals(720, previewSelection(high).height)
        val adaptive = PlaybackPlan(video, emptyList(), emptyList(), hlsUrl = "https://test/master.m3u8")
        assertEquals("https://test/master.m3u8", previewSelection(adaptive).url)
    }
}
