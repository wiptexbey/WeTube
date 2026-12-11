package dev.PLACEHOLDER.app.database

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

val LIBRARY_MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        LIBRARY_V2_SQL.forEach(db::execSQL)
    }
}

val LIBRARY_MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE downloads ADD COLUMN qualityHeight INTEGER NOT NULL DEFAULT 0")
    }
}

internal val LIBRARY_V2_SQL = listOf(
    "CREATE TABLE IF NOT EXISTS follows (channelUrl TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, notificationsEnabled INTEGER NOT NULL, checkedAt INTEGER NOT NULL, knownVideoIds TEXT NOT NULL)",
    "CREATE TABLE IF NOT EXISTS playlists (id TEXT NOT NULL PRIMARY KEY, name TEXT NOT NULL, createdAt INTEGER NOT NULL)",
    "CREATE TABLE IF NOT EXISTS playlist_entries (playlistId TEXT NOT NULL, videoId TEXT NOT NULL, position INTEGER NOT NULL, PRIMARY KEY(playlistId, videoId))",
    "CREATE TABLE IF NOT EXISTS downloads (videoId TEXT NOT NULL PRIMARY KEY, state TEXT NOT NULL, downloadedBytes INTEGER NOT NULL, totalBytes INTEGER NOT NULL, path TEXT, error TEXT, workId TEXT NOT NULL, validator TEXT)",
    "CREATE TABLE IF NOT EXISTS progress (videoId TEXT NOT NULL PRIMARY KEY, positionMs INTEGER NOT NULL)",
    "CREATE TABLE IF NOT EXISTS queue_entries (position INTEGER NOT NULL PRIMARY KEY, videoId TEXT NOT NULL)",
    "CREATE TABLE IF NOT EXISTS queue_state (id INTEGER NOT NULL PRIMARY KEY, currentIndex INTEGER NOT NULL, positionMs INTEGER NOT NULL)",
    "CREATE TABLE IF NOT EXISTS local_notifications (id TEXT NOT NULL PRIMARY KEY, channelUrl TEXT NOT NULL, videoId TEXT NOT NULL, title TEXT NOT NULL, createdAt INTEGER NOT NULL, `read` INTEGER NOT NULL)",
    "CREATE TABLE IF NOT EXISTS library_settings (`key` TEXT NOT NULL PRIMARY KEY, value TEXT NOT NULL)",
)

val LIBRARY_MIGRATION_3_4 = object : Migration(3, 4) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE videos ADD COLUMN isMusic INTEGER NOT NULL DEFAULT 0")
    }
}
