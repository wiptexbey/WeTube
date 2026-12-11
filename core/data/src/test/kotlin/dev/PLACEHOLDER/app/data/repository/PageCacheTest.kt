package dev.PLACEHOLDER.app.data.repository

import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.async
import org.junit.Assert.assertEquals
import org.junit.Test

class PageCacheTest {
    @Test fun loaderNeverRunsBlockingWorkOnTheCallingThread() = kotlinx.coroutines.runBlocking {
        val caller = Thread.currentThread()
        val cache = PageCache<String, Thread>()
        org.junit.Assert.assertNotSame(caller, cache.get("thread") { Thread.currentThread() })
    }

    @Test fun cancellingOneWaiterDoesNotCancelTheSharedProducer() = kotlinx.coroutines.runBlocking {
        val started = kotlinx.coroutines.CompletableDeferred<Unit>()
        val release = kotlinx.coroutines.CompletableDeferred<Unit>()
        val calls = java.util.concurrent.atomic.AtomicInteger()
        val cache = PageCache<String, String>()
        val first = async(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) {
            cache.get("page") { calls.incrementAndGet(); started.complete(Unit); release.await(); "page" }
        }
        started.await()
        val second = async(start = kotlinx.coroutines.CoroutineStart.UNDISPATCHED) { cache.get("page") { error("Duplicate load") } }
        first.cancel()
        release.complete(Unit)
        assertEquals("page", second.await())
        assertEquals(1, calls.get())
    }

    @Test fun expiredPagesReloadAndAccessKeepsMostRecentPage() = runTest {
        var now = 0L
        var calls = 0
        val cache = PageCache<String, Int>(now = { now }, capacity = 2, ttlMillis = 100)
        suspend fun get(key: String) = cache.get(key) { ++calls }
        assertEquals(1, get("a"))
        assertEquals(2, get("b"))
        assertEquals(1, get("a"))
        assertEquals(3, get("c"))
        assertEquals(1, get("a"))
        assertEquals(4, get("b"))
        now = 100
        assertEquals(5, get("a"))
    }

    @Test fun coldAndCacheHitMeasurementsAreSeparate() = runTest {
        val cache = PageCache<String, String>()
        cache.get("query") { "page" }
        cache.get("query") { error("must reuse cache") }
        val measurements = cache.measurements()
        assertEquals(1L, measurements.coldLoads)
        assertEquals(1L, measurements.hits)
        println(
            "search cache coldNanos=${measurements.coldNanos} hitNanos=${measurements.hitNanos}",
        )
    }

    @Test fun failedLoadIsNotCached() = runTest {
        val cache = PageCache<String, String>()
        try {
            cache.get("x") { error("source failure") }
        } catch (_: IllegalStateException) { }
        assertEquals("ok", cache.get("x") { "ok" })
    }
    @org.junit.Test fun explicitRefreshReplacesCachedValue() = kotlinx.coroutines.runBlocking {
        val cache = PageCache<String, Int>()
        org.junit.Assert.assertEquals(1, cache.get("channel") { 1 })
        org.junit.Assert.assertEquals(2, cache.get("channel", refresh = true) { 2 })
        org.junit.Assert.assertEquals(2, cache.get("channel") { 3 })
    }
    @Test fun producerTimeoutIsReportedAsFailureAndCanBeRetried() = kotlinx.coroutines.runBlocking {
        val cache = PageCache<String, String>()
        val failure = try {
            cache.get("channel") { kotlinx.coroutines.withTimeout(10) { kotlinx.coroutines.awaitCancellation() } }
            null
        } catch (error: java.io.IOException) { error }
        org.junit.Assert.assertTrue(generateSequence<Throwable>(failure) { it.cause }.any { it is kotlinx.coroutines.TimeoutCancellationException })
        assertEquals("profile", cache.get("channel") { "profile" })
    }
}
