package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.VideoItem
import java.nio.file.Files
import javax.crypto.spec.SecretKeySpec
import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class AccountLibraryCacheTest {
    @get:Rule val folder = TemporaryFolder()
    private val id = "a".repeat(64)
    private val other = "b".repeat(64)
    private val key = SecretKeySpec(ByteArray(32) { it.toByte() }, "AES")
    private val video = VideoItem("abcdefghijk", "Saved history", "Channel", "https://www.youtube.com/watch?v=abcdefghijk")

    @Test fun survivesANewCacheInstanceWithPagingAndSeparateAccounts() {
        val dir = folder.newFolder()
        val snapshot = CachedAccountLibrary(id, 1234, listOf(video), playlists = mapOf("PLone" to "Mine"),
            playlistsReady = true, collections = mapOf("LL" to AccountCollection(videos = listOf(video), loaded = true,
                token = "older", client = "TVHTML5", endpoint = "next")),
            recentHomeIds = listOf(video.id), homeCursor = HomeCursor("page", "WEB", "visitor", 1000), musicPlaylistCovers = mapOf("PLone" to listOf(video)), subscriptionAvatars = mapOf("UCtest" to "https://example.test/avatar"))
        AccountLibraryCache(dir) { key }.write(snapshot)
        val reopened = AccountLibraryCache(dir) { key }
        assertEquals(snapshot, reopened.read(id))
        assertEquals(snapshot.subscriptionAvatars, LinkedAccountState(title = "Mine", libraryAccountId = id).restoreLibrary(reopened.read(id)).subscriptionAvatars)
        assertNull(reopened.read(other))
        assertEquals(snapshot.collections["LL"], LinkedAccountState(title = "Mine", libraryAccountId = id).restoreLibrary(reopened.read(id)).collections["LL"])
        assertNull(LinkedAccountState(title = "Other", libraryAccountId = other).restoreLibrary(snapshot).history)
        reopened.write(snapshot.copy(history = emptyList()))
        assertEquals(emptyList<VideoItem>(), AccountLibraryCache(dir) { key }.read(id)?.history)
    }

    @Test fun corruptionWrongKeysAndSwappedAccountsCannotRestoreData() {
        val dir = folder.newFolder()
        val cache = AccountLibraryCache(dir) { key }
        cache.write(CachedAccountLibrary(id, history = listOf(video)))
        assertNull(AccountLibraryCache(dir) { SecretKeySpec(ByteArray(32) { 7 }, "AES") }.read(id))
        Files.copy(java.io.File(dir, "$id.bin").toPath(), java.io.File(dir, "$other.bin").toPath())
        assertNull(cache.read(other))
        java.io.File(dir, "$id.bin").writeBytes(byteArrayOf(1, 2, 3))
        assertNull(cache.read(id))
    }

    @Test fun snapshotKeepsVideosWithoutPersistingLoadingErrorsOrCredentials() {
        val state = LinkedAccountState(title = "Mine", libraryAccountId = id, history = listOf(video),
            collections = mapOf("LL" to AccountCollection(listOf(video), loaded = true, loading = true, error = "offline")))
        val snapshot = requireNotNull(state.cachedLibrary())
        assertFalse(requireNotNull(snapshot.collections["LL"]).loading)
        assertNull(requireNotNull(snapshot.collections["LL"]).error)
        assertEquals(listOf(video), state.restoreLibrary(snapshot).history)
        assertNull(state.copy(restoring = true).cachedLibrary())
        assertNull(state.copy(title = null).cachedLibrary())
    }

    @Test fun refreshWaitsFiveMinutesAndHandlesClockChanges() {
        assertFalse(libraryNeedsRefresh(1_000_000, 1_000_001))
        assertTrue(libraryNeedsRefresh(1_000_000, 1_000_000 + ACCOUNT_LIBRARY_FRESH_MS))
        assertTrue(libraryNeedsRefresh(1_000_000, 1))
        assertTrue(libraryNeedsRefresh(0, 1))
    }

    @Test fun diskRetentionIsBoundedToThreeAccounts() {
        val dir = folder.newFolder()
        val cache = AccountLibraryCache(dir) { key }
        listOf('a', 'b', 'c', 'd').forEach { cache.write(CachedAccountLibrary(it.toString().repeat(64), history = listOf(video))) }
        assertEquals(3, dir.listFiles { file -> file.extension == "bin" }?.size)
        assertNotNull(cache.read("d".repeat(64)))
    }
}
