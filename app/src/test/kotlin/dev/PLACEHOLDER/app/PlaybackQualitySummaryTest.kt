package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.media.PlaybackStatus
import dev.PLACEHOLDER.app.model.VideoQuality
import dev.PLACEHOLDER.app.navigation.playbackQualitySummary
import org.junit.Assert.assertEquals
import org.junit.Test

class PlaybackQualitySummaryTest {
    @Test fun manualQualityShowsASeparateActualResolutionWhenTheyDiffer() {
        val status = PlaybackStatus(quality = VideoQuality.P1080, hasVideoFrame = true, height = 720)

        assertEquals("1080p seçildi · 720p oynatılıyor", playbackQualitySummary(status))
        assertEquals("1080p", playbackQualitySummary(status.copy(height = 1080)))
        assertEquals("1080p", playbackQualitySummary(status.copy(hasVideoFrame = false)))
        assertEquals("Otomatik · 720p", playbackQualitySummary(status.copy(quality = VideoQuality.AUTO)))
    }
}
