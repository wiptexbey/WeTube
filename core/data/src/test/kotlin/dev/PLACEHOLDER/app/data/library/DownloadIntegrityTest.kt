package dev.PLACEHOLDER.app.data.library

import androidx.work.WorkInfo
import dev.PLACEHOLDER.app.data.download.DownloadRecovery
import dev.PLACEHOLDER.app.data.download.downloadRecovery
import dev.PLACEHOLDER.app.data.download.isTransientDownloadError
import dev.PLACEHOLDER.app.data.download.DownloadHttpFailure
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException
import dev.PLACEHOLDER.app.data.download.resumeResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class DownloadIntegrityTest {
    @Test fun temporaryDnsFailuresRetryButCertificateRejectionsDoNot() {
        assertTrue(isTransientDownloadError(UnknownHostException()))
        assertTrue(isTransientDownloadError(DownloadHttpFailure(503)))
        assertFalse(isTransientDownloadError(SSLHandshakeException("certificate rejected")))
        assertFalse(isTransientDownloadError(DownloadHttpFailure(404)))
    }
    @Test fun recoveryDistinguishesMissingWorkFromWaitingAndTerminalJobs() {
        assertEquals(DownloadRecovery.RESCHEDULE, downloadRecovery(null))
        assertEquals(DownloadRecovery.NONE, downloadRecovery(WorkInfo.State.ENQUEUED))
        assertEquals(DownloadRecovery.NONE, downloadRecovery(WorkInfo.State.BLOCKED))
        assertEquals(DownloadRecovery.NONE, downloadRecovery(WorkInfo.State.RUNNING))
        assertEquals(DownloadRecovery.PAUSE, downloadRecovery(WorkInfo.State.CANCELLED))
        assertEquals(DownloadRecovery.FAIL, downloadRecovery(WorkInfo.State.FAILED))
        assertEquals(DownloadRecovery.FAIL, downloadRecovery(WorkInfo.State.SUCCEEDED))
    }
    @Test fun rangeResumeRequiresMatchingStartAndStableEntity() {
        assertEquals(100L, resumeResponse(100, 206, "bytes 100-199/200", "etag", "etag"))
        assertThrows(IllegalArgumentException::class.java) {
            resumeResponse(100, 206, "bytes 0-199/200", "etag", "etag")
        }
        assertThrows(IllegalArgumentException::class.java) {
            resumeResponse(100, 206, "bytes 100-199/200", "old", "new")
        }
        assertEquals(0L, resumeResponse(100, 200, null, "old", "new"))
    }
}
