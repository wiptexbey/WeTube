package dev.PLACEHOLDER.app.model

import org.junit.Assert.*
import org.junit.Test

class CoverPrefetchTest {
    private val videos = (0..9).map { VideoItem("id$it", "Video", "Channel", "https://example.test/$it") }
    @Test fun onlyTheNextThreeCoversAreSelectedAndTheWindowMovesWithScrolling() {
        assertEquals(listOf("id3", "id4", "id5"), nextVideoCoverWindow(videos, listOf("id1", "id2")).map { it.id })
        assertEquals(listOf("id4", "id5", "id6"), nextVideoCoverWindow(videos, listOf("youtube:id3")).map { it.id })
        assertEquals(videos.take(3), nextVideoCoverWindow(videos, listOf("heading")))
        assertEquals(videos.takeLast(1), nextVideoCoverWindow(videos, listOf("id8")))
        assertTrue(nextVideoCoverWindow(videos, listOf("id9")).isEmpty())
    }
}
