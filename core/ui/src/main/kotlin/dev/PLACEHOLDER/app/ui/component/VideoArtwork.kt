package dev.PLACEHOLDER.app.ui.component

import androidx.compose.runtime.*
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import coil3.compose.AsyncImage

val LocalArtworkScrollState = compositionLocalOf<androidx.compose.foundation.lazy.LazyListState?> { null }
val LocalChannelAvatarLoader = staticCompositionLocalOf<coil3.ImageLoader?> { null }

@Composable
fun VideoArtwork(url: String?, modifier: Modifier = Modifier, contentScale: ContentScale = ContentScale.Fit, onReady: () -> Unit = {}) {
    val context = LocalContext.current
    val ready by rememberUpdatedState(onReady)
    val waiting = url in LocalPendingCoverBatch.current
    Box(modifier) {
        if (waiting || url.isNullOrBlank()) return@Box
        val candidates = remember(url) { ArtworkSources.candidates(url) }
        var candidate by remember(url) { mutableIntStateOf(0) }
        var retry by remember(url) { mutableIntStateOf(0) }
        LaunchedEffect(url, candidate) {
            if (candidate >= candidates.size && retry < 1) {
                kotlinx.coroutines.delay(750)
                retry++
                candidate = 0
            }
        }
        val source = candidates.getOrNull(candidate) ?: return@Box
        val request = remember(url, source, context) { artworkRequest(context, url, source) }
        key(source, retry) {
            AsyncImage(request, null, Modifier.fillMaxSize(), contentScale = contentScale,
                onSuccess = { state ->
                    if (usableArtwork(source, state.result.image.width, state.result.isSampled)) { ArtworkSources.success(url, source); ready() }
                    else candidate++
                },
                onError = { candidate++; if (candidate >= candidates.size) ready() })
        }
    }
}
