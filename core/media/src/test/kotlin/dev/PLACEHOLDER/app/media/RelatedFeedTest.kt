package dev.PLACEHOLDER.app.media

import dev.PLACEHOLDER.app.model.VideoItem
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

class RelatedFeedTest {
    private fun video(id: String, live: Boolean = false) = VideoItem(id, id, "channel", "https://test/$id", isLive = live)

    @Test fun followsRelatedSourcesWithoutDuplicatesOrLiveInserts() = runTest {
        val feed = RelatedFeed(video("a"), listOf(video("b")), false)
        val visited = mutableListOf<String>()
        val first = feed.next { url ->
            visited.add(url)
            if (url.endsWith("a")) listOf(video("b")) else listOf(video("a"), video("c"), video("live", true))
        }
        assertEquals(listOf("c"), first.map { it.id })
        assertEquals(listOf("https://test/a", "https://test/b"), visited)
        assertEquals(listOf("d"), feed.next { listOf(video("d")) }.map { it.id })
    }

    @Test fun failureKeepsSourceForRetryAndEmptySourcesStop() = runTest {
        val feed = RelatedFeed(video("a"), emptyList(), false)
        try { feed.next { throw java.io.IOException("offline") }; fail("Expected failure") } catch (_: java.io.IOException) { }
        assertTrue(feed.hasMore)
        var retried = ""
        assertEquals(listOf("b"), feed.next { retried = it; listOf(video("b")) }.map { it.id })
        assertEquals("https://test/a", retried)
        assertTrue(feed.next { emptyList() }.isEmpty())
        assertFalse(feed.hasMore)
    }

    @Test fun continuesForTwentyPagesAndDoesNotEndOnFourDuplicateSources() = runTest {
        val initial = (1..6).map { video("seed$it") }
        val feed = RelatedFeed(video("a"), initial, false)
        var calls = 0
        assertTrue(feed.next { calls++; initial }.isEmpty())
        assertTrue(feed.hasMore)
        repeat(20) { page ->
            val items = feed.next { listOf(video("page$page")) }
            assertEquals(listOf("page$page"), items.map { it.id })
        }
        assertEquals(4, calls)
    }

    @Test fun openingQueuedVideoKeepsPlaylistOrderAndFlags() {
        val queue = PlaybackQueueState(listOf(video("a"), video("b")), 0, music = true, playlist = true)
        val opened = queue.openPlan(video("b").copy(title = "Updated"))
        assertEquals(listOf("a", "b"), opened.videos.map { it.id })
        assertEquals(1, opened.currentIndex)
        assertTrue(opened.music)
        assertTrue(opened.playlist)
        assertEquals("Updated", opened.videos[1].title)
        val independent = opened.openPlan(video("c"))
        assertEquals(listOf("c"), independent.videos.map { it.id })
        assertEquals(0, independent.currentIndex)
        assertFalse(independent.playlist)
    }
}
