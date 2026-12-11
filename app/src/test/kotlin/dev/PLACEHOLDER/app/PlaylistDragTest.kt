package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.navigation.*
import org.junit.Assert.*
import org.junit.Test

class PlaylistDragTest {
    private val slots = listOf(PlaylistDragSlot("a", 100, 80), PlaylistDragSlot("b", 180, 80), PlaylistDragSlot("c", 260, 80))
    @Test fun targetsFollowFingerInBothDirectionsAndClampToVisibleEdges() {
        assertEquals("a", playlistDragTarget(slots, 140f))
        assertEquals("b", playlistDragTarget(slots, 225f))
        assertEquals("c", playlistDragTarget(slots, 300f))
        assertEquals("a", playlistDragTarget(slots, -20f))
        assertEquals("c", playlistDragTarget(slots, 500f))
        assertEquals("b", playlistDragTarget(slots.reversed(), 220f))
        assertNull(playlistDragTarget(emptyList(), 200f))
    }
    @Test fun edgeScrollingOnlyRunsNearEdgesAndIsBounded() {
        assertEquals(0f, playlistEdgeSpeed(200f, 0, 400, 64f, 600f), 0.01f)
        assertEquals(-600f, playlistEdgeSpeed(-100f, 0, 400, 64f, 600f), 0.01f)
        assertEquals(600f, playlistEdgeSpeed(500f, 0, 400, 64f, 600f), 0.01f)
        assertEquals(-300f, playlistEdgeSpeed(32f, 0, 400, 64f, 600f), 0.01f)
        assertEquals(300f, playlistEdgeSpeed(368f, 0, 400, 64f, 600f), 0.01f)
        assertEquals(0f, playlistEdgeSpeed(10f, 0, 0, 64f, 600f), 0.01f)
    }
}
