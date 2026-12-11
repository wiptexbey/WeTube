package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.QueueMusic
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.filled.ClosedCaption
import androidx.compose.material.icons.filled.Forward10
import androidx.compose.material.icons.filled.Fullscreen
import androidx.compose.material.icons.filled.FullscreenExit
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.HighQuality
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Replay10
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.key
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.PLACEHOLDER.app.media.PlaybackConnection
import dev.PLACEHOLDER.app.model.VideoQuality

@Composable
internal fun PlaybackControls(
    playback: PlaybackConnection,
    fullscreen: Boolean,
    onFullscreen: () -> Unit,
    onQuality: (VideoQuality) -> Unit,
    showTransport: Boolean = true,
    onMenuVisibility: (Boolean) -> Unit = {},
    onLock: () -> Unit = {},
) {
    val controller by playback.controller.collectAsStateWithLifecycle()
    val status by playback.status.collectAsStateWithLifecycle()
    val options by playback.options.collectAsStateWithLifecycle()
    var timelineActive by remember { mutableStateOf(false) }
    var settings by remember { mutableStateOf<String?>(null) }
    DisposableEffect(Unit) { onDispose { onMenuVisibility(false) } }
    LaunchedEffect(settings, timelineActive) { onMenuVisibility(settings != null || timelineActive) }
    Box(
        Modifier.fillMaxSize().background(playerScrim)
            .then(if (fullscreen) Modifier.safeDrawingPadding() else Modifier),
    ) {
        Row(
            Modifier.align(Alignment.TopCenter).fillMaxWidth().padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(Modifier.weight(1f), horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically) {
                if (fullscreen) Row(Modifier.weight(1f, fill = false).horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
                    playerTopActions(true, options.playerShortcuts).filter { it != "more" }.forEach { shortcut ->
                        val (icon, label) = when (shortcut) {
                            "lock" -> Icons.Default.Lock to tr("ui_b80e770cae21")
                            "captions" -> Icons.Default.ClosedCaption to if (options.captionLanguage == null) tr("ui_bee20183ce63") else tr("ui_aafee0d12986")
                            "sleep" -> Icons.Default.Timer to tr("ui_7dd1783b2e50")
                            "quality" -> Icons.Default.HighQuality to tr("ui_f11a64653f2c")
                            "speed" -> Icons.Default.Speed to tr("ui_167b5efe07b2")
                            else -> Icons.AutoMirrored.Filled.QueueMusic to tr("ui_4f1a207de0e6")
                        }
                        PlayerIcon(icon, label, { when (shortcut) { "lock" -> onLock(); "captions" -> playback.toggleCaptions(); else -> settings = shortcut } },
                            selected = if (shortcut == "captions") options.captionLanguage != null else null)
                    }
                }
                PlayerIcon(WiIcons.More, tr("ui_b3a17664aab9"), { settings = "main" })
            }
        }
        if (showTransport) Row(
            Modifier.align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(if (fullscreen) 24.dp else 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            LocalButtonAppearance.current.buttons(ButtonGroup.PLAYBACK).forEach { button ->
                when (button) {
                    "previous" -> PlayerIcon(WiIcons.Previous, tr("ui_d24654414297"), playback::previous)
                    "play" -> PlayerIcon(
                        if (status.playing) WiIcons.Pause else WiIcons.Play,
                        if (status.playing) tr("ui_37568733f25e") else tr("ui_6025c18889fc"),
                        playback::toggle,
                        large = true,
                    )
                    "next" -> PlayerIcon(WiIcons.Next, tr("ui_4e654c0c34d1"), playback::next)
                }
            }
        }
        key(status.video?.id) {
            PlaybackTimeline(
                controller = controller,
                chapters = playback.currentPlan?.chapters.orEmpty(),
                storyboard = playback.currentPlan?.takeUnless { status.offline || it.isLive }?.seekStoryboard,
                liveHint = status.video?.isLive == true,
                height = status.height,
                modifier = Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = 12.dp),
                onInteraction = { timelineActive = it },
            ) {
                PlayerIcon(
                    if (fullscreen) WiIcons.Contract else WiIcons.Expand,
                    if (fullscreen) tr("ui_5c1fca99cfda") else tr("ui_617cee8607e1"),
                    onFullscreen,
                )
            }
        }
    }
    settings?.let { section -> PlayerSettings(playback, section, onQuality, fullscreen = fullscreen) { settings = null } }
}

@Composable
private fun PlayerIcon(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
    large: Boolean = false,
    selected: Boolean? = null,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale = animateFloatAsState(if (pressed) 0.90f else 1f, tween(130), label = "player press")
    IconButton(
        onClick = onClick,
        interactionSource = interaction,
        modifier = Modifier.size(if (large) 58.dp else 48.dp)
            .semantics { contentDescription = label },
    ) {
        Box(
            Modifier.size(if (large) 56.dp else 36.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                }
                .background(Color.Black.copy(alpha = if (large) 0.58f else 0.34f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Crossfade(icon, animationSpec = tween(150), label = "player glyph") { glyph ->
                Icon(
                    glyph,
                    null,
                    tint = Color.White.copy(alpha = if (selected == false) 0.55f else 1f),
                    modifier = Modifier.size(if (large) 30.dp else 20.dp),
                )
            }
        }
    }
}

private val playerScrim = Brush.verticalGradient(
    0f to Color.Black.copy(alpha = 0.64f),
    0.40f to Color.Transparent,
    0.58f to Color.Transparent,
    1f to Color.Black.copy(alpha = 0.78f),
)

internal fun playerTopActions(fullscreen: Boolean, shortcuts: Set<String>): List<String> =
    if (!fullscreen) listOf("more") else listOf("lock") +
        listOf("captions", "sleep", "quality", "speed", "queue").filter { it in shortcuts } + "more"
