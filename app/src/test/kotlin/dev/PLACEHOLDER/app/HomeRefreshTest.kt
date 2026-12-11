package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.VideoItem
import org.junit.Assert.*
import org.junit.Test

class HomeRefreshTest {
    @Test fun refreshAvoidsVisibleCardsWithoutBlockingTheEntireRecommendationPool() {
        val previous = (0..99).map { video("$it") }
        val excluded = homeExcludedIds(previous, listOf("older"), refreshing = true)
        assertEquals((0..11).map { "$it" }.toSet(), excluded)
        assertFalse("older" in excluded)
        assertTrue("99" in homeExcludedIds(previous, refreshing = false))
        assertTrue("older" in homeExcludedIds(previous, listOf("older"), refreshing = false))
    }
    @Test fun refreshingKeepsExistingCardsAndOnlyEmptyFeedsUseSkeletons() {
        assertFalse(showHomeSkeleton(true, true, false, true))
        assertFalse(showHomeSkeleton(true, false, true, true))
        assertTrue(showHomeSkeleton(false, true, false, true))
        assertTrue(showHomeSkeleton(false, false, false, false))
        assertFalse(showHomeSkeleton(false, false, false, true))
    }
    @Test fun emptyOrFailedSourcesHaveABoundedAutomaticRetryBudget() {
        assertTrue(homeRetryAllowed(0))
        assertTrue(homeRetryAllowed(1))
        assertTrue(homeRetryAllowed(2))
        assertFalse(homeRetryAllowed(3))
        assertFalse(homeRetryAllowed(50))
    }
    @Test fun refreshFailuresDoNotReplaceUsableCardsOrFlashDuringRecovery() {
        assertFalse(showHomeFailure(true, false, false))
        assertFalse(showHomeFailure(false, true, false))
        assertFalse(showHomeFailure(false, false, true))
        assertTrue(showHomeFailure(false, false, false))
    }

    @Test fun discoveryCanContinueAfterAPageEndsButEmptyTerminalPagesStop() {
        assertFalse(homePageExhausted(true, null, true))
        assertFalse(homePageExhausted(false, "next", true))
        assertTrue(homePageExhausted(false, null, true))
        assertTrue(homePageExhausted(true, null, false))
    }

    @Test fun emptyTerminalPagesCanRotateSourcesButHaveABoundedStop() {
        assertFalse(homePageExhausted(false, null, true, emptyPages = 1))
        assertFalse(homePageExhausted(false, null, true, emptyPages = 2))
        assertTrue(homePageExhausted(false, null, true, emptyPages = 3))
        assertTrue(homePageExhausted(true, null, false, emptyPages = 0))
    }

    @Test fun scrollingPastFiveHundredKeepsAppendingWithinABoundedWindow() {
        val first = (0..599).map { video("$it") }
        assertEquals(620, appendHomeVideos(first, (600..619).map { video("$it") }).size)
        val window = appendHomeVideos(first, (600..1099).map { video("$it") })
        assertEquals(HOME_WINDOW_SIZE, window.size)
        assertEquals("1099", window.last().id)
        assertEquals("100", window.first().id)
    }
    @Test fun repeatedContinuationStopsALoopButNewTokensRemainAllowed() {
        val seen = linkedSetOf<String>()
        assertTrue(acceptHomePageToken(seen, "a"))
        assertFalse(acceptHomePageToken(seen, "a"))
        assertFalse(acceptHomePageToken(seen, null))
        repeat(150) { assertTrue(acceptHomePageToken(seen, "$it")) }
        assertEquals(128, seen.size)
    }

    @Test fun appendedPageKeepsVisibleOrderAndSeparatesBoundaryCreator() {
        val old = listOf(video("a").copy(channel = "A"), video("b").copy(channel = "B"))
        val incoming = listOf(video("c").copy(channel = "B"), video("d").copy(channel = "A"), video("a"))
        val result = appendHomeVideos(old, incoming)
        assertEquals(old, result.take(old.size))
        assertEquals(listOf("a", "b", "d", "c"), result.map { it.id })
        assertEquals(old, appendHomeVideos(old, old))
    }

    private fun video(id: String, title: String = id) = VideoItem(id, title, "Channel $id", "https://example.test/$id")
    @Test fun refreshKeepsExistingCardsAndPlacesFreshResultsFirstWithoutDuplicates() {
        val old = listOf(video("a"), video("b"))
        assertEquals(old, refreshedHomeVideos(old, emptyList()))
        val refreshed = refreshedHomeVideos(old, listOf(video("c"), video("a", "Updated")))
        assertEquals(listOf("c", "a", "b"), refreshed.map { it.id })
        assertEquals("Updated", refreshed[1].title)
        assertEquals(HOME_WINDOW_SIZE, refreshedHomeVideos((0..1200).map { video("$it") }, listOf(video("new"))).size)
    }
}
