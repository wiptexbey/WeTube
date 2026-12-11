package dev.PLACEHOLDER.app.media

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class OfflineFilesTest {
    @Test fun `only completed private MP4 files may enter player`() {
        val root = kotlin.io.path.createTempDirectory("witube-offline").toFile()
        try {
            val downloads = File(root, "downloads").apply { mkdirs() }
            val valid = File(downloads, "video.mp4").apply { writeText("complete") }
            assertEquals(valid.canonicalFile, OfflineFiles.resolve(downloads, valid.path))
            val outside = File(root, "outside.mp4").apply { writeText("outside") }
            assertNull(OfflineFiles.resolve(downloads, outside.path))
            assertNull(OfflineFiles.resolve(downloads, File(downloads, "../outside.mp4").path))
            assertNull(OfflineFiles.resolve(downloads, File(downloads, "missing.mp4").path))
            assertNull(
                OfflineFiles.resolve(
                    downloads,
                    File(downloads, "partial.part").apply {
                        writeText("x")
                    }.path,
                ),
            )
            assertNull(OfflineFiles.resolve(downloads, downloads.path))
        } finally {
            root.deleteRecursively()
        }
    }
}
