package dev.PLACEHOLDER.app

import androidx.compose.ui.unit.dp
import dev.PLACEHOLDER.app.navigation.inlinePlayerHeight
import org.junit.Assert.assertEquals
import org.junit.Test

class WatchLayoutTest {
    @Test fun keepsSixteenByNineOnAPortraitPhone() {
        assertEquals(202.5f, inlinePlayerHeight(360.dp, 760.dp).value, 0.1f)
    }

    @Test fun leavesRoomForDetailsInAShortLandscapeWindow() {
        assertEquals(192f, inlinePlayerHeight(720.dp, 320.dp).value, 0.1f)
    }
}
