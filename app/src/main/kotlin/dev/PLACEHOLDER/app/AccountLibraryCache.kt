package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.VideoItem
import java.io.File
import java.io.FileOutputStream
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

internal const val ACCOUNT_LIBRARY_FRESH_MS = 5 * 60_000L

@Serializable
internal data class CachedAccountLibrary(
    val accountId: String,
    val syncedAt: Long = 0,
    val history: List<VideoItem>? = null,
    val subscriptions: Map<String, String> = emptyMap(),
    val subscriptionsReady: Boolean = false,
    val playlists: Map<String, String> = emptyMap(),
    val playlistsReady: Boolean = false,
    val playlistsToken: String? = null,
    val playlistsClient: String? = null,
    val collections: Map<String, AccountCollection> = emptyMap(),
    val recentHomeIds: List<String> = emptyList(),
    val homeCursor: HomeCursor? = null,
    val musicPlaylistCovers: Map<String, List<VideoItem>> = emptyMap(),
    val subscriptionAvatars: Map<String, String> = emptyMap(),
)

internal fun LinkedAccountState.cachedLibrary(): CachedAccountLibrary? {
    val id = libraryAccountId ?: return null
    if (restoring || title == null) return null
    val saved = collections.filterValues { it.loaded || it.videos.isNotEmpty() }.mapValues { (_, list) ->
        list.copy(loading = false, loadingMore = false, error = null)
    }
    if (history == null && !subscriptionsReady && !playlistsReady && saved.isEmpty() && recentHomeIds.isEmpty() && musicPlaylistCovers.isEmpty() && subscriptions.isEmpty() && subscriptionAvatars.isEmpty()) return null
    return CachedAccountLibrary(id, librarySyncedAt, history, subscriptions, subscriptionsReady,
        playlists, playlistsReady, playlistsToken, playlistsClient, saved, recentHomeIds.take(400), homeCursor, musicPlaylistCovers.entries.toList().takeLast(24).associate { it.key to it.value.take(4) }, subscriptionAvatars = subscriptionAvatars.entries.toList().takeLast(1000).associate { it.toPair() })
}

internal fun LinkedAccountState.restoreLibrary(cached: CachedAccountLibrary?): LinkedAccountState =
    if (cached == null || cached.accountId != libraryAccountId) this else copy(
        librarySyncedAt = cached.syncedAt, history = cached.history, recentHomeIds = cached.recentHomeIds.take(400), homeCursor = cached.homeCursor,
        subscriptions = cached.subscriptions, subscriptionsReady = cached.subscriptionsReady,
        subscriptionAvatars = cached.subscriptionAvatars.entries.toList().takeLast(1000).associate { it.toPair() },
        playlists = cached.playlists, playlistsReady = cached.playlistsReady,
        playlistsToken = cached.playlistsToken, playlistsClient = cached.playlistsClient,
        musicPlaylistCovers = cached.musicPlaylistCovers.entries.toList().takeLast(24).associate { it.key to it.value.take(4) },
        collections = cached.collections.mapValues { (_, list) -> list.copy(loading = false, loadingMore = false, error = null) },
    )

internal fun libraryNeedsRefresh(syncedAt: Long, now: Long): Boolean =
    syncedAt <= 0 || now < syncedAt || now - syncedAt >= ACCOUNT_LIBRARY_FRESH_MS

// Metadata only; no credentials, video files or thumbnails are stored here.
internal class AccountLibraryCache(private val directory: File, private val key: () -> SecretKey) {
    private val json = Json { ignoreUnknownKeys = true }
    private val maxBytes = 16 * 1024 * 1024
    private fun file(id: String): File {
        require(id.matches(Regex("[a-f0-9]{64}")))
        return File(directory, "$id.bin")
    }
    @Synchronized fun read(id: String): CachedAccountLibrary? = runCatching {
        val entry = file(id)
        if (!entry.isFile || entry.length() !in 29L..maxBytes.toLong()) return@runCatching null
        val bytes = entry.readBytes()
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
        cipher.updateAAD("wetube-library-v1:$id".encodeToByteArray())
        json.decodeFromString<CachedAccountLibrary>(cipher.doFinal(bytes, 12, bytes.size - 12).decodeToString())
            .takeIf { it.accountId == id }
    }.getOrNull()

    @Synchronized fun write(snapshot: CachedAccountLibrary) {
        val target = file(snapshot.accountId)
        val plain = json.encodeToString(snapshot).encodeToByteArray()
        require(plain.size <= maxBytes - 28)
        check(directory.isDirectory || directory.mkdirs())
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key())
        cipher.updateAAD("wetube-library-v1:${snapshot.accountId}".encodeToByteArray())
        val bytes = cipher.iv + cipher.doFinal(plain)
        val temporary = File(directory, "${snapshot.accountId}.tmp")
        try {
            FileOutputStream(temporary).use { it.write(bytes); it.fd.sync() }
            Files.move(temporary.toPath(), target.toPath(), StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING)
            directory.listFiles { f -> f.extension == "bin" && f.name != target.name }?.sortedByDescending { it.lastModified() }
                ?.drop(2)?.forEach { it.delete() }
        } finally { temporary.delete() }
    }
}
