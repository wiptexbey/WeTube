package dev.PLACEHOLDER.app.media

import dev.PLACEHOLDER.app.model.*
import org.junit.Assert.*
import org.junit.Test

class VideoQualityDimensionsTest {
    @Test fun portraitAndRotatedFormatsUseTheirActualSourceQualityLabel() {
        val plan = PlaybackPlan(VideoItem("abcdefghijk", "Video", "Channel", "https://www.youtube.com/watch?v=abcdefghijk"),
            listOf(VideoTrack("https://media.test/1080", "video/mp4", 1080, false, width = 608, sourceQualityHeight = 1080)), emptyList())
        assertEquals(1080, plan.qualityForDimensions(608, 1080))
        assertEquals(1080, plan.qualityForDimensions(1080, 608))
        assertEquals(720, plan.qualityForDimensions(720, 1280))
        assertEquals(0, plan.qualityForDimensions(-1, -1))
        assertEquals(VideoQualitySize(608, 1080, 608, 1080), plan.sizeForQuality(1080, portrait = true))
        assertEquals(VideoQualitySize(720, Int.MAX_VALUE, 720, 0), plan.sizeForQuality(720, portrait = true))
    }
}
