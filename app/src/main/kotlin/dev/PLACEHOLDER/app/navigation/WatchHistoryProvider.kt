package dev.PLACEHOLDER.app.navigation

import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.PLACEHOLDER.app.LibraryViewModel
import dev.PLACEHOLDER.app.ui.component.LocalThumbnailWatchProgress

@Composable
internal fun WatchHistoryProvider(library: LibraryViewModel, enabled: Boolean, content: @Composable () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val positions = if (enabled) library.watchProgress.collectAsStateWithLifecycle().value else emptyMap()
    CompositionLocalProvider(LocalThumbnailWatchProgress provides positions,
        dev.PLACEHOLDER.app.ui.component.LocalChannelAvatarLoader provides context.avatarImageLoader(), content = content)
}
