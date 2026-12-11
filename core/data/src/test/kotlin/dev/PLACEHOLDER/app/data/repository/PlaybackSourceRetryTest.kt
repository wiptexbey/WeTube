package dev.PLACEHOLDER.app.data.repository
import kotlinx.coroutines.test.runTest
import org.junit.Assert.*
import org.junit.Test
class PlaybackSourceRetryTest {
    @Test fun transientFailureRetriesOnce() = runTest {
        var calls = 0
        val value = retryPlaybackSource { if (calls++ == 0) throw java.io.IOException("offline"); "ready" }
        assertEquals("ready", value)
        assertEquals(2, calls)
    }
    @Test fun sourceTimeoutIsAnErrorRatherThanCancellation() = runTest {
        var calls = 0
        try {
            retryPlaybackSource { calls++; kotlinx.coroutines.delay(21_000); "late" }
            fail("Expected timeout")
        } catch (_: java.io.IOException) { }
        assertEquals(2, calls)
    }
    @Test fun restrictedContentIsNotRetried() = runTest {
        var calls = 0
        try {
            retryPlaybackSource<String> { calls++; throw dev.PLACEHOLDER.app.extractor.ExtractionFailure(dev.PLACEHOLDER.app.extractor.ExtractionFailure.Reason.AGE_RESTRICTED) }
            fail("Expected restriction")
        } catch (_: dev.PLACEHOLDER.app.extractor.ExtractionFailure) { }
        assertEquals(1, calls)
    }
}
