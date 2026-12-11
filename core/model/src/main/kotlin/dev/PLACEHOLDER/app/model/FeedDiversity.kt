package dev.PLACEHOLDER.app.model

import java.util.ArrayDeque
import java.util.Locale
import java.util.PriorityQueue

fun videoCreatorKey(video: VideoItem): String = video.channel.trim().lowercase(Locale.ROOT).removePrefix("@").ifBlank {
    video.channelUrl?.substringBefore('?')?.trimEnd('/') ?: video.id
}

/** Keep the existing order wherever possible, but never place one creator twice in a row. */
fun diverseVideoFeed(videos: List<VideoItem>, limit: Int = 1000): List<VideoItem> {
    val groups = videos.distinctBy { it.id }.withIndex().groupBy { videoCreatorKey(it.value) }
        .mapValues { ArrayDeque(it.value) }
    val pending = PriorityQueue<String>(compareBy { groups.getValue(it).first.index })
    pending.addAll(groups.keys)
    val result = ArrayList<VideoItem>(minOf(videos.size, limit.coerceAtLeast(0)))
    var previous: String? = null
    while (pending.isNotEmpty() && result.size < limit) {
        var key = pending.remove()
        if (key == previous) {
            if (pending.isEmpty()) break
            val other = pending.remove()
            pending.add(key)
            key = other
        }
        result += groups.getValue(key).removeFirst().value
        previous = key
        if (groups.getValue(key).isNotEmpty()) pending.add(key)
    }
    return result
}

fun freshDiverseFeed(videos: List<VideoItem>, limit: Int = 1000, now: Long = System.currentTimeMillis()): List<VideoItem> =
    diverseVideoFeed(videos.sortedBy { video ->
        val age = video.publishedAtMs?.let { now - it }
        if (age != null && age in 0..604_800_000L) 0 else 1
    }, limit)
