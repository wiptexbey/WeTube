package dev.PLACEHOLDER.app.ui.component

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import coil3.imageLoader
import coil3.request.ImageRequest
import dev.PLACEHOLDER.app.model.VideoItem
import kotlinx.coroutines.*

val LocalPendingCoverBatch = compositionLocalOf<Set<String>> { emptySet() }

/** Only coordinate the first viewport; never wait for the entire infinite feed. */
@Composable
fun initialCoverBatch(videos: List<VideoItem>, enabled: Boolean): Set<String> {
    val context = LocalContext.current
    val density = androidx.compose.ui.platform.LocalDensity.current
    val width = (androidx.compose.ui.platform.LocalConfiguration.current.screenWidthDp.coerceAtMost(720) * density.density).toInt().coerceIn(1, 1440)
    val urls = videos.take(2).mapNotNull { it.thumbnailUrl }.distinct()
    var completed by remember(urls) { mutableStateOf(emptySet<String>()) }
    LaunchedEffect(urls, enabled) {
        if (!enabled || urls.isEmpty()) return@LaunchedEffect
        prepareInitialCovers(urls) { url ->
                try {
                    withTimeoutOrNull(5_000) {
                        prepareArtwork(context, url, width)
                    }
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { /* The visible card retains its own retry/fallback. */ }
                finally { completed = completed + url }
        }
    }
    return if (enabled) urls.toSet() - completed else emptySet()
}

internal suspend fun prepareInitialCovers(urls: List<String>, load: suspend (String) -> Unit) = supervisorScope {
    urls.distinct().take(2).map { url -> async { load(url) } }.awaitAll()
}
