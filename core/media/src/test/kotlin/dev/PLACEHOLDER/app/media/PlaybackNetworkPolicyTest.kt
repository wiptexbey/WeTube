package dev.PLACEHOLDER.app.media

import dev.PLACEHOLDER.app.model.VideoQuality
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class PlaybackNetworkPolicyTest {
    private val wifi = PlaybackNetwork(true, PlaybackTransport.WIFI, false)
    private val mobile = PlaybackNetwork(true, PlaybackTransport.MOBILE, true)
    @Test fun wifiToMobileHandoverNeverBrieflyShowsOffline() = runTest {
        val events = mutableListOf<PlaybackNetwork>()
        val updates = MutableStateFlow(wifi)
        var actual = wifi
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { updates.settledNetwork { actual }.toList(events) }
        runCurrent()
        updates.value = PlaybackNetwork(); runCurrent(); advanceTimeBy(2000)
        actual = mobile; updates.value = mobile; runCurrent(); advanceTimeBy(4000)
        assertEquals(listOf(wifi, mobile), events)
    }
    @Test fun realLossIsReportedAfterThreeSecondsAndChecksLatestNetwork() = runTest {
        val events = mutableListOf<PlaybackNetwork>()
        val updates = MutableStateFlow(wifi)
        var actual = PlaybackNetwork()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { updates.settledNetwork { actual }.toList(events) }
        runCurrent(); updates.value = PlaybackNetwork(); runCurrent()
        advanceTimeBy(2999); runCurrent(); assertEquals(listOf(wifi), events)
        advanceTimeBy(1); runCurrent(); assertFalse(events.last().online)
        updates.value = wifi; runCurrent(); updates.value = PlaybackNetwork(); runCurrent()
        actual = mobile; advanceTimeBy(3000); runCurrent(); assertEquals(mobile, events.last())
    }
    @Test fun saverLimitsOnlyMeteredAutomaticPolicyWithoutRaisingDeviceCeiling() {
        assertTrue(mobile.copy(metered = false).limitedData)
        assertFalse(wifi.limitedData)
        assertEquals(VideoQuality.P1080, dataSaverQuality(VideoQuality.P1080, true, false, 360))
        assertEquals(VideoQuality.P1080, dataSaverQuality(VideoQuality.P1080, false, true, 360))
        assertEquals(VideoQuality.P480, dataSaverQuality(VideoQuality.P1080, true, true, 480))
        assertEquals(VideoQuality.P360, dataSaverQuality(VideoQuality.P480, true, true, 360))
    }
}
