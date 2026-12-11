package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.PlaybackPlan
import dev.PLACEHOLDER.app.model.VideoItem
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class ShortPrefetchQueueTest {
    private val videos = (0..7).map { VideoItem("clip$it", "Clip $it", "Channel", "https://example.test/$it") }
    private fun plan(video: VideoItem) = PlaybackPlan(video, emptyList(), emptyList())

    @Test fun slidingWindowKeepsThreeAheadAndAddsOnlyOneAfterASwipe() = runTest {
        val resolved = mutableListOf<String>()
        val downloaded = mutableListOf<String>()
        var retained = emptySet<String>()
        val queue = ShortPrefetchQueue(this, { testScheduler.currentTime },
            { resolved += it.id; plan(it) }, { p, full -> assertTrue(full); downloaded += p.video.id }, {}, { retained = it })
        queue.remember(plan(videos[0]))
        queue.update(shortPrefetchWindow(videos, 0), videos[0].id)
        runCurrent()
        assertEquals(listOf("clip1", "clip2", "clip3"), downloaded)
        assertEquals(4, retained.size)
        queue.forPlayback("clip1")?.await()
        queue.update(shortPrefetchWindow(videos, 1), videos[1].id)
        runCurrent()
        assertEquals(listOf("clip1", "clip2", "clip3", "clip4"), downloaded)
        assertEquals(downloaded, resolved)
        assertEquals(setOf("clip1", "clip2", "clip3", "clip4"), retained)
        assertNull(queue.cached("clip0"))
        queue.cancel()
    }

    @Test fun openingAQueuedClipDoesNotWaitForThePreviousClipToStartOrLoseItOnBackground() = runTest {
        val ready = MutableStateFlow(false)
        val source = CompletableDeferred<PlaybackPlan>()
        val queue = ShortPrefetchQueue(this, { testScheduler.currentTime }, { source.await() }, { _, _ -> },
            { ready.first { it } }, {})
        queue.update(shortPrefetchWindow(videos, 0), videos[0].id)
        runCurrent()
        val promoted = requireNotNull(queue.forPlayback("clip1"))
        promoted.start()
        runCurrent()
        queue.cancel()
        assertTrue(promoted.isActive)
        source.complete(plan(videos[1]))
        assertEquals("clip1", promoted.await()?.video?.id)
    }

    @Test fun fastJumpCancelsOldRequestsInsteadOfKeepingAnUnboundedQueue() = runTest {
        val cancelled = mutableSetOf<String>()
        val queue = ShortPrefetchQueue(this, { testScheduler.currentTime }, { video ->
            try { delay(3000); plan(video) } catch (e: CancellationException) { cancelled += video.id; throw e }
        }, { _, _ -> }, {}, {})
        queue.update(shortPrefetchWindow(videos, 0), videos[0].id)
        runCurrent()
        queue.update(shortPrefetchWindow(videos, 4), videos[4].id)
        runCurrent()
        assertEquals(setOf("clip1", "clip2", "clip3"), cancelled)
        advanceUntilIdle()
        assertNull(queue.cached("clip1"))
        assertNotNull(queue.cached("clip5"))
        queue.cancel()
    }

    @Test fun bufferingPausesTransfersWithoutDiscardingResolvedSourcesAndCancellationDoesNotRestartThem() = runTest {
        var resolutions = 0
        var started = 0
        val queue = ShortPrefetchQueue(this, { testScheduler.currentTime }, { resolutions++; plan(it) },
            { _, _ -> started++; awaitCancellation() }, {}, {})
        queue.update(shortPrefetchWindow(videos, 0), videos[0].id)
        runCurrent()
        assertEquals(1, started)
        assertEquals(3, resolutions)
        queue.setPlaybackReady(false)
        runCurrent()
        queue.setPlaybackReady(true)
        runCurrent()
        assertEquals(2, started)
        assertEquals(3, resolutions)
        queue.cancel()
        runCurrent()
        queue.setPlaybackReady(false)
        queue.setPlaybackReady(true)
        runCurrent()
        assertEquals(2, started)
    }

    @Test fun windowHandlesEndOfFeedInvalidPositionsAndDuplicates() {
        assertEquals(listOf("clip6", "clip7"), shortPrefetchWindow(videos, 6).map { it.id })
        assertTrue(shortPrefetchWindow(videos, -1).isEmpty())
        assertTrue(shortPrefetchWindow(videos, videos.size).isEmpty())
        assertEquals(4, shortPrefetchWindow(listOf(videos[0]) + videos, 0).size)
    }
}
