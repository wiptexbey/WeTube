package dev.PLACEHOLDER.app

import org.junit.Assert.*
import org.junit.Test

class PlaylistPlaybackTest {
    @Test fun pauseOnlyAppliesToTheSameExplicitPlaylist() {
        assertTrue(isCurrentPlaylist(listOf("a", "b"), listOf("a", "b"), "b", true))
        assertFalse(isCurrentPlaylist(listOf("a", "b"), listOf("a", "b"), "b", false))
        assertFalse(isCurrentPlaylist(listOf("a", "b"), listOf("b", "a"), "b", true))
        assertFalse(isCurrentPlaylist(listOf("a", "b"), listOf("a", "b"), "other", true))
        assertFalse(isCurrentPlaylist(emptyList(), emptyList(), null, true))
    }
    @Test fun comparisonMatchesTheQueueDuplicateAndSizeRules() {
        assertTrue(isCurrentPlaylist(listOf("a", "a", "b"), listOf("a", "b"), "a", true))
        val ids = (0..250).map(Int::toString)
        assertTrue(isCurrentPlaylist(ids, ids.take(200), "199", true))
        assertFalse(isCurrentPlaylist(ids, ids.take(200), "250", true))
    }
}
