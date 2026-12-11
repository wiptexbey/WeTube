package dev.PLACEHOLDER.app
import dev.PLACEHOLDER.app.navigation.*
import org.junit.Assert.*
import org.junit.Test
class PlayerExtrasTest {
    @Test fun downloadSpeedAccumulatesFrequentSmallUpdatesAndHandlesResume() {
        val rate = TransferRate()
        assertEquals(0, rate.sample(100, 1000))
        assertEquals(0, rate.sample(200, 1100))
        assertEquals(1000, rate.sample(400, 1300))
        assertEquals(0, rate.sample(0, 1500))
        assertEquals(1000, rate.sample(1000, 2500))
        assertEquals(3L, remainingDownloadSeconds(100, 350, 100))
        assertNull(remainingDownloadSeconds(100, -1, 100))
        assertNull(remainingDownloadSeconds(100, 350, 0))
    }
}
