package dev.PLACEHOLDER.app.media

import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NextVideoCountdownTest {
    @Test fun showsFiveSecondsThenAdvancesExactlyOnce() = runTest {
        val ticks = mutableListOf<Int?>()
        var plays = 0
        val job = launch { runNextVideoCountdown({ true }, { ticks += it }, { plays++ }) }
        runCurrent()
        assertEquals(listOf(5), ticks)
        advanceTimeBy(4_999); runCurrent()
        assertEquals(listOf(5, 4, 3, 2, 1), ticks)
        assertEquals(0, plays)
        advanceTimeBy(1); runCurrent()
        assertEquals(1, plays)
        assertNull(ticks.last())
        job.join()
    }
    @Test fun cancellationOrChangingVideosPreventsAutomaticPlayback() = runTest {
        var plays = 0
        val job = launch { runNextVideoCountdown({ true }, {}, { plays++ }) }
        runCurrent(); advanceTimeBy(1_000); job.cancelAndJoin()
        advanceUntilIdle()
        assertEquals(0, plays)
        var valid = true
        launch { runNextVideoCountdown({ valid }, {}, { plays++ }) }
        runCurrent(); valid = false; advanceUntilIdle()
        assertEquals(0, plays)
    }
    @Test fun autoplayStartsEnabledButCanStayDisabledAfterUserChangesIt() {
        assertTrue(autoplayAfterUpgrade(false, false))
        assertTrue(autoplayAfterUpgrade(false, null))
        assertFalse(autoplayAfterUpgrade(true, false))
        assertTrue(PlaybackOptions().autoplay)
        assertTrue(PlaybackOptions().nextVideoCountdown)
    }
}
