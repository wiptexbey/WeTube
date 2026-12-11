package dev.PLACEHOLDER.app

import androidx.compose.ui.geometry.Offset
import dev.PLACEHOLDER.app.navigation.miniDock
import dev.PLACEHOLDER.app.navigation.miniFrame
import dev.PLACEHOLDER.app.navigation.miniWindowWidth
import dev.PLACEHOLDER.app.navigation.miniSideSwipe
import androidx.compose.ui.unit.dp
import org.junit.Assert.assertEquals
import org.junit.Test

class MiniDockTest {
    @Test fun expansionStartsAtTheActualMiniWindowPosition() {
        val frame = miniFrame(1f, 1f, 380.dp, 700.dp, 200.dp, 100.dp)
        assertEquals(190.dp, frame.left)
        assertEquals(610.dp, frame.top)
        val top = miniFrame(0f, 0f, 380.dp, 700.dp, 200.dp, 100.dp)
        assertEquals(10.dp, top.left)
        assertEquals(10.dp, top.top)
    }
    @Test fun sidewaysSwipeHidesWithoutBeingMistakenForAnUpwardMove() {
        assertEquals(-1, miniSideSwipe(-40f, -15f, 0f))
        assertEquals(1, miniSideSwipe(40f, 8f, 1f))
        assertEquals(0, miniSideSwipe(5f, -30f, 1f))
        assertEquals(0, miniSideSwipe(10f, 0f, 1f))
        assertEquals(0, miniSideSwipe(-40f, 0f, 1f))
        assertEquals(0, miniSideSwipe(40f, 0f, 0f))
    }
    @Test fun releasedWindowDocksToNearestSideAndStaysOnScreen() {
        assertEquals(Offset(0f, 1f), miniDock(0.2f, 0.6f))
        assertEquals(Offset(1f, 1f), miniDock(0.8f, 0.6f))
        assertEquals(Offset(0f, 0f), miniDock(0.2f, 0.2f))
        assertEquals(Offset(1f, 0f), miniDock(0.8f, 0.2f))
        assertEquals(Offset(0.4f, 0.6f), miniDock(0.4f, 0.6f, free = true))
        assertEquals(Offset(1f, 0f), miniDock(1f, 0.95f, verticalMotionDp = -15f))
        assertEquals(Offset(0f, 1f), miniDock(0f, 0.1f, verticalMotionDp = 15f))
        assertEquals(Offset(0f, 0f), miniDock(-0.3f, -1f))
        assertEquals(Offset(1f, 1f), miniDock(1.3f, 2f))
    }
    @Test fun expandedWindowUsesAvailableScreenInsteadOfFixedWidth() {
        assertEquals(204.dp, miniWindowWidth(400.dp, 800.dp, 16f / 9f, false))
        assertEquals(384.dp, miniWindowWidth(400.dp, 800.dp, 16f / 9f, true))
    }
}
