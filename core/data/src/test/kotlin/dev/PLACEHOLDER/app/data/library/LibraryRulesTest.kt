package dev.PLACEHOLDER.app.data.library

import dev.PLACEHOLDER.app.model.VideoItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class LibraryRulesTest {
    @Test fun profileMetadataKeepsLibraryAndFavoritesReadable() {
        val backup = BackupCodec.decode(
            """{"version":1,"localProfile":{"name":"Ayberk"},"videos":[{"id":"a","title":"A","channel":"C","url":"https://www.youtube.com/watch?v=a"}],"playlists":[{"id":"local-favorites","name":"Favoriler","videos":["a"]}]}""",
        )
        assertEquals("local-favorites", backup.playlists.single().id)
        assertEquals(listOf("a"), backup.playlists.single().videoIds)
    }
    @Test fun backupPreservesVideosWithUnavailableUploaderName() {
        val source =
            LibraryBackup(
                videos = listOf(
                    BackupVideo(VideoItem("a", "A", "", "https://www.youtube.com/watch?v=a")),
                ),
            )
        assertEquals(source, BackupCodec.decode(BackupCodec.encode(source)))
    }

    @Test fun reorderRejectsMissingAndDuplicateEntries() {
        assertThrows(IllegalArgumentException::class.java) {
            validateOrder(listOf("a", "b"), listOf("a", "a"))
        }
        assertThrows(IllegalArgumentException::class.java) {
            validateOrder(listOf("a", "b"), listOf("b"))
        }
        assertEquals(listOf("b", "a"), validateOrder(listOf("a", "b"), listOf("b", "a")))
    }

    @Test fun backupRejectsUnknownVersionsAndUnsafeDownloads() {
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode("""{"version":999}""")
        }
        assertThrows(IllegalArgumentException::class.java) {
            BackupCodec.decode(
                """{"version":1,"follows":[{"url":"file:///etc/passwd","name":"bad"}]}""",
            )
        }
    }

    @Test fun backupRoundTripPreservesPlaylistOrderAndProgress() {
        val source = LibraryBackup(
            videos = listOf(
                BackupVideo(
                    VideoItem("a", "A", "C", "https://www.youtube.com/watch?v=a"),
                    true,
                    42,
                ),
                BackupVideo(VideoItem("b", "B", "C", "https://www.youtube.com/watch?v=b")),
            ),
            follows = listOf(BackupFollow("https://www.youtube.com/@channel", "Channel")),
            playlists = listOf(BackupPlaylist("p", "Playlist", listOf("b", "a"))),
            progress = mapOf("a" to 12345L),
        )
        assertEquals(source, BackupCodec.decode(BackupCodec.encode(source)))
    }
}
