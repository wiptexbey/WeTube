package dev.PLACEHOLDER.app.model

import org.junit.Assert.*
import org.junit.Test

class WatchProgressTest {
    private val video = VideoItem("id", "Title", "Channel", "https://example.test", durationSeconds = 100)
    @Test fun progressMatchesTheSavedPositionWithoutRoundingToTheEnd() {
        assertEquals(0f, videoWatchFraction(video, null), 0f)
        assertEquals(0.4f, videoWatchFraction(video, 40_000), 0.0001f)
        assertEquals(0.96f, videoWatchFraction(video, 96_000), 0.0001f)
        assertEquals(0.001f, videoWatchFraction(video, 100), 0.00001f)
        assertEquals(1f, videoWatchFraction(video, 100_000), 0f)
    }
    @Test fun missingAndInvalidDurationsNeverPretendTheVideoWasCompleted() {
        assertEquals(0f, videoWatchFraction(video.copy(isLive = true), 50_000), 0f)
        assertEquals(0f, videoWatchFraction(video.copy(durationSeconds = 0), 50_000), 0f)
        assertEquals(1f, videoWatchFraction(video, Long.MAX_VALUE), 0f)
        assertEquals(0f, videoWatchFraction(video, -1), 0f)
    }
}
