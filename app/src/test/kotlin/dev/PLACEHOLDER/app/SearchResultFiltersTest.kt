package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.SearchResult
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.navigation.SearchDuration
import dev.PLACEHOLDER.app.navigation.SearchOrder
import dev.PLACEHOLDER.app.navigation.filterSearchVideos
import org.junit.Assert.assertEquals
import org.junit.Test

class SearchResultFiltersTest {
    @Test fun durationKeepsBoundaryValuesAndNewestSortKeepsUnknownDatesLast() {
        val items = listOf(video(0), video(240), video(1200, 200), video(1201, 100), video(239, 150))

        fun durations(duration: SearchDuration, order: SearchOrder = SearchOrder.SOURCE) =
            filterSearchVideos(items, duration, order).map { it.video.durationSeconds }

        assertEquals(listOf(239L), durations(SearchDuration.SHORT))
        assertEquals(listOf(240L, 1200L), durations(SearchDuration.MEDIUM))
        assertEquals(listOf(1201L), durations(SearchDuration.LONG))
        assertEquals(listOf(1200L, 239L, 1201L, 0L, 240L), durations(SearchDuration.ALL, SearchOrder.NEWEST))
        assertEquals(listOf(239L, 240L, 1200L, 1201L, 0L), durations(SearchDuration.ALL, SearchOrder.SHORTEST))
    }

    private fun video(seconds: Long, date: Long? = null) = SearchResult.Video(
        VideoItem("$seconds", "Video", "Creator", "https://example.test/$seconds",
            durationSeconds = seconds, publishedAtMs = date),
    )
}
