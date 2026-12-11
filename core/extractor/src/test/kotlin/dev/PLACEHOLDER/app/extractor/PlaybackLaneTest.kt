package dev.PLACEHOLDER.app.extractor

import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.*
import okhttp3.OkHttpClient
import org.junit.Assert.*
import org.junit.Test

class PlaybackLaneTest {
    @Test fun busyPrefetchWorkersCannotQueueForegroundPlayback() = runBlocking {
        val extractor = LocalContentExtractor(ExtractorDownloader(OkHttpClient()))
        extractor.extract { true }
        val started = CountDownLatch(2)
        val release = CountDownLatch(1)
        val workers = List(2) { async(Dispatchers.Default) {
            extractor.extract(prefetch = true) {
                started.countDown()
                check(release.await(10, TimeUnit.SECONDS))
            }
        } }
        try {
            assertTrue(withContext(Dispatchers.IO) { started.await(3, TimeUnit.SECONDS) })
            assertTrue(withTimeout(2_000) { extractor.extract(playback = true) { true } })
        } finally { release.countDown(); workers.awaitAll() }
    }
}
