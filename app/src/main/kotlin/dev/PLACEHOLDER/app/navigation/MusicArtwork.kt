package dev.PLACEHOLDER.app.navigation

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.ui.component.rememberSkeletonPulse
import dev.PLACEHOLDER.app.ui.component.VideoArtwork

@Composable
internal fun MusicArtwork(video: VideoItem, modifier: Modifier = Modifier) {
    val url = video.thumbnailUrl
    var loading by remember(video.id, url) { mutableStateOf(!url.isNullOrBlank()) }
    Box(modifier.background(MaterialTheme.colorScheme.surfaceContainer), contentAlignment = Alignment.Center) {
        if (!loading) Icon(WiIcons.Music, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
        if (!url.isNullOrBlank()) VideoArtwork(url, Modifier.fillMaxSize(), contentScale = androidx.compose.ui.layout.ContentScale.Fit, onReady = { loading = false })
        if (loading) SkeletonTile(rememberSkeletonPulse(), Modifier.fillMaxSize())
    }
}
