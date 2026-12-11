package dev.PLACEHOLDER.app.media

import dev.PLACEHOLDER.app.model.VideoItem

/** One bounded recommendation session, independent of quality/player recreation. */
internal class RelatedFeed(anchor: VideoItem, initial: List<VideoItem>, private val live: Boolean) {
    private val seen = linkedSetOf(anchor.id)
    private val sources = ArrayDeque<VideoItem>()
    private val usedSources = mutableSetOf<String>()
    var hasMore = true
        private set

    init { accept(initial); sources.addFirst(anchor) }

    private fun accept(items: List<VideoItem>): List<VideoItem> = items.filter {
        seen.size < 1000 && (live || !it.isLive) && seen.add(it.id)
    }.also { fresh ->
        sources.addAll(fresh)
        while (sources.size > 48) sources.removeLast()
    }

    suspend fun next(load: suspend (String) -> List<VideoItem>): List<VideoItem> {
        if (!hasMore) return emptyList()
        repeat(4) {
            while (sources.firstOrNull()?.id in usedSources) sources.removeFirst()
            val source = sources.firstOrNull() ?: run { hasMore = false; return emptyList() }
            // Keep the source pending on network failure so a retry resumes here.
            val result = load(source.url)
            sources.removeFirst()
            usedSources.add(source.id)
            val fresh = accept(result)
            hasMore = sources.isNotEmpty() && seen.size < 1000
            if (fresh.isNotEmpty()) return fresh
        }
        // A few duplicate sources do not mean the remaining sources are exhausted.
        hasMore = sources.isNotEmpty() && seen.size < 1000
        return emptyList()
    }
}

internal fun PlaybackQueueState.openPlan(video: VideoItem): PlaybackQueueState {
    val index = videos.indexOfFirst { it.id == video.id }
    return if (index >= 0) copy(videos = videos.toMutableList().apply { this[index] = video }, currentIndex = index)
    else PlaybackQueueState(listOf(video), 0)
}

data class RelatedFeedStatus(val loading: Boolean = false, val failed: Boolean = false, val hasMore: Boolean = true)
