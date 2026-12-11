package dev.PLACEHOLDER.app.ui.component

import dev.PLACEHOLDER.app.common.UiText.text as tr
import android.content.Intent
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.LocalDensity
import coil3.compose.AsyncImage
import dev.PLACEHOLDER.app.model.publicationLabel
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.model.isMusicRecommendation
import dev.PLACEHOLDER.app.model.isShortRecommendation

val LocalThumbnailWatchProgress = androidx.compose.runtime.compositionLocalOf<Map<String, Long>> { emptyMap() }

@Composable
fun VideoCard(
    video: VideoItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onSave: (() -> Unit)? = null,
    isSaved: Boolean = false,
    onChannel: (() -> Unit)? = null,
    actions: List<Pair<String, () -> Unit>> = emptyList(),
    preview: (@Composable () -> Unit)? = null,
    onAvatarError: () -> Unit = {},
) {
    val metadata = remember(video, dev.PLACEHOLDER.app.common.UiText.preferredLanguage, java.util.Locale.getDefault()) { videoMetadata(video) }
    Column(modifier.fillMaxWidth().padding(bottom = 20.dp)) {
        VideoPressTarget(
            Modifier.fillMaxWidth().padding(horizontal = 12.dp).aspectRatio(16f / 9f)
                .clip(MaterialTheme.shapes.medium),
            onClick, preview,
        ) { VideoThumbnail(video, Modifier.fillMaxSize()) }
        Row(
            Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp),
            verticalAlignment = Alignment.Top,
        ) {
            Box(
                Modifier.size(
                    36.dp,
                ).clip(CircleShape).background(MaterialTheme.colorScheme.secondaryContainer)
                    .clickable(enabled = onChannel != null) {
                        onChannel?.invoke()
                    },
                contentAlignment = Alignment.Center,
            ) {
                Text(video.channel.take(1).uppercase(), style = MaterialTheme.typography.titleSmall)
                video.channelAvatarUrl?.let { avatar ->
                    AsyncImage(
                        avatar,
                        null,
                        imageLoader = LocalChannelAvatarLoader.current ?: coil3.SingletonImageLoader.get(LocalContext.current),
                        contentScale = ContentScale.Crop,
                        onError = { onAvatarError() },
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f).clickable(onClick = onClick)) {
                Text(
                    video.title,
                    maxLines = Int.MAX_VALUE,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Medium,
                    style = MaterialTheme.typography.titleSmall,
                )
                Text(
                    metadata,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(top = 3.dp),
                )
            }
            VideoOverflow(video, onSave, isSaved, onChannel, actions)
        }
    }
}

@Composable
fun VideoRow(
    video: VideoItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    onSave: (() -> Unit)? = null,
    isSaved: Boolean = false,
    onChannel: (() -> Unit)? = null,
    actions: List<Pair<String, () -> Unit>> = emptyList(),
    preview: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier.fillMaxWidth().clickable(interactionSource = remember { MutableInteractionSource() },
            indication = null, onClick = onClick).padding(start = 12.dp, bottom = 14.dp),
        verticalAlignment = Alignment.Top,
    ) {
        val thumbnail = Modifier.width(148.dp).aspectRatio(16f / 9f).clip(RoundedCornerShape(8.dp))
        if (preview == null) VideoThumbnail(video, thumbnail)
        else VideoPressTarget(thumbnail, onClick, preview) { VideoThumbnail(video, Modifier.fillMaxSize()) }
        Column(Modifier.weight(1f).padding(start = 10.dp)) {
            Text(
                video.title,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium.copy(fontSize = 13.sp, lineHeight = 17.sp),
                fontWeight = FontWeight.Medium,
            )
            Text(
                video.channel,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp),
                modifier = Modifier.padding(top = 4.dp),
            )
            val details = listOfNotNull(
                formatViews(video.viewCount).takeIf { video.viewCount >= 0 }, publicationLabel(video),
            ).joinToString(" · ")
            if (details.isNotBlank()) Text(details, maxLines = 1, overflow = TextOverflow.Ellipsis,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.sp, lineHeight = 14.sp))

        }
        VideoOverflow(video, onSave, isSaved, onChannel, actions)
    }
}

@Composable
fun VideoPressTarget(
    modifier: Modifier,
    onClick: () -> Unit,
    preview: (@Composable () -> Unit)?,
    poster: @Composable BoxScope.() -> Unit,
) {
    if (preview == null) {
        Box(modifier.clickable(onClick = onClick)) { poster() }
        return
    }
    val interaction = remember { MutableInteractionSource() }
    var previewing by remember { mutableStateOf(false) }
    var gestureMuted by remember { mutableStateOf<PreviewSoundRequest?>(null) }
    var gestureRevision by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val windowFocused = androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
    LaunchedEffect(windowFocused) { if (!windowFocused) { previewing = false; gestureMuted = null } }
    val threshold = with(LocalDensity.current) { 24.dp.toPx() }
    val configuration = LocalViewConfiguration.current
    val quickHold = remember(configuration) { object : androidx.compose.ui.platform.ViewConfiguration by configuration {
        override val longPressTimeoutMillis = 280L
    } }
    androidx.compose.runtime.CompositionLocalProvider(LocalViewConfiguration provides quickHold,
        LocalPreviewMuteRequest provides gestureMuted) {
    Box(modifier.combinedClickable(
        interactionSource = interaction,
        indication = null,
        onClick = onClick,
        onLongClickLabel = tr("ui_79014e85d791"),
        hapticFeedbackEnabled = false,
        onLongClick = { previewing = true },
    ).pointerInput(threshold) {
        var vertical = 0f
        awaitPointerEventScope {
            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.pressed }
                if (change == null) { previewing = false; gestureMuted = null; vertical = 0f; continue }
                if (!previewing) { vertical = 0f; continue }
                vertical += change.position.y - change.previousPosition.y
                previewMuteForDrag(vertical, threshold)?.let { mute ->
                    gestureRevision++
                    gestureMuted = PreviewSoundRequest(mute, gestureRevision)
                    vertical = 0f
                }
            }
        }
    }) {
        poster()
        if (previewing) preview()
    }
    }
}

data class PreviewSoundRequest(val muted: Boolean, val revision: Int)
val LocalPreviewMuteRequest = androidx.compose.runtime.compositionLocalOf<PreviewSoundRequest?> { null }
internal fun previewMuteForDrag(delta: Float, threshold: Float): Boolean? = when {
    delta >= threshold -> true
    delta <= -threshold -> false
    else -> null
}

@Composable
private fun VideoThumbnail(video: VideoItem, modifier: Modifier) {
    Box(modifier.background(videoPlaceholderColor())) {
        VideoArtwork(video.thumbnailUrl, Modifier.fillMaxSize(),
            contentScale = if (video.isMusicRecommendation() || video.isShortRecommendation()) ContentScale.Fit else ContentScale.Crop)
        if (video.thumbnailUrl in LocalPendingCoverBatch.current) {
            val pulse = rememberSkeletonPulse()
            androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                drawRect(Color.White.copy(alpha = 0.035f + 0.025f * pulse.value))
            }
        }
        val positions = LocalThumbnailWatchProgress.current
        val fraction = dev.PLACEHOLDER.app.model.videoWatchFraction(video, positions[video.id])
        val progressColor = MaterialTheme.colorScheme.primary
        if (fraction > 0f) androidx.compose.foundation.Canvas(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(3.dp)
                .semantics { contentDescription = if (fraction == 1f) tr("ui_8b84f2935c29") else tr("ui_9d6dda839dec", (fraction * 100).toInt()) }
        ) {
            drawRect(Color.White.copy(alpha = 0.3f))
            drawRect(progressColor, size = Size(size.width * fraction, size.height))
        }
        if (video.isLive || video.durationSeconds > 0) {
            Text(
                if (video.isLive) tr("ui_37859c3a549f") else formatDuration(video.durationSeconds),
                color = Color.White,
                style = MaterialTheme.typography.labelSmall,
                modifier = Modifier.align(Alignment.BottomEnd).padding(5.dp)
                    .background(
                        if (video.isLive) Color(0xFFB3261E) else Color.Black.copy(alpha = 0.8f),
                        RoundedCornerShape(3.dp),
                    )
                    .padding(horizontal = 4.dp, vertical = 1.dp),
            )
        }
    }
}

@Composable
private fun VideoOverflow(
    video: VideoItem,
    onSave: (() -> Unit)?,
    saved: Boolean,
    onChannel: (() -> Unit)?,
    actions: List<Pair<String, () -> Unit>>,
) {
    var expanded by remember(video.id) { mutableStateOf(false) }
    val context = LocalContext.current
    Box {
        IconButton(onClick = { expanded = true }, modifier = Modifier.size(36.dp)) {
            Icon(Icons.Outlined.MoreVert, tr("ui_35fd9dc7cafe"))
        }
        DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            actions.forEach { (label, action) ->
                DropdownMenuItem(text = { Text(dev.PLACEHOLDER.app.common.UiText.source(label)) }, onClick = {
                    expanded =
                        false
                    action()
                })
            }
            if (onSave !=
                null
            ) {
                DropdownMenuItem(text = {
                    Text(if (saved) tr("ui_93a71d43a7d3") else tr("ui_05fa4daffc06"))
                }, onClick = {
                    expanded =
                        false
                    onSave()
                })
            }
            if (onChannel !=
                null
            ) {
                DropdownMenuItem(text = { Text(tr("ui_e49e45fd6be6")) }, onClick = {
                    expanded =
                        false
                    onChannel()
                })
            }
            DropdownMenuItem(text = { Text(tr("ui_474eee76d12b")) }, onClick = {
                expanded = false
                context.startActivity(
                    Intent.createChooser(
                        Intent(Intent.ACTION_SEND).setType("text/plain")
                            .putExtra(Intent.EXTRA_TEXT, video.url),
                        tr("ui_47fccf299d4a"),
                    ),
                )
            })
        }
    }
}

@Composable
fun VideoSkeleton(modifier: Modifier = Modifier, sweep: State<Float>? = null) {
    val placeholder = videoPlaceholderColor()
    val lineShape = RoundedCornerShape(4.dp)
    val loading = sweep ?: rememberSkeletonPulse()
    Column(modifier.fillMaxWidth().padding(bottom = 20.dp)) {
        Box(Modifier.fillMaxWidth().padding(horizontal = 12.dp).aspectRatio(16f / 9f)
            .clip(MaterialTheme.shapes.medium).background(placeholder).drawWithContent {
                drawContent()
                val fraction = ((loading.value - 0.68f) / 0.16f).coerceIn(0f, 1f)
                val stripe = size.width * 0.6f
                val x = -stripe + (size.width + stripe * 2) * fraction
                drawRect(Brush.linearGradient(listOf(Color.Transparent, Color.White.copy(alpha = 0.055f), Color.Transparent),
                    start = Offset(x, 0f), end = Offset(x + stripe, size.height)))
            })
        Row(Modifier.fillMaxWidth().padding(start = 12.dp, top = 10.dp)) {
            Box(Modifier.size(36.dp).background(placeholder, CircleShape))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f).padding(top = 3.dp, end = 36.dp)) {
                Box(Modifier.fillMaxWidth(0.84f).height(12.dp).background(placeholder, lineShape))
                Spacer(Modifier.height(6.dp))
                Box(Modifier.fillMaxWidth(0.62f).height(12.dp).background(placeholder, lineShape))
                Spacer(Modifier.height(8.dp))
                Box(Modifier.fillMaxWidth(0.40f).height(8.dp).background(placeholder, lineShape))
            }
        }
    }
}

@Composable
private fun videoPlaceholderColor(): Color = with(MaterialTheme.colorScheme) {
    skeletonBaseColor(surface, onSurface)
}

internal fun skeletonBaseColor(surface: Color, foreground: Color): Color =
    if (surface.luminance() < 0.005f) foreground.copy(alpha = 0.11f).compositeOver(surface)
    else lerp(surface, foreground, 0.065f)

@Composable
fun rememberSkeletonPulse(): State<Float> {
    val transition = rememberInfiniteTransition(label = "skeleton")
    return transition.animateFloat(
        initialValue = 0.68f,
        targetValue = 0.84f,
        animationSpec = infiniteRepeatable(tween(1_500, easing = androidx.compose.animation.core.LinearEasing), RepeatMode.Restart),
        label = "skeleton alpha",
    )
}

@Composable
fun SkeletonLine(pulse: State<Float>, modifier: Modifier = Modifier) {
    val color = videoPlaceholderColor()
    Box(
        modifier.height(12.dp).drawBehind {
            drawRoundRect(color, cornerRadius = CornerRadius(3.dp.toPx()))
        },
    )
}
private fun videoMetadata(video: VideoItem): String = buildString {
    append(video.channel)
    if (video.viewCount >= 0) append(" · ").append(formatViews(video.viewCount))
    publicationLabel(video)?.let { append(" · ").append(it) }
}

fun formatViews(count: Long): String = when {
    count >= 1_000_000 -> tr("ui_4cb9301588ac").format(count / 1_000_000.0)
    count >= 1_000 -> tr("ui_c098c539a6d0").format(count / 1_000.0)
    else -> tr("ui_b450e5116fa7", count)
}

fun formatDuration(seconds: Long): String {
    val safe = seconds.coerceAtLeast(0)
    return if (safe >= 3600) {
        "%d:%02d:%02d".format(safe / 3600, safe / 60 % 60, safe % 60)
    } else {
        "%d:%02d".format(safe / 60, safe % 60)
    }
}
