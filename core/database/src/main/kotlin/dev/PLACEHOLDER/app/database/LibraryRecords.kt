package dev.PLACEHOLDER.app.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "follows")
data class FollowRecord(
    @PrimaryKey val channelUrl: String,
    val name: String,
    val notificationsEnabled: Boolean = false,
    val checkedAt: Long = 0,
    val knownVideoIds: String = "",
)

@Entity(tableName = "playlists")
data class PlaylistRecord(@PrimaryKey val id: String, val name: String, val createdAt: Long)

@Entity(tableName = "playlist_entries", primaryKeys = ["playlistId", "videoId"])
data class PlaylistEntry(val playlistId: String, val videoId: String, val position: Int)

@Entity(tableName = "downloads")
data class DownloadRecord(
    @PrimaryKey val videoId: String,
    val state: String = "QUEUED",
    val downloadedBytes: Long = 0,
    val totalBytes: Long = -1,
    val path: String? = null,
    val error: String? = null,
    val workId: String = "",
    val validator: String? = null,
    @ColumnInfo(defaultValue = "0") val qualityHeight: Int = 0,
)

@Entity(tableName = "progress")
data class ProgressRecord(@PrimaryKey val videoId: String, val positionMs: Long)

@Entity(tableName = "queue_entries")
data class QueueEntry(@PrimaryKey val position: Int, val videoId: String)

@Entity(tableName = "queue_state")
data class QueueState(@PrimaryKey val id: Int = 0, val currentIndex: Int, val positionMs: Long)

@Entity(tableName = "local_notifications")
data class LocalNotificationRecord(
    @PrimaryKey val id: String,
    val channelUrl: String,
    val videoId: String,
    val title: String,
    val createdAt: Long,
    val read: Boolean = false,
)

@Entity(tableName = "library_settings")
data class LibrarySetting(@PrimaryKey val key: String, val value: String)
