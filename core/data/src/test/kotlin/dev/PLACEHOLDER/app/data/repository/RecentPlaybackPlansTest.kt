package dev.PLACEHOLDER.app.data.repository

import dev.PLACEHOLDER.app.model.*
import org.junit.Assert.*
import org.junit.Test
import kotlinx.coroutines.*
import kotlinx.coroutines.test.runTest

class RecentPlaybackPlansTest {
    private fun plan(id: String) = PlaybackPlan(VideoItem(id, "Video", "Creator", "https://example.test/$id"), emptyList(), emptyList())
    @Test fun cachedSourcesExpireAndLiveSourcesAreNeverRetained() {
        var time = 0L
        val cache = RecentPlaybackPlans { time }
        val vod = plan("1")
        cache.put("1", vod)
        assertSame(vod, cache.get("1"))
        time = 60_000
        assertNull(cache.get("1"))
        cache.put("live", plan("live").copy(isLive = true))
        assertNull(cache.get("live"))
    }
    @Test fun onlyEightRecentlyUsedPlansRemainInRam() {
        val cache = RecentPlaybackPlans()
        (0..7).forEach { cache.put("$it", plan("$it")) }
        assertNotNull(cache.get("0"))
        cache.put("8", plan("8"))
        assertNull(cache.get("1"))
        assertNotNull(cache.get("0"))
    }
    @Test fun foregroundAndPreparationShareTheSameSourceRequest() = runTest {
        val cache = RecentPlaybackPlans()
        val release = CompletableDeferred<Unit>()
        var calls = 0
        val prepared = async(start = CoroutineStart.UNDISPATCHED) {
            cache.getOrResolve("video") { calls++; release.await(); plan("video") }
        }
        val foreground = async(start = CoroutineStart.UNDISPATCHED) {
            cache.getOrResolve("video") { calls++; plan("duplicate") }
        }
        assertEquals(1, calls)
        release.complete(Unit)
        assertSame(prepared.await(), foreground.await())
        assertSame(prepared.await(), cache.getOrResolve("video") { error("cached source") })
    }
    @Test fun cancellingPreparationStopsItsWorkAndDoesNotPoisonRetry() = runTest {
        val cache = RecentPlaybackPlans()
        var stopped = false
        val prepared = launch(start = CoroutineStart.UNDISPATCHED) {
            cache.getOrResolve("video") { try { awaitCancellation() } finally { stopped = true } }
        }
        prepared.cancelAndJoin()
        assertTrue(stopped)
        assertEquals("retry", cache.getOrResolve("video") { plan("retry") }.video.id)
    }
}
