package dev.PLACEHOLDER.app.model

fun nextVideoCoverWindow(videos: List<VideoItem>, visibleKeys: List<String>): List<VideoItem> {
    val indexes = videos.withIndex().associate { it.value.id to it.index }
    val last = visibleKeys.mapNotNull { indexes[it] ?: indexes[it.substringAfterLast(':')] }.maxOrNull() ?: -1
    return videos.drop(last + 1).take(3)
}
