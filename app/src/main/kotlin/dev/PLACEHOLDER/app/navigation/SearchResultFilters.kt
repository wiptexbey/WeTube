package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import dev.PLACEHOLDER.app.model.SearchResult

internal enum class SearchDuration(private val sourceLabel: String) {
    ALL("Tüm süreler"), SHORT("4 dakikadan kısa"), MEDIUM("4–20 dakika"), LONG("20 dakikadan uzun");
    val label get() = dev.PLACEHOLDER.app.common.UiText.source(sourceLabel)
}

internal enum class SearchOrder(private val sourceLabel: String) {
    SOURCE("Kaynak sırası"), VIEWS("Görüntülenme"), SHORTEST("Süre: kısadan uzuna"), NEWEST("En yeni");
    val label get() = dev.PLACEHOLDER.app.common.UiText.source(sourceLabel)
}

internal fun filterSearchVideos(
    results: List<SearchResult>,
    duration: SearchDuration,
    order: SearchOrder,
): List<SearchResult.Video> {
    val videos = results.filterIsInstance<SearchResult.Video>().filter { item ->
        when (duration) {
            SearchDuration.ALL -> true
            SearchDuration.SHORT -> item.video.durationSeconds in 1 until 240
            SearchDuration.MEDIUM -> item.video.durationSeconds in 240..1200
            SearchDuration.LONG -> item.video.durationSeconds > 1200
        }
    }
    return when (order) {
        SearchOrder.SOURCE -> videos
        SearchOrder.VIEWS -> videos.sortedByDescending { it.video.viewCount }
        SearchOrder.SHORTEST -> videos.sortedBy { it.video.durationSeconds.takeIf { seconds -> seconds > 0 } ?: Long.MAX_VALUE }
        SearchOrder.NEWEST -> videos.sortedByDescending { it.video.publishedAtMs }
    }
}
