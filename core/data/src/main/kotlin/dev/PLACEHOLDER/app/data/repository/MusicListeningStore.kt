package dev.PLACEHOLDER.app.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.PLACEHOLDER.app.model.VideoItem
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json

@Singleton
class MusicListeningStore @Inject constructor(@ApplicationContext context: Context) {
    private val lock = Mutex()
    private val preferences = CoroutineScope(SupervisorJob() + Dispatchers.IO).async {
        context.getSharedPreferences("music-listening", Context.MODE_PRIVATE)
    }
    suspend fun recent(): List<VideoItem> = withContext(Dispatchers.IO) { lock.withLock { read() } }
    private suspend fun read(): List<VideoItem> {
        val prefs = preferences.await()
        return runCatching { Json.decodeFromString<List<VideoItem>>(prefs.getString("recent", "[]") ?: "[]").take(30) }.getOrDefault(emptyList())
    }
    suspend fun record(video: VideoItem) = withContext(Dispatchers.IO) {
        lock.withLock {
            preferences.await().edit().putString("recent", Json.encodeToString((listOf(video) + read()).distinctBy { it.id }.take(30))).apply()
        }
    }
}
