package dev.PLACEHOLDER.app.data.repository

import dev.PLACEHOLDER.app.model.Page
import dev.PLACEHOLDER.app.model.VideoItem
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class HomeRaceTest {
    private val video = VideoItem("id", "Title", "A", "https://example.test")
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    @Test fun readyCardsDoNotWaitForTheSecondSource() = kotlinx.coroutines.test.runTest {
        val result = firstAvailableHomePage("ready", "later") { query ->
            if (query == "later") delay(150)
            Page(listOf(video))
        }
        assertEquals("ready", result.first)
        assertEquals(0L, testScheduler.currentTime)
    }
    @Test fun aSlowSourceCannotHoldTheFirstUsableHomePage() = runBlocking {
        var cancelled = false
        val result = withTimeout(2_000) { firstAvailableHomePage("slow", "fast") { query ->
            if (query == "slow") try { awaitCancellation() } finally { cancelled = true }
            else Page(listOf(video), "next")
        } }
        assertEquals("fast", result.first)
        assertEquals("next", result.second.nextPageToken)
        assertTrue(cancelled)
    }
    @Test fun anEmptyFirstSourceDoesNotHideTheOtherResult() = runBlocking {
        val result = firstAvailableHomePage("empty", "ready") { query ->
            if (query == "empty") Page(emptyList()) else Page(listOf(video))
        }
        assertEquals("ready", result.first)
        assertEquals(listOf(video), result.second.items)
    }
}
