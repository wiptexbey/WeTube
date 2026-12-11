package dev.PLACEHOLDER.app.data.repository
import dev.PLACEHOLDER.app.model.VideoItem
import org.junit.Assert.*
import org.junit.Test
class ShortFeedMemoryTest {
    private fun short(id: String, channel: String, title: String = "Bilim deneyi") = VideoItem(id, title, channel, "https://example.test/$id", isShort = true)
    @Test fun excludesSeenFailedWatchedAndQueuedWithoutRecyclingThem() {
        val input = listOf(short("seen", "A"), short("failed", "B"), short("watched", "C"), short("queued", "D"), short("new", "E"))
        assertEquals(listOf("new"), rankShortFeed(input, listOf(input[2]), setOf("seen"), setOf("failed"), emptyList(), listOf(input[3])).map { it.id })
        assertTrue(rankShortFeed(input, input, emptySet(), emptySet(), emptyList(), emptyList()).isEmpty())
    }
    @Test fun prefersUnderexposedCreatorsAndAvoidsAdjacentRepeats() {
        val input = (1..8).map { short("a$it", "A") } + short("b1", "B") + short("c1", "C")
        val ranked = rankShortFeed(input, emptyList(), emptySet(), emptySet(), listOf("a", "a", "a"), emptyList())
        assertEquals("B", ranked.first().channel)
        assertTrue(ranked.count { it.channel == "A" } <= 2)
        assertTrue(ranked.zipWithNext().all { (a, b) -> a.channel != b.channel })
    }
}
