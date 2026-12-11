package dev.PLACEHOLDER.app.database

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(
    entities = [
        VideoRecord::class, FollowRecord::class, PlaylistRecord::class, PlaylistEntry::class,
        DownloadRecord::class, ProgressRecord::class, QueueEntry::class, QueueState::class,
        LocalNotificationRecord::class, LibrarySetting::class,
    ],
    version = 4,
    exportSchema = true,
)
abstract class LibraryDatabase : RoomDatabase() {
    abstract fun videos(): VideoDao
    abstract fun library(): LocalLibraryDao
}
