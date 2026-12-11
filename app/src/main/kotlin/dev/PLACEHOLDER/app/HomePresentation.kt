package dev.PLACEHOLDER.app

internal fun homeFeedCategory(category: String): String = if (category == "Rulet") "Tümü" else category

internal enum class HomeContentSource { RESTORING, ACCOUNT, DISCOVERY }
internal fun homeContentSource(restoring: Boolean, accountHome: Boolean, hasAccountVideos: Boolean,
    accountFailed: Boolean, accountLoading: Boolean): HomeContentSource = when {
    restoring -> HomeContentSource.RESTORING
    accountHome && (hasAccountVideos || !accountFailed || accountLoading) -> HomeContentSource.ACCOUNT
    else -> HomeContentSource.DISCOVERY
}

internal fun mergeCategoryFeed(category: String, previous: List<dev.PLACEHOLDER.app.model.VideoItem>, incoming: List<dev.PLACEHOLDER.app.model.VideoItem>, more: Boolean, anchorId: String? = null): List<dev.PLACEHOLDER.app.model.VideoItem> {
    val old = previous.filter { dev.PLACEHOLDER.app.data.repository.matchesRecommendationCategory(it, category) }
    val fresh = incoming.filter { dev.PLACEHOLDER.app.data.repository.matchesRecommendationCategory(it, category) }
    if (category == "Müzik") {
        val songs = (if (more) old + fresh else fresh + old).distinctBy { dev.PLACEHOLDER.app.data.repository.musicSongKey(it) }
        if (!more) return songs.take(HOME_WINDOW_SIZE)
        val excess = (songs.size - HOME_WINDOW_SIZE).coerceAtLeast(0)
        val anchor = songs.indexOfFirst { it.id == anchorId }.takeIf { it >= 0 } ?: excess
        return songs.drop(minOf(excess, anchor)).take(HOME_WINDOW_SIZE)
    }
    if (category == "Tümü" && !more && fresh.isNotEmpty()) return dev.PLACEHOLDER.app.model.diverseVideoFeed(fresh, HOME_WINDOW_SIZE)
    if (!more) return refreshedHomeVideos(old, fresh)
    if (category == "Tümü") return appendHomeVideos(old, fresh)
    val merged = (old + fresh).distinctBy { it.id }
    val excess = (merged.size - HOME_WINDOW_SIZE).coerceAtLeast(0)
    val anchor = merged.indexOfFirst { it.id == anchorId }.takeIf { it >= 0 } ?: excess
    return merged.drop(minOf(excess, anchor)).take(HOME_WINDOW_SIZE)
}

internal enum class HomeTapAction { IGNORE, TOP, REFRESH }
internal fun homeExcludedIds(previous: List<dev.PLACEHOLDER.app.model.VideoItem>, recent: List<String> = emptyList(), refreshing: Boolean): Set<String> =
    if (refreshing) previous.take(12).mapTo(hashSetOf()) { it.id }
    else (recent + previous.map { it.id }).toSet()

internal fun showHomeSkeleton(hasVideos: Boolean, loading: Boolean, retryPending: Boolean, loadFinished: Boolean): Boolean =
    !hasVideos && (loading || retryPending || !loadFinished)

internal fun homeTapAction(firstIndex: Int, offset: Int, busy: Boolean, scrolling: Boolean): HomeTapAction = when {
    scrolling -> HomeTapAction.IGNORE
    firstIndex > 0 || offset > 0 -> HomeTapAction.TOP
    busy -> HomeTapAction.IGNORE
    else -> HomeTapAction.REFRESH
}

internal fun isInactiveHomeCategory(category: String): Boolean = category !in setOf("Tümü", "Müzik", "Oyun", "Rulet")

internal fun networkNoticeNeeded(screen: String, offlinePlayback: Boolean): Boolean =
    screen !in setOf("home", "downloads", "you", "localPlaylist") && !(screen == "player" && offlinePlayback)

internal fun homeRetryAllowed(emptyOrFailedPages: Int): Boolean = emptyOrFailedPages < 3
internal fun showHomeFailure(hasVideos: Boolean, loading: Boolean, retryPending: Boolean): Boolean =
    !hasVideos && !loading && !retryPending
