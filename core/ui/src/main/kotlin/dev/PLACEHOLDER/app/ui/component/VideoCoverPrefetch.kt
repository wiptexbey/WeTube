package dev.PLACEHOLDER.app.ui.component

import androidx.compose.runtime.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.model.videoArtworkCandidates
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

val LocalCoverPrefetchEnabled = staticCompositionLocalOf { true }

/** Only the next three covers, with two requests at most; no video bytes are downloaded. */
@Composable
fun PrefetchVideoCovers(videos: List<VideoItem>, scroll: LazyListState, active: Boolean = true, skipFirst: Int = 0) {
    val context = LocalContext.current
    val enabled = active && LocalCoverPrefetchEnabled.current
    val width = with(LocalDensity.current) { LocalConfiguration.current.screenWidthDp.coerceAtMost(720).dp.roundToPx() }
    val seen = remember { linkedSetOf<String>() }
    val currentVideos by rememberUpdatedState(videos)
    LaunchedEffect(scroll, enabled, width) {
        if (!enabled) return@LaunchedEffect
        val gate = Semaphore(2)
        prefetchCoverWindows(snapshotFlow { currentVideos to scroll.layoutInfo.visibleItemsInfo.map { it.key.toString() } }) { video ->
            val original = video.thumbnailUrl ?: return@prefetchCoverWindows
            if (currentVideos.take(skipFirst).any { it.id == video.id } || original in seen) return@prefetchCoverWindows
            val loaded = try {
                gate.withPermit { withTimeoutOrNull(5_000) { prepareArtwork(context, original, width.coerceAtMost(1440)) } == true }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { false }
            if (loaded) {
                seen.add(original)
                while (seen.size > 48) seen.remove(seen.first())
            }
        }
    }
}
