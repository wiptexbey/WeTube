package dev.PLACEHOLDER.app.model

import org.junit.Assert.*
import org.junit.Test

class FeedDiversityTest {
    private fun video(id: String, channel: String) = VideoItem(id, id, channel, "https://example.test/$id")
    @Test fun freshVideosMoveForwardWithoutAdjacentCreators() {
        val now = 2_000_000_000L
        val input = listOf(video("old", "One").copy(publishedAtMs = now - 900_000_000),
            video("new", "Two").copy(publishedAtMs = now - 1000),
            video("new2", "Two").copy(publishedAtMs = now - 2000), video("other", "Three"))
        val result = freshDiverseFeed(input, now = now)
        assertEquals("new", result.first().id)
        assertTrue(result.zipWithNext().all { (a, b) -> videoCreatorKey(a) != videoCreatorKey(b) })
        assertEquals(4, result.size)
    }
    @Test fun alternatingOrderIsPreservedAndDuplicatesAreRemoved() {
        val input = listOf(video("a", "One"), video("b", "Two"), video("c", "One"))
        assertEquals(input, diverseVideoFeed(input + input))
        assertEquals(input, diverseVideoFeed(diverseVideoFeed(input)))
    }
    @Test fun adjacentCreatorsAreSeparatedIncludingAtPageBoundaries() {
        val old = listOf(video("a", "One"), video("b", "Two"))
        val incoming = listOf(video("c", "Two"), video("d", "Two"), video("e", "Three"), video("f", "One"))
        val result = diverseVideoFeed(old + incoming)
        assertEquals(old, result.take(2))
        assertTrue(result.zipWithNext().all { (a, b) -> videoCreatorKey(a) != videoCreatorKey(b) })
        assertEquals(6, result.size)
    }
    @Test fun aSingleRemainingCreatorDoesNotProduceAnAdjacentTail() {
        val input = (0..19).map { video("$it", "One") } + video("other", "Two")
        val result = diverseVideoFeed(input)
        assertEquals(listOf("0", "other", "1"), result.map { it.id })
        assertEquals(1, diverseVideoFeed(input.take(20)).size)
        assertEquals(2, diverseVideoFeed(input, 2).size)
        assertTrue(diverseVideoFeed(input, 0).isEmpty())
    }
}
