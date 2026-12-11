package dev.PLACEHOLDER.app.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LocalLibraryDao {
    @Query("SELECT * FROM follows ORDER BY name COLLATE NOCASE")
    fun follows(): Flow<List<FollowRecord>>

    @Query("SELECT * FROM follows")
    suspend fun allFollows(): List<FollowRecord>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putFollow(record: FollowRecord)

    @Query("DELETE FROM follows WHERE channelUrl = :url")
    suspend fun removeFollow(url: String)

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    fun playlists(): Flow<List<PlaylistRecord>>

    @Query("SELECT * FROM playlists ORDER BY createdAt DESC")
    suspend fun allPlaylists(): List<PlaylistRecord>

    @Query("SELECT * FROM playlists WHERE id = :id")
    suspend fun playlist(id: String): PlaylistRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putPlaylist(record: PlaylistRecord)

    @Query("DELETE FROM playlists WHERE id = :id")
    suspend fun removePlaylist(id: String)

    @Query("SELECT * FROM playlist_entries WHERE playlistId = :id ORDER BY position")
    suspend fun entries(id: String): List<PlaylistEntry>

    @Query("SELECT videoId FROM playlist_entries WHERE playlistId = 'local-favorites'")
    fun likedVideoIds(): Flow<List<String>>

    @Query("SELECT videos.* FROM videos INNER JOIN playlist_entries ON videos.id = playlist_entries.videoId WHERE playlist_entries.playlistId = 'local-favorites' ORDER BY playlist_entries.position DESC")
    fun likedVideos(): Flow<List<VideoRecord>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putEntries(records: List<PlaylistEntry>)

    @Query("DELETE FROM playlist_entries WHERE playlistId = :id")
    suspend fun clearEntries(id: String)

    @Query(
        "SELECT videos.* FROM videos INNER JOIN playlist_entries ON videos.id = playlist_entries.videoId WHERE playlist_entries.playlistId = :id ORDER BY playlist_entries.position",
    )
    suspend fun playlistVideos(id: String): List<VideoRecord>

    @Query("SELECT * FROM downloads ORDER BY videoId")
    fun downloads(): Flow<List<DownloadRecord>>

    @Query("SELECT * FROM downloads WHERE state IN ('QUEUED','RUNNING','FINALIZING')")
    suspend fun pendingDownloads(): List<DownloadRecord>

    @Query("SELECT * FROM downloads WHERE videoId = :id")
    suspend fun download(id: String): DownloadRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putDownload(record: DownloadRecord)

    @Query("DELETE FROM downloads WHERE videoId = :id")
    suspend fun removeDownload(id: String)

    @Query("UPDATE downloads SET state='PAUSED', error=NULL WHERE videoId=:id AND workId=:workId AND state IN ('QUEUED','RUNNING','FINALIZING')")
    suspend fun pauseDownload(id: String, workId: String): Int

    @Query("UPDATE downloads SET state='QUEUED', workId=:replacement, error=NULL WHERE videoId=:id AND workId=:workId AND state IN ('QUEUED','RUNNING','FINALIZING')")
    suspend fun replaceMissingDownloadWork(id: String, workId: String, replacement: String): Int

    @Query("UPDATE downloads SET state='FAILED', error=:message WHERE videoId=:id AND workId=:workId AND state IN ('QUEUED','RUNNING','FINALIZING')")
    suspend fun failDownloadWork(id: String, workId: String, message: String): Int

    @Query(
        "UPDATE downloads SET state=:state, downloadedBytes=:bytes, totalBytes=:total, path=:path, validator=:validator, error=:error WHERE videoId=:id AND workId=:workId AND state IN ('QUEUED','RUNNING','FINALIZING')",
    )
    suspend fun updateDownload(
        id: String,
        workId: String,
        state: String,
        bytes: Long,
        total: Long,
        path: String?,
        validator: String?,
        error: String?,
    ): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putProgress(record: ProgressRecord)

    @Query("SELECT * FROM progress WHERE videoId=:id")
    suspend fun progress(id: String): ProgressRecord?

    @Query("SELECT * FROM progress")
    suspend fun allProgress(): List<ProgressRecord>

    @Query("SELECT * FROM progress")
    fun watchProgress(): Flow<List<ProgressRecord>>

    @Query("SELECT * FROM progress WHERE videoId IN (:ids)")
    suspend fun recommendationProgress(ids: List<String>): List<ProgressRecord>

    @Query("SELECT * FROM videos")
    suspend fun allVideos(): List<VideoRecord>

    @Query(
        "SELECT videos.* FROM videos INNER JOIN queue_entries ON videos.id = queue_entries.videoId ORDER BY queue_entries.position",
    )
    suspend fun queueVideos(): List<VideoRecord>

    @Query("DELETE FROM queue_entries")
    suspend fun clearQueue()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putQueue(entries: List<QueueEntry>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putQueueState(state: QueueState)

    @Query("SELECT * FROM queue_state WHERE id=0")
    suspend fun queueState(): QueueState?

    @Query("SELECT * FROM local_notifications ORDER BY createdAt DESC LIMIT 100")
    fun notifications(): Flow<List<LocalNotificationRecord>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun putNotification(record: LocalNotificationRecord)

    @Query("UPDATE local_notifications SET `read`=1 WHERE id=:id")
    suspend fun readNotification(id: String)

    @Query(
        "DELETE FROM local_notifications WHERE id NOT IN (SELECT id FROM local_notifications ORDER BY createdAt DESC LIMIT 100)",
    )
    suspend fun pruneNotifications()

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun putSetting(setting: LibrarySetting)

    @Query("SELECT value FROM library_settings WHERE `key`=:key")
    suspend fun setting(key: String): String?

    @Query("SELECT value FROM library_settings WHERE `key`=:key")
    fun observeSetting(key: String): Flow<String?>
    @Query("SELECT * FROM follows WHERE channelUrl=:url LIMIT 1")
    suspend fun follow(url: String): FollowRecord?

    @Query("SELECT * FROM library_settings WHERE `key` LIKE 'follow_sound:%'")
    fun followSounds(): Flow<List<LibrarySetting>>

    @Query("SELECT * FROM library_settings WHERE `key` LIKE 'playlist_order:%'")
    fun playlistOrders(): Flow<List<LibrarySetting>>
}
