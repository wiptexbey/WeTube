package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import android.content.Intent
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.PlaylistAdd
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.unit.dp
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.innertube.VideoAddress
import dev.PLACEHOLDER.app.ui.component.SkeletonLine
import dev.PLACEHOLDER.app.ui.component.VideoSkeleton
import dev.PLACEHOLDER.app.ui.component.VideoCard
import androidx.compose.foundation.lazy.items
import kotlinx.coroutines.delay

@Composable
internal fun PlayerLoading(
    preview: VideoItem?,
    back: () -> Unit,
    onLike: (VideoItem) -> Unit,
    onComments: (VideoItem) -> Unit,
    saved: Boolean,
    showDownload: Boolean,
    onSave: (VideoItem) -> Unit,
    onDownload: (VideoItem) -> Unit,
    onAddToPlaylist: (VideoItem) -> Unit,
    onSearchChannel: (String) -> Unit,
    onOpenChannel: (String) -> Unit,
    playbackFailure: (@Composable () -> Unit)? = null,
    relatedVideos: List<VideoItem> = emptyList(),
    onOpenVideo: (VideoItem) -> Unit = {},
) {
    WatchLayout(expanded = false, modifier = Modifier.playerSwipeDown(true, action = back)) { surfaceModifier, _ ->
        Box(
            surfaceModifier.background(Color.Black)
                .semantics { contentDescription = if (playbackFailure == null) tr("ui_1eaf77de68d5") else tr("ui_609c4f5916f2") },
        ) {
            if (playbackFailure == null) PlaybackWaiting(true, Modifier.align(Alignment.Center)) else playbackFailure()
            IconButton(back, Modifier.align(Alignment.TopStart)) {
                Icon(WiIcons.Back, tr("ui_4928cfc92f64"), tint = Color.White)
            }
        }
        LazyColumn(Modifier.fillMaxWidth().weight(1f)) {
            item(key = "details", contentType = "details") {
                if (preview != null) {
                    VideoDetails(
                        video = preview,
                        plan = null,
                        offline = !showDownload,
                        saved = saved,
                        onSave = { onSave(preview) },
                        onSearchChannel = onSearchChannel,
                        onOpenChannel = onOpenChannel,
                        onDownload = onDownload,
                        onAddToPlaylist = onAddToPlaylist,
                        onLike = onLike,
                        onComments = onComments,
                        onSeek = {},
                    )
                } else {
                    Column(
                        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        val steady = remember { mutableStateOf(1f) }
                        if (playbackFailure == null) {
                            SkeletonLine(steady, Modifier.fillMaxWidth(0.72f))
                            SkeletonLine(steady, Modifier.fillMaxWidth(0.35f))
                        } else Text(tr("ui_c256282421e0"), style = MaterialTheme.typography.bodyMedium)
                        VideoActions(
                            null, saved, showDownload, onLike, onComments, onSave, onDownload,
                            onAddToPlaylist,
                        )
                    }
                }
            }
            item(key = "upcoming-heading", contentType = "heading") { UpcomingHeading() }
            if (playbackFailure == null) items(2, key = { "upcoming-skeleton:$it" }, contentType = { "skeleton" }) {
                VideoSkeleton(Modifier.padding(horizontal = 16.dp))
            } else items(relatedVideos.distinctBy { it.id }.take(12), key = { "next:${it.id}" }) { next ->
                VideoCard(next, { onOpenVideo(next) }, onSave = { onSave(next) }, isSaved = false)
            }
        }
    }
}

@Composable
internal fun VideoActions(
    video: VideoItem?,
    saved: Boolean,
    showDownload: Boolean,
    onLike: (VideoItem) -> Unit,
    onComments: (VideoItem) -> Unit,
    onSave: (VideoItem) -> Unit,
    onDownload: (VideoItem) -> Unit,
    onAddToPlaylist: (VideoItem) -> Unit,
    sharePositionMs: (() -> Long)? = null,
) {
    val context = LocalContext.current
    var moreActions by remember(video?.id) { mutableStateOf(false) }
    var sharing by remember(video?.id) { mutableStateOf(false) }
    val focus = androidx.compose.ui.platform.LocalFocusManager.current
    val keyboard = androidx.compose.ui.platform.LocalSoftwareKeyboardController.current
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) { sharing = false }
    val enabled = video != null
    fun shareLink(url: String) {
        focus.clearFocus()
        keyboard?.hide()
        sharing = true
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, url)
            putExtra(Intent.EXTRA_SUBJECT, video?.title)
        }
        context.openExternalSafely(Intent.createChooser(intent, tr("ui_47fccf299d4a")))
    }
    val share: () -> Unit = { video?.let { shareLink(it.url) } }
    val buttons = LocalButtonAppearance.current.buttons(ButtonGroup.VIDEO)
    val pinMore = buttons.lastOrNull() == "more"
    val more: @Composable () -> Unit = {
        Box {
            IconButton({ moreActions = true }, enabled = enabled) {
                Icon(WiIcons.More, tr("ui_b89fb00c97cc"))
            }
            if (video != null) {
                DropdownMenu(moreActions, { moreActions = false }) {
                    DropdownMenuItem(
                        text = { Text(tr("ui_474eee76d12b")) },
                        leadingIcon = { Icon(WiIcons.Share, null) },
                        onClick = {
                            moreActions = false
                            share()
                        },
                    )
                    if (sharePositionMs != null) {
                        DropdownMenuItem(
                            text = { Text(tr("ui_bd445aecb246")) },
                            leadingIcon = { Icon(WiIcons.Share, null) },
                            onClick = {
                                moreActions = false
                                val id = VideoAddress.id(video.url)
                                if (id != null) shareLink(VideoAddress.atTime(id, sharePositionMs() / 1_000))
                            },
                        )
                    }
                    DropdownMenuItem(
                        text = { Text(tr("ui_b366ba147cb6")) },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.PlaylistAdd, null) },
                        onClick = {
                            moreActions = false
                            onAddToPlaylist(video)
                        },
                    )
                }
            }
        }
    }
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Row(
            Modifier.weight(1f).horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val scrollingButtons = if (pinMore) buttons.dropLast(1) else buttons
            scrollingButtons.forEach { button ->
                when (button) {
                    "like" -> {
                        val liked = localVideoLiked(video?.id)
                        VideoActionButton(if (liked) WiIcons.Liked else WiIcons.Like, if (liked) tr("ui_173dda8fd93c") else tr("ui_bb82d181902e"), enabled, liked) { video?.let(onLike) }
                    }
                    "share" -> VideoActionButton(WiIcons.Share, tr("ui_474eee76d12b"), enabled, selected = sharing, onClick = share)
                    "download" -> if (video?.isLive != true) {
                        VideoDownloadButton(video, enabled, onDownload)
                    }
                    "save" -> VideoActionButton(
                        if (saved) WiIcons.Saved else WiIcons.Bookmark,
                        if (saved) tr("ui_d3d6944512d5") else tr("ui_b809440772a6"),
                        enabled,
                        selected = saved,
                    ) { video?.let(onSave) }
                    "more" -> more()
                }
            }
        }
        if (pinMore) more()
    }
    Surface(
        onClick = { video?.let(onComments) },
        enabled = enabled,
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = MaterialTheme.shapes.medium,
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(WiIcons.Comment, null, Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text(tr("ui_d4c0de2d9200"), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
internal fun VideoActionButton(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    selected: Boolean = false,
    contentColor: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    val pulse = remember { androidx.compose.animation.core.Animatable(1f) }
    var previousSelected by remember { mutableStateOf(selected) }
    LaunchedEffect(selected) {
        if (selected && !previousSelected) {
            pulse.animateTo(1.10f, tween(80))
            pulse.animateTo(1f, tween(140))
        } else pulse.snapTo(1f)
        previousSelected = selected
    }
    val (selection, selectionText) = highlightColors()
    val container by androidx.compose.animation.animateColorAsState(
        if (selected) selection else MaterialTheme.colorScheme.surfaceContainer,
        tween(80), label = "action selection")
    val foreground by androidx.compose.animation.animateColorAsState(
        if (selected) selectionText else contentColor,
        tween(80), label = "action foreground")
    val interaction = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val pressScale by androidx.compose.animation.core.animateFloatAsState(if (pressed) 0.94f else 1f,
        tween(100), label = "action press")
    FilledTonalIconButton(
        onClick = onClick,
        interactionSource = interaction,
        enabled = enabled,
        modifier = Modifier.size(44.dp).graphicsLayer { scaleX = pressScale; scaleY = pressScale }.semantics { this.selected = selected },
        shape = MaterialTheme.shapes.small,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = container,
            contentColor = foreground,
        ),
    ) {
        Icon(icon, label, Modifier.size(21.dp).graphicsLayer { scaleX = pulse.value; scaleY = pulse.value })
    }
}

@Composable
internal fun UpcomingHeading() {
    HorizontalDivider()
    SectionTitle(tr("ui_ab50de14a03e"))
}

@Composable
internal fun PlaybackWaiting(waiting: Boolean, modifier: Modifier = Modifier) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(waiting) {
        if (waiting) delay(180)
        visible = waiting
    }
    PlayerFade(visible, modifier) {
        CircularProgressIndicator(Modifier.size(24.dp), color = Color.White, strokeWidth = 2.dp)
    }
}

@Composable
internal fun PlayerFade(
    visible: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    AnimatedVisibility(visible, modifier, enter = fadeIn(tween(120)), exit = fadeOut(tween(160))) {
        content()
    }
}
