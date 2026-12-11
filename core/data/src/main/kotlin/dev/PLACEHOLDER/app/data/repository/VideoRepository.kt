package dev.PLACEHOLDER.app.data.repository

import dev.PLACEHOLDER.app.model.PlaybackPlan
import dev.PLACEHOLDER.app.model.SearchPage
import dev.PLACEHOLDER.app.model.VideoItem
import kotlinx.coroutines.flow.Flow

interface VideoRepository {
    val saved: Flow<List<VideoItem>>
    val history: Flow<List<VideoItem>>
    suspend fun search(query: String, nextPageToken: String? = null): SearchPage
    suspend fun resolve(url: String): PlaybackPlan
    suspend fun resolveForPlayback(url: String): PlaybackPlan = resolve(url)
    suspend fun resolveBackground(url: String, refresh: Boolean = false): PlaybackPlan = if (refresh) resolve(url) else resolveForPlayback(url)
    suspend fun markWatched(video: VideoItem)
    suspend fun toggleSaved(video: VideoItem)
    suspend fun clearHistory()
}
