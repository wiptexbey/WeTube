package dev.PLACEHOLDER.app.data.library

import dev.PLACEHOLDER.app.data.download.DownloadReceipt
import dev.PLACEHOLDER.app.data.download.moveDownloadFile
import dev.PLACEHOLDER.app.model.MP3_DOWNLOAD
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class DownloadReceiptTest {
    @get:Rule val temporary = TemporaryFolder()

    @Test fun preparedMp4CanBeRecoveredBeforeAndAfterTheFinalMove() {
        val directory = temporary.newFolder()
        val prepared = directory.resolve("key.mux.part").apply { writeText("new media") }
        val complete = directory.resolve("key.mp4").apply { writeText("old media") }
        DownloadReceipt(directory, "key", 1080).record(prepared)

        val restarted = DownloadReceipt(directory, "key", 1080)
        assertEquals(prepared, restarted.recover(complete))
        moveDownloadFile(prepared, complete)
        assertEquals(complete, restarted.recover(complete))
        assertEquals("new media", complete.readText())
        restarted.discard()
        assertNull(restarted.recover(complete))
    }

    @Test fun incompatibleQualityAndTruncatedFilesAreIgnored() {
        val directory = temporary.newFolder()
        val prepared = directory.resolve("key.video.part").apply { writeText("new media") }
        val complete = directory.resolve("key.mp4").apply { writeText("old media") }
        val receipt = DownloadReceipt(directory, "key", 1080)
        receipt.record(prepared)
        assertNull(DownloadReceipt(directory, "key", 720).recover(complete))
        prepared.writeText("short")
        assertNull(receipt.recover(complete))
    }

    @Test fun mp3RecoveryRejectsAnUnrelatedPreparedPath() {
        val directory = temporary.newFolder()
        val complete = directory.resolve("key.mp3").apply { writeText("old audio") }
        directory.resolve("key.ready").writeText("$MP3_DOWNLOAD\n../another.mp3\n${complete.length()}")
        assertNull(DownloadReceipt(directory, "key", MP3_DOWNLOAD).recover(complete))
    }
}
