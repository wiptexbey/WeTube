package dev.PLACEHOLDER.app.database

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import dev.PLACEHOLDER.app.model.VideoItem
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "videos")
data class VideoRecord(
    @PrimaryKey val id: String,
    val title: String,
    val channel: String,
    val url: String,
    val thumbnailUrl: String?,
    val durationSeconds: Long,
    val viewCount: Long,
    val saved: Boolean = false,
    val watchedAt: Long = 0,
    @androidx.room.ColumnInfo(defaultValue = "0") val isMusic: Boolean = false,
) {
    fun video() = VideoItem(id, title, channel, url, thumbnailUrl, durationSeconds, viewCount, isMusic = isMusic)

    companion object {
        fun from(video: VideoItem) = VideoRecord(
            video.id,
            video.title.take(500),
            video.channel.take(200),
            video.url,
            video.thumbnailUrl,
            video.durationSeconds,
            video.viewCount,
            isMusic = video.isMusic,
        )
    }
}

@Dao
abstract class VideoDao {
    @Query("SELECT * FROM videos WHERE saved = 1 ORDER BY title COLLATE NOCASE")
    abstract fun saved(): Flow<List<VideoRecord>>

    @Query("SELECT * FROM videos WHERE watchedAt > 0 ORDER BY watchedAt DESC LIMIT 100")
    abstract fun history(): Flow<List<VideoRecord>>

    @Query("SELECT * FROM videos WHERE id = :id")
    abstract suspend fun find(id: String): VideoRecord?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    abstract suspend fun put(record: VideoRecord)

    @Transaction
    open suspend fun markWatched(video: VideoItem, time: Long) {
        val previous = find(video.id)
        put(VideoRecord.from(video).copy(saved = previous?.saved ?: false, watchedAt = time, isMusic = video.isMusic || previous?.isMusic == true))
        pruneHistory()
    }

    @Transaction
    open suspend fun importHistory(entries: List<Pair<VideoItem, Long>>) {
        for ((video, time) in entries) {
            val previous = find(video.id)
            if (time > (previous?.watchedAt ?: 0)) {
                put((previous ?: VideoRecord.from(video)).copy(watchedAt = time, isMusic = video.isMusic || previous?.isMusic == true))
            }
        }
        pruneHistory()
    }

    @Query(
        "DELETE FROM videos WHERE saved = 0 AND id NOT IN (SELECT videoId FROM playlist_entries UNION SELECT videoId FROM downloads UNION SELECT videoId FROM queue_entries UNION SELECT videoId FROM local_notifications) AND id NOT IN (SELECT id FROM videos WHERE saved = 0 ORDER BY watchedAt DESC LIMIT 100)",
    )
    protected abstract suspend fun pruneHistory()

    @Query("UPDATE videos SET saved = 0 WHERE id = :id AND saved = 1")
    abstract suspend fun clearSaved(id: String)

    @Transaction
    open suspend fun toggleSaved(video: VideoItem) {
        val previous = find(video.id)
        put(
            VideoRecord.from(video).copy(
                saved = !(previous?.saved ?: false),
                isMusic = video.isMusic || previous?.isMusic == true,
                watchedAt =
                    previous?.watchedAt ?: 0,
            ),
        )
    }

    @Query(
        "DELETE FROM videos WHERE saved = 0 AND id NOT IN (SELECT videoId FROM playlist_entries UNION SELECT videoId FROM downloads UNION SELECT videoId FROM queue_entries UNION SELECT videoId FROM local_notifications)",
    )
    protected abstract suspend fun deleteUnsaved()

    @Query("UPDATE videos SET watchedAt = 0")
    protected abstract suspend fun clearSavedHistory()

    @Transaction
    open suspend fun clearHistory() {
        deleteUnsaved()
        clearSavedHistory()
    }
}
