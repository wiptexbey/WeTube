package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.VideoItem

internal suspend fun readMusicPlaylist(allPages: Boolean, maxItems: Int = Int.MAX_VALUE, page: suspend (Boolean) -> AccountCollection): List<VideoItem> {
    require(maxItems > 0)
    var current = page(false)
    val videos = linkedMapOf<String, VideoItem>()
    val visited = hashSetOf<String>()
    // shortcut: at most 200 pages per action, use incremental playlist jobs for larger libraries.
    repeat(200) {
        current.error?.let { error -> throw IllegalStateException(error) }
        check(current.loaded && !current.loading) { "Liste henüz yüklenemedi. Yeniden dene." }
        current.videos.forEach { videos[it.id] = it }
        val token = current.token
        if (!allPages || token == null || videos.size >= maxItems) return videos.values.take(maxItems)
        check(visited.add(token)) { "Liste sayfası tekrarlanıyor. Listeyi yenileyip tekrar dene." }
        current = page(true)
    }
    error("Liste tek işlem için çok büyük. Daha küçük listeler halinde indir.")
}
