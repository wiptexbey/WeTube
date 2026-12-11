package dev.PLACEHOLDER.app.data.repository
import dev.PLACEHOLDER.app.model.VideoItem
import org.junit.Assert.*
import org.junit.Test
class GeneralShortFilterTest {
    @Test fun allFeedRejectsFlaggedShortsAndUnflaggedShortClips() {
        val short = VideoItem("s", "Short clip", "Channel", "https://example.test/s", durationSeconds = 180)
        val flagged = short.copy(id = "f", isShort = true, durationSeconds = 0)
        val regular = short.copy(id = "r", durationSeconds = 181)
        val unknown = short.copy(id = "u", durationSeconds = 0)
        val live = short.copy(id = "l", isLive = true)
        val accepted = generalFeedVideos(listOf(short, flagged, regular, unknown, live))
        assertEquals(listOf(regular, unknown, live), accepted)
        assertEquals(listOf(regular, unknown, live), generalDiscoveryCandidates(listOf(short, flagged, regular, unknown, live), RecommendationProfile(), "en"))
        assertFalse(matchesRecommendationCategory(short, "Tümü"))
        assertFalse(matchesRecommendationCategory(flagged, "Tümü"))
        assertTrue(matchesRecommendationCategory(regular, "Tümü"))
    }
}
