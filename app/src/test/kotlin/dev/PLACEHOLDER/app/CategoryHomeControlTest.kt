package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.VideoItem
import org.junit.Assert.*
import org.junit.Test

class CategoryHomeControlTest {
    @Test fun homeTapScrollsThenRefreshesAndIgnoresBusyRepeatedTaps() {
        assertEquals(HomeTapAction.TOP, homeTapAction(5, 0, false, false))
        assertEquals(HomeTapAction.TOP, homeTapAction(0, 10, false, false))
        assertEquals(HomeTapAction.REFRESH, homeTapAction(0, 0, false, false))
        assertEquals(HomeTapAction.IGNORE, homeTapAction(0, 0, true, false))
        assertEquals(HomeTapAction.IGNORE, homeTapAction(5, 0, false, true))
    }
    @Test fun emptyPagesUseBoundedRetryBackoff() {
        assertEquals(listOf(2000L,4000L,8000L,30000L,30000L), (1..5).map(::categoryRetryDelay))
    }
    @Test fun boundedFeedRetainsTheVisibleAnchor() {
        val old = (0..999).map { VideoItem("$it", "Track $it", "Artist", "https://example.test/$it", isMusic = true, isSong = true) }
        val more = (1000..1023).map { old.first().copy(id = "$it", title = "Track $it") }
        val merged = mergeCategoryFeed("Müzik", old, more, true, "980")
        assertEquals(HOME_WINDOW_SIZE, merged.size)
        assertTrue(merged.any { it.id == "980" })
        assertEquals("1023", merged.last().id)
    }
    @org.junit.Test fun generalRefreshReplacesStaleRecommendationsButFailureKeepsTheScreen() {
        val old = listOf(dev.PLACEHOLDER.app.model.VideoItem("old", "Old", "Creator", "https://example.test/old"))
        val fresh = listOf(old.first().copy(id = "new"))
        org.junit.Assert.assertEquals(fresh, mergeCategoryFeed("Tümü", old, fresh, false))
        org.junit.Assert.assertEquals(old, mergeCategoryFeed("Tümü", old, emptyList(), false))
    }
}
