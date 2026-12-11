package dev.PLACEHOLDER.app

import org.junit.Assert.assertEquals
import org.junit.Test

class LaunchRevealTest {
    @Test fun phasesStayWithinTheirTimeline() {
        assertEquals(0f, launchPhase(0f, 100f, 500f))
        assertEquals(0.5f, launchPhase(300f, 100f, 500f))
        assertEquals(1f, launchPhase(500f, 100f, 500f))
        assertEquals(0f, launchPhase(500f, 500f, 1400f))
        assertEquals(1f, launchPhase(1400f, 500f, 1400f))
        assertEquals(0f, launchPhase(1450f, 1450f, 1850f))
        assertEquals(1f, launchPhase(1850f, 1450f, 1850f))
    }
}
