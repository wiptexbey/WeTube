package dev.PLACEHOLDER.app.ui.component

import dev.PLACEHOLDER.app.model.VideoItem
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class CoverPrefetchQueueTest {
    @Test fun visibleCoversAreNotDownloadedAgainByPrefetch() = runTest {
        val videos = (0..5).map { VideoItem("id$it", "Video", "Channel", "https://test/$it") }
        val windows = MutableStateFlow(videos to listOf("id0", "id1"))
        val started = mutableSetOf<String>()
        val job = backgroundScope.launch {
            prefetchCoverWindows(windows) { started.add(it.id); awaitCancellation() }
        }
        runCurrent()
        assertEquals(setOf("id2", "id3", "id4"), started)
        job.cancel()
    }
    @Test fun scrollingRetainsOverlappingLoadsAndCancelsOnlyObsoleteWork() = runTest {
        val videos = (0..9).map { VideoItem("id$it", "Video", "Channel", "https://test/$it") }
        val windows = MutableStateFlow(videos to listOf("heading"))
        val started = mutableListOf<String>()
        val cancelled = mutableSetOf<String>()
        val job = backgroundScope.launch {
            prefetchCoverWindows(windows) { video ->
                started.add(video.id)
                try { awaitCancellation() } finally { cancelled.add(video.id) }
            }
        }
        runCurrent()
        assertEquals(listOf("id0", "id1", "id2"), started)
        windows.value = videos to listOf("youtube:id0")
        runCurrent()
        assertEquals(listOf("id0", "id1", "id2", "id3"), started)
        assertTrue(cancelled.isEmpty())
        windows.value = videos to listOf("youtube:id3")
        runCurrent()
        assertEquals(setOf("id0", "id1", "id2"), cancelled)
        assertEquals(started.size, started.distinct().size)
        job.cancel()
        runCurrent()
        assertEquals(started.toSet(), cancelled)
    }
}
