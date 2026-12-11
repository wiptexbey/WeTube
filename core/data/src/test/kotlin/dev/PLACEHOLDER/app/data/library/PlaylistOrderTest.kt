package dev.PLACEHOLDER.app.data.library

import org.junit.Assert.assertEquals
import org.junit.Test

class PlaylistOrderTest {
    @Test fun newPlaylistGoesAboveTheCustomizedOrderAndMovesCanSpanTheWholeList() {
        assertEquals(listOf("new", "b", "a"), promotedPlaylistIds(listOf("a", "b", "new"), listOf("b", "a"), "new"))
        assertEquals(listOf("d", "a", "b", "c"), movePlaylistId(listOf("a", "b", "c", "d"), emptyList(), "d", -3))
        assertEquals(listOf("b", "c", "d", "a"), movePlaylistId(listOf("a", "b", "c", "d"), emptyList(), "a", 3))
    }

    @Test fun savedOrderSurvivesRefreshAndNewListsArePreserved() {
        assertEquals(listOf("b", "a", "c"), orderedPlaylistIds(listOf("a", "b", "c"), listOf("b", "deleted", "a", "b")))
    }
    @Test fun movingUsesLatestSavedOrderInsteadOfStaleScreenOrder() {
        val ids = listOf("a", "b", "c")
        val once = movePlaylistId(ids, emptyList(), "c", -1)
        assertEquals(listOf("a", "c", "b"), once)
        assertEquals(listOf("c", "a", "b"), movePlaylistId(ids, once, "c", -1))
        assertEquals(listOf("c", "b", "a"), movePlaylistId(ids, listOf("c", "a", "b"), "a", 1))
    }
    @Test fun edgesMissingIdsAndInvalidMovesNeverRemoveLists() {
        val ids = listOf("a", "b")
        assertEquals(ids, movePlaylistId(ids, emptyList(), "a", -1))
        assertEquals(ids, movePlaylistId(ids, emptyList(), "b", 1))
        assertEquals(ids, movePlaylistId(ids, emptyList(), "missing", 1))
        assertEquals(ids, movePlaylistId(ids, emptyList(), "a", 2))
        assertEquals(emptyList<String>(), movePlaylistId(emptyList(), emptyList(), "a", 1))
    }
}
