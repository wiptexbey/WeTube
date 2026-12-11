package dev.PLACEHOLDER.app

import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LiveChatPollingTest {
    private fun page(number: Int): LiveChatPage {
        val cursor = LiveChatCursor("abcdefghijk", "next$number", "visitor", null, false)
        return LiveChatPage(listOf(LiveChatMessage("m$number", "User", null, "Message $number", "author")),
            cursor.token, 2_000, null, emptySet(), emptySet(), cursor)
    }
    @Test fun successivePollsUseTheNewCursorAndAppendNewMessagesWithoutReloading() = runTest {
        val received = mutableListOf<String?>()
        var messages = emptyList<LiveChatMessage>()
        val job = launch { pollLiveChat(null, { cursor -> received += cursor?.token; page(received.size) },
            { messages = mergeLiveChat(messages, it) }, { throw it }) }
        runCurrent()
        advanceTimeBy(4_000); runCurrent()
        assertEquals(listOf(null, "next1", "next2"), received)
        assertEquals(listOf("m1", "m2", "m3"), messages.map { it.id })
        job.cancelAndJoin()
        advanceTimeBy(30_000)
        assertEquals(3, received.size)
    }
    @Test fun aTemporaryNetworkFailureRecoversWithoutManualRefresh() = runTest {
        var calls = 0
        var updates = 0
        val job = launch { pollLiveChat(null, {
            calls++
            if (calls == 2) throw java.io.IOException("Offline")
            page(calls)
        }, { updates++ }, {}) }
        runCurrent(); advanceTimeBy(2_000); runCurrent()
        assertEquals(1, updates)
        advanceTimeBy(8_000); runCurrent()
        assertEquals(2, updates)
        job.cancelAndJoin()
    }
}
