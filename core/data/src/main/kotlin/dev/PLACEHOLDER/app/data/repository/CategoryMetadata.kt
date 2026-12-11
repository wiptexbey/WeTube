package dev.PLACEHOLDER.app.data.repository

import android.content.Context
import dev.PLACEHOLDER.app.model.VideoItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

private val metadataWrites = Mutex()
internal fun cachedCategoryMetadata(context: Context, id: String, maxAge: Long = 86_400_000): Int? {
    val stored = context.getSharedPreferences("video-category-metadata", Context.MODE_PRIVATE).getString(id, null)?.split(':') ?: return null
    if (stored.size != 2 || System.currentTimeMillis() - (stored[0].toLongOrNull() ?: 0) !in 0..maxAge) return null
    return stored[1].toIntOrNull()
}
internal suspend fun storeCategoryMetadata(context: Context, id: String, category: Int) = withContext(Dispatchers.IO) {
    metadataWrites.withLock {
        val prefs = context.getSharedPreferences("video-category-metadata", Context.MODE_PRIVATE)
        val editor = prefs.edit()
        if (prefs.all.size >= 256) prefs.all.entries.sortedBy { it.value.toString().substringBefore(':').toLongOrNull() ?: 0 }.take(prefs.all.size - 255).forEach { editor.remove(it.key) }
        editor.putString(id, "${System.currentTimeMillis()}:$category").apply()
    }
}
internal fun enrichCategoryMetadata(context: Context, video: VideoItem): VideoItem {
    val id = video.contentCategoryId ?: cachedCategoryMetadata(context, video.id, 7 * 86_400_000L) ?: return video
    return video.copy(contentCategoryId = id, isMusic = id == 10, topicKey = if (id == 20) gameTopic(video) else video.topicKey)
}
