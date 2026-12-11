package dev.PLACEHOLDER.app

import java.io.IOException
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class AccountReadRetryTest {
    @Test fun retriesTransientReadsOnlyOnce() = runBlocking {
        var calls = 0
        assertEquals("ready", retryAccountRead { if (++calls == 1) throw IOException("network"); "ready" })
        assertEquals(2, calls)
        calls = 0
        try { retryAccountRead<Unit> { calls++; throw AccountFailure("unavailable", httpStatus = 503) }; fail() }
        catch (_: AccountFailure) { assertEquals(2, calls) }
    }
    @Test fun authorizationAndCancellationAreNeverRetried() = runBlocking {
        var calls = 0
        try { retryAccountRead<Unit> { calls++; throw AccountFailure("permission", rejectedGmsToken = true) }; fail() }
        catch (_: AccountFailure) { assertEquals(1, calls) }
        calls = 0
        try { retryAccountRead<Unit> { calls++; throw CancellationException() }; fail() }
        catch (_: CancellationException) { assertEquals(1, calls) }
    }
    @Test fun cachedContentUsesAQuietNoticeAndAccountPermissionStillRequiresAction() {
        assertTrue(feedLoadMessage("network", true).contains("Kayıtlı"))
        assertTrue(feedLoadMessage("Hesap izni geçersiz", true).contains("izni yenile"))
        assertFalse(feedLoadMessage("private server body", false).contains("private"))
    }
}
