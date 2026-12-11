package dev.PLACEHOLDER.app.data.library

import dev.PLACEHOLDER.app.database.LibrarySetting

import androidx.room.withTransaction
import dev.PLACEHOLDER.app.database.FollowRecord
import dev.PLACEHOLDER.app.database.LibraryDatabase
import dev.PLACEHOLDER.app.database.PlaylistEntry
import dev.PLACEHOLDER.app.database.PlaylistRecord
import dev.PLACEHOLDER.app.database.ProgressRecord
import dev.PLACEHOLDER.app.database.QueueEntry
import dev.PLACEHOLDER.app.database.QueueState
import dev.PLACEHOLDER.app.database.VideoRecord
import dev.PLACEHOLDER.app.model.VideoItem
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class PersistedQueue(
    val videos: List<VideoItem> = emptyList(),
    val index: Int = 0,
    val positionMs: Long = 0,
)

@Singleton
class LocalLibrary @Inject constructor(private val database: LibraryDatabase) {
    internal val dao get() = database.library()
    val follows = dao.follows()
    val watchProgress = dao.watchProgress()
    val playlists = dao.playlists()
    val playlistOrders = dao.playlistOrders()
    suspend fun removeCompletedWatchLater(id: String) = database.videos().clearSaved(id)
    suspend fun promotePlaylist(scope: String, id: String, available: List<String>) = database.withTransaction {
        require(scope == "local" || scope.matches(Regex("[a-f0-9]{64}")))
        val key = "playlist_order:$scope"
        val ids = promotedPlaylistIds(available, dao.setting(key)?.lines().orEmpty(), id)
        dao.putSetting(LibrarySetting(key, ids.joinToString("\n")))
    }
    suspend fun savePlaylistOrder(scope: String, ids: List<String>) {
        require(scope == "local" || scope.matches(Regex("[a-f0-9]{64}")))
        require(ids.size <= 10000 && ids.all { it.matches(Regex("[A-Za-z0-9_-]{1,128}")) })
        dao.putSetting(LibrarySetting("playlist_order:$scope", ids.distinct().joinToString("\n")))
    }
    suspend fun movePlaylist(scope: String, available: List<String>, id: String, direction: Int) = database.withTransaction {
        require(scope == "local" || scope.matches(Regex("[a-f0-9]{64}")))
        require(available.size <= 10000 && available.all { it.matches(Regex("[A-Za-z0-9_-]{1,128}")) })
        val key = "playlist_order:$scope"
        val ordered = movePlaylistId(available, dao.setting(key)?.lines().orEmpty(), id, direction)
        dao.putSetting(LibrarySetting(key, ordered.joinToString("\n")))
    }
    val downloads = dao.downloads()
    val notifications = dao.notifications()
    val likedVideoIds = dao.likedVideoIds()
    val likedVideos = dao.likedVideos()

    internal suspend fun finishDownload(id: String, workId: String, moveFile: () -> File): Boolean =
        database.withTransaction {
            val record = dao.download(id)
            if (record?.workId != workId || record.state != "FINALIZING") return@withTransaction false
            val file = moveFile()
            val size = file.length()
            dao.updateDownload(id, workId, "COMPLETE", size, size, file.canonicalPath, null, null) == 1
        }

    suspend fun importHistory(entries: List<Pair<VideoItem, Long>>) = database.videos().importHistory(entries)

    suspend fun follow(channelUrl: String, name: String) {
        requirePublicUrl(channelUrl)
        val old = dao.follow(channelUrl)
        dao.putFollow(
            old?.copy(name = name.trim().take(200))
                ?: FollowRecord(channelUrl, name.trim().take(200)),
        )
    }
    suspend fun unfollow(channelUrl: String) = dao.removeFollow(channelUrl)

    suspend fun importSubscriptions(csv: String): Int =
        importSubscriptions(withContext(Dispatchers.IO) { parseSubscriptionCsv(csv) })

    suspend fun importSubscriptions(channels: Map<String, String>): Int =
        withContext(Dispatchers.IO) {
            require(channels.size <= 5_000 && channels.keys.all(channelIdPattern::matches))
            database.withTransaction {
                val existing = dao.allFollows().mapTo(hashSetOf()) { it.channelUrl.trimEnd('/') }
                var added = 0
                for ((id, name) in channels) {
                    val url = "https://www.youtube.com/channel/$id"
                    if (existing.add(url)) {
                        dao.putFollow(FollowRecord(url, name.trim().take(200).ifBlank { id }))
                        added++
                    }
                }
                added
            }
        }

    suspend fun toggleFavorite(video: VideoItem): Boolean = database.withTransaction {
        val id = "local-favorites"
        if (dao.playlist(id) == null) {
            dao.putPlaylist(PlaylistRecord(id, "Favoriler", System.currentTimeMillis()))
        }
        val entries = dao.entries(id)
        if (entries.any { it.videoId == video.id }) {
            replaceEntries(id, entries.map { it.videoId }.filterNot { it == video.id })
            false
        } else {
            require(entries.size < 5000) { "Favoriler listesi dolu." }
            storeVideo(video)
            dao.putEntries(listOf(PlaylistEntry(id, video.id, entries.size)))
            true
        }
    }
    val followSounds = dao.followSounds()
    suspend fun followSound(url: String): String = normalizedFollowSound(dao.setting(followSoundKey(url)))
    suspend fun setFollowSound(url: String, sound: String) {
        dao.putSetting(LibrarySetting(followSoundKey(url), normalizedFollowSound(sound)))
    }

    suspend fun setFollowNotifications(channelUrl: String, enabled: Boolean) {
        val record = dao.follow(channelUrl) ?: return
        dao.putFollow(record.copy(notificationsEnabled = enabled))
    }
    suspend fun createPlaylist(name: String): String = database.withTransaction {
        val id = UUID.randomUUID().toString()
        dao.putPlaylist(PlaylistRecord(id, playlistName(name), System.currentTimeMillis()))
        promotePlaylist("local", id, dao.allPlaylists().map { it.id })
        id
    }
    suspend fun renamePlaylist(id: String, name: String) {
        val old = dao.playlist(id) ?: return
        dao.putPlaylist(old.copy(name = playlistName(name)))
    }
    suspend fun deletePlaylist(id: String) = database.withTransaction {
        dao.clearEntries(id)
        dao.removePlaylist(id)
    }
    suspend fun addToPlaylist(id: String, video: VideoItem) = database.withTransaction {
        require(dao.playlist(id) != null) { "Liste bulunamadı." }
        storeVideo(video)
        val entries = dao.entries(id)
        if (entries.none { it.videoId == video.id }) {
            require(entries.size < 5000) { "Liste dolu." }
            dao.putEntries(listOf(PlaylistEntry(id, video.id, entries.size)))
        }
    }
    suspend fun removeFromPlaylist(id: String, videoId: String) = database.withTransaction {
        replaceEntries(id, dao.entries(id).map { it.videoId }.filterNot { it == videoId })
    }
    suspend fun reorderPlaylist(id: String, videoIds: List<String>) = database.withTransaction {
        replaceEntries(id, validateOrder(dao.entries(id).map { it.videoId }, videoIds))
    }
    suspend fun playlistVideos(id: String): List<VideoItem> =
        dao.playlistVideos(id).map { it.video() }
    suspend fun saveProgress(videoId: String, positionMs: Long) {
        dao.putProgress(ProgressRecord(videoId, positionMs.coerceAtLeast(0)))
    }
    suspend fun progress(videoId: String): Long = dao.progress(videoId)?.positionMs ?: 0
    suspend fun updateQueuePosition(index: Int, positionMs: Long) {
        dao.putQueueState(
            QueueState(
                currentIndex = index.coerceAtLeast(0),
                positionMs = positionMs.coerceAtLeast(0),
            ),
        )
    }
    suspend fun saveQueue(videos: List<VideoItem>, index: Int, positionMs: Long) =
        database.withTransaction {
            require(videos.size <= 200)
            videos.forEach { storeVideo(it) }
            dao.clearQueue()
            dao.putQueue(videos.mapIndexed { i, video -> QueueEntry(i, video.id) })
            dao.putQueueState(
                QueueState(
                    currentIndex = index.coerceIn(0, (videos.size - 1).coerceAtLeast(0)),
                    positionMs = positionMs.coerceAtLeast(0),
                ),
            )
        }
    suspend fun loadQueue(): PersistedQueue = database.withTransaction {
        val videos = dao.queueVideos().map { it.video() }
        val state = dao.queueState()
        PersistedQueue(
            videos,
            (state?.currentIndex ?: 0).coerceIn(0, (videos.size - 1).coerceAtLeast(0)),
            state?.positionMs ?: 0,
        )
    }
    suspend fun rememberDownloadMetadata(video: VideoItem) = database.withTransaction {
        val key = "download_metadata:${video.id}"
        val previous = dao.setting(key)?.let { text -> runCatching {
            kotlinx.serialization.json.Json.decodeFromString(VideoItem.serializer(), text)
        }.getOrNull() }
        dao.putSetting(LibrarySetting(key, kotlinx.serialization.json.Json.encodeToString(VideoItem.serializer(), mergeDownloadMetadata(previous, video))))
    }
    suspend fun downloadVideo(id: String): VideoItem? {
        val source = dev.PLACEHOLDER.app.model.downloadSourceId(id)
        val base = database.videos().find(source)?.video() ?: return null
        val metadata = dao.setting("download_metadata:$source")?.let { text ->
            runCatching { kotlinx.serialization.json.Json.decodeFromString(VideoItem.serializer(), text) }.getOrNull()
        }
        return base.copy(channelUrl = metadata?.channelUrl, channelAvatarUrl = metadata?.channelAvatarUrl,
            thumbnailUrl = metadata?.thumbnailUrl ?: base.thumbnailUrl)
    }
    suspend fun markNotificationRead(id: String) = dao.readNotification(id)
    suspend fun exportBackup(): String = withContext(Dispatchers.IO) {
        database.withTransaction {
            BackupCodec.encode(
                LibraryBackup(
                    dao.allVideos().map { BackupVideo(it.video(), it.saved, it.watchedAt) },
                    dao.allFollows().map { BackupFollow(it.channelUrl, it.name) },
                    dao.allPlaylists().map {
                        BackupPlaylist(
                            it.id,
                            it.name,
                            dao.entries(it.id).map { entry ->
                                entry.videoId
                            },
                        )
                    },
                    dao.allProgress().filter { p ->
                        database.videos().find(p.videoId) != null
                    }.associate {
                        it.videoId to
                            it.positionMs
                    },
                ),
            )
        }
    }
    suspend fun importBackup(json: String) = withContext(Dispatchers.IO) {
        val backup = BackupCodec.decode(json)
        database.withTransaction {
            backup.videos.forEach { item ->
                val old = database.videos().find(item.video.id)
                database.videos().put(
                    VideoRecord.from(item.video).copy(
                        saved =
                            item.saved || old?.saved == true,
                        isMusic = item.video.isMusic || old?.isMusic == true,
                        watchedAt = maxOf(
                            item.watchedAt,
                            old?.watchedAt ?: 0,
                        ),
                    ),
                )
            }
            backup.follows.forEach { follow(it.url, it.name) }
            backup.playlists.forEach {
                if (it.id == "local-favorites") {
                    val existing = dao.entries(it.id).map { entry -> entry.videoId }
                    if (dao.playlist(it.id) == null) {
                        dao.putPlaylist(PlaylistRecord(it.id, "Favoriler", System.currentTimeMillis()))
                    }
                    replaceEntries(it.id, (existing + it.videoIds).distinct().take(5000))
                    return@forEach
                }
                // Imported lists get fresh IDs so merging a backup cannot replace an existing list.
                val id = createPlaylist(it.name)
                replaceEntries(id, it.videoIds)
            }
            backup.progress.forEach { (id, ms) -> saveProgress(id, ms) }
        }
    }
    internal suspend fun storeVideo(video: VideoItem) {
        val old = database.videos().find(video.id)
        database.videos().put(
            VideoRecord.from(video).copy(
                saved = old?.saved ?: false,
                isMusic = video.isMusic || old?.isMusic == true,
                watchedAt =
                    old?.watchedAt ?: 0,
            ),
        )
    }
    private suspend fun replaceEntries(id: String, videos: List<String>) {
        dao.clearEntries(id)
        dao.putEntries(videos.mapIndexed { index, video -> PlaylistEntry(id, video, index) })
    }
    private fun playlistName(value: String) =
        value.trim().take(100).also { require(it.isNotEmpty()) { "Liste adı gerekli." } }
}
