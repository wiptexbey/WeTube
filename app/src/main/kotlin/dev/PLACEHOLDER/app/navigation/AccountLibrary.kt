package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.ui.semantics.Role
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.clickable
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.zIndex
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.material.icons.outlined.Shuffle
import dev.PLACEHOLDER.app.AccountCollection
import dev.PLACEHOLDER.app.showLibrarySkeleton
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.ui.component.rememberSkeletonPulse
import dev.PLACEHOLDER.app.ui.component.SkeletonLine

internal fun LazyListScope.accountCollectionItems(
    collection: AccountCollection, row: @Composable (VideoItem) -> Unit, refresh: () -> Unit, more: () -> Unit,
    localCount: Int = 0,
) {
    if (!collection.loaded && collection.error == null && showLibrarySkeleton(collection.loading, collection.videos.size, localCount)) items(6) { AccountVideoSkeleton() }
    collection.error?.let { error -> item { ErrorPanel(error, refresh) } }
    items(collection.videos, key = { "account:${it.id}" }) { row(it) }
    if (collection.loaded && !collection.loading && collection.videos.isEmpty() && collection.token == null && collection.error == null) item { EmptyPanel(tr("ui_35412f4b9a28"), tr("ui_3867b82141b9")) }
    item { PlaylistNextPage(collection.token, collection.loading, collection.error != null, more) }
}

@Composable
internal fun AccountCollectionHeader(title: String) {
    Text(title, Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), style = MaterialTheme.typography.titleMedium)
}

@Composable
internal fun AccountPlaylistScreen(title: String, collection: AccountCollection, row: @Composable (VideoItem) -> Unit,
    play: (Boolean) -> Unit, refresh: () -> Unit, more: () -> Unit) {
    val coverScroll = androidx.compose.foundation.lazy.rememberLazyListState()
    dev.PLACEHOLDER.app.ui.component.PrefetchVideoCovers(collection.videos, coverScroll)
    var manualRefresh by remember { mutableStateOf(false) }
    LaunchedEffect(collection.loading) { if (!collection.loading) manualRefresh = false }
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(isRefreshing = manualRefresh && collection.loading,
        onRefresh = { manualRefresh = true; refresh() }, modifier = Modifier.fillMaxSize()) {
    androidx.compose.runtime.CompositionLocalProvider(dev.PLACEHOLDER.app.ui.component.LocalArtworkScrollState provides coverScroll) {
    LazyColumn(Modifier.fillMaxSize(), state = coverScroll, contentPadding = PaddingValues(bottom = 128.dp)) {
        item {
            Column(Modifier.fillMaxWidth().padding(16.dp)) {
                Text(title, style = MaterialTheme.typography.headlineSmall)
            }
        }
        accountCollectionItems(collection, row, refresh, more)
    }
    }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
internal fun CreatePlaylistSheet(online: Boolean, busy: Boolean, message: String?, dismiss: () -> Unit,
    create: (String, String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var privacy by rememberSaveable { mutableStateOf("PRIVATE") }
    var requested by remember { mutableStateOf(false) }
    val focus = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val colors = MaterialTheme.colorScheme
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    LaunchedEffect(sheetState.currentValue) {
        if (sheetState.currentValue == SheetValue.Expanded) { focus.requestFocus(); keyboard?.show() }
    }
    ModalBottomSheet(onDismissRequest = { if (!busy) dismiss() }, dragHandle = null,
        sheetState = sheetState, containerColor = colors.background,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)) {
        Column(Modifier.fillMaxWidth().heightIn(max = (LocalConfiguration.current.screenHeightDp * 0.9f).dp)
            .imePadding().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.fillMaxWidth().weight(1f, fill = false).verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Surface(shape = RoundedCornerShape(16.dp), color = colors.surfaceContainerHigh) {
                    Icon(Icons.AutoMirrored.Outlined.PlaylistPlay, null, Modifier.padding(12.dp).size(28.dp))
                }
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(tr("ui_a547d722e04b"), style = MaterialTheme.typography.titleLarge)
                    Text(if (online) tr("ui_d36de83b4f31") else tr("ui_2718312e9a77"), style = MaterialTheme.typography.bodySmall,
                        color = colors.onSurfaceVariant)
                }
                IconButton(dismiss, enabled = !busy) { Icon(WiIcons.Close, tr("ui_9e6ecd59558f")) }
            }
            TextField(name, { name = it.take(100) }, Modifier.fillMaxWidth().focusRequester(focus),
                placeholder = { Text(tr("ui_38e996f0ecfa")) }, singleLine = true, enabled = !busy,
                shape = RoundedCornerShape(16.dp),
                colors = TextFieldDefaults.colors(focusedIndicatorColor = Color.Transparent, unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent, focusedContainerColor = colors.surfaceContainer,
                    unfocusedContainerColor = colors.surfaceContainer),
                supportingText = { Text("${name.length}/100", Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.End) })
            if (online) Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(tr("ui_ba48ceb5abd8"), style = MaterialTheme.typography.labelLarge)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    mapOf("PRIVATE" to tr("ui_7db89ca4b8d2"), "UNLISTED" to tr("ui_2a3d75a99663"), "PUBLIC" to tr("ui_6608583de414")).forEach { (value, label) ->
                        WiChoice(privacy == value, { if (!busy) privacy = value }, { Text(dev.PLACEHOLDER.app.common.UiText.source(label)) })
                    }
                }
                Text(when (privacy) {
                    "PUBLIC" -> tr("ui_6b557e63241f")
                    "UNLISTED" -> tr("ui_ea444c82d3d9")
                    else -> tr("ui_84bc8bd64933")
                }, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            if (requested && !busy) message?.let { Text(dev.PLACEHOLDER.app.common.UiText.source(it), style = MaterialTheme.typography.bodySmall, color = colors.error) }
            }
            Button({ requested = true; keyboard?.hide(); create(name.trim(), privacy) },
                Modifier.fillMaxWidth().heightIn(min = 52.dp), shape = RoundedCornerShape(16.dp),
                enabled = name.isNotBlank() && !busy,
                colors = ButtonDefaults.buttonColors(containerColor = colors.onSurface, contentColor = colors.surface)) {
                if (requested && busy) CircularProgressIndicator(Modifier.size(18.dp), strokeWidth = 2.dp)
                Text(if (requested && busy) tr("ui_131f4cbacb1a") else tr("ui_91ef0e5ba376"))
            }
        }
    }
}

@Composable
internal fun PlaylistCatalogRow(title: String, source: String, open: () -> Unit, up: (() -> Unit)?, down: (() -> Unit)?,
    delete: (() -> Unit)?, rename: (() -> Unit)? = null, modifier: Modifier = Modifier,
    unlocked: Boolean = false, top: (() -> Unit)? = null, bottom: (() -> Unit)? = null,
    dragging: Boolean = false, dragOffset: () -> Float = { 0f }, startDrag: () -> Unit = {},
    dragBy: (Float) -> Unit = {}, finishDrag: () -> Unit = {}) {
    var menu by remember { mutableStateOf(false) }
    val startCurrent by rememberUpdatedState(startDrag)
    val dragCurrent by rememberUpdatedState(dragBy)
    val finishCurrent by rememberUpdatedState(finishDrag)
    val releasedOffset = remember { Animatable(0f) }
    val lastOffset = remember { floatArrayOf(0f) }
    LaunchedEffect(dragging) {
        if (!dragging && lastOffset[0] != 0f) {
            releasedOffset.snapTo(lastOffset[0])
            releasedOffset.animateTo(0f, tween(160, easing = FastOutSlowInEasing))
            lastOffset[0] = 0f
        }
    }
    val dragScale by animateFloatAsState(if (dragging) 1.02f else 1f,
        tween(120, easing = FastOutSlowInEasing), label = "playlist lift")
    val colors = MaterialTheme.colorScheme
    Surface(modifier.zIndex(if (dragging) 1f else 0f).fillMaxWidth()
        .graphicsLayer {
            scaleX = dragScale; scaleY = dragScale
            translationY = if (dragging) dragOffset().also { lastOffset[0] = it } else releasedOffset.value
        }
        .padding(horizontal = 12.dp, vertical = 4.dp), shape = RoundedCornerShape(18.dp),
        color = colors.surfaceContainerLow) {
        Row(Modifier.fillMaxWidth().clickable(enabled = !unlocked, onClick = open)
            .pointerInput(unlocked) {
                if (!unlocked) return@pointerInput
                detectDragGestures(onDragStart = { startCurrent() }, onDragEnd = { finishCurrent() },
                    onDragCancel = { finishCurrent() }, onDrag = { change, amount ->
                        change.consume(); dragCurrent(amount.y)
                    })
            }.padding(start = 12.dp, top = 8.dp, bottom = 8.dp),
            verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).background(colors.surfaceContainerHigh), contentAlignment = Alignment.Center) {
                Icon(Icons.AutoMirrored.Outlined.PlaylistPlay, null, Modifier.size(28.dp))
            }
            Column(Modifier.weight(1f).padding(horizontal = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(title, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                Text(source, style = MaterialTheme.typography.bodySmall, color = colors.onSurfaceVariant)
            }
            if (unlocked) Box(Modifier.size(40.dp), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.DragHandle, null, tint = colors.onSurfaceVariant)
            }
            Box {
                IconButton({ menu = true }) { Icon(WiIcons.More, tr("ui_2ce5d0a4a2be", title)) }
                DropdownMenu(menu, { menu = false }) {
                    if (unlocked) {
                    DropdownMenuItem(text = { Text(tr("ui_59e47510761c")) }, leadingIcon = { Icon(Icons.Outlined.ArrowUpward, null) },
                        enabled = up != null, onClick = { menu = false; up?.invoke() })
                    DropdownMenuItem(text = { Text(tr("ui_93776f6d308e")) }, leadingIcon = { Icon(Icons.Outlined.ArrowDownward, null) },
                        enabled = down != null, onClick = { menu = false; down?.invoke() })
                    DropdownMenuItem(text = { Text(tr("ui_983b3ac51993")) }, enabled = top != null, onClick = { menu = false; top?.invoke() })
                    DropdownMenuItem(text = { Text(tr("ui_aa11cd35a374")) }, enabled = bottom != null, onClick = { menu = false; bottom?.invoke() })
                    }
                    if (rename != null) DropdownMenuItem(text = { Text(tr("ui_b1e46a03d9db")) }, onClick = { menu = false; rename() })
                    DropdownMenuItem(text = { Text(tr("ui_cc17b507a590")) }, leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null) },
                        enabled = delete != null, onClick = { menu = false; delete?.invoke() })
                }
            }
        }
    }
}

@Composable
internal fun PlaylistSkeleton() {
    val pulse = rememberSkeletonPulse()
    Row(Modifier.fillMaxWidth().heightIn(min = 72.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically) {
        SkeletonTile(pulse, Modifier.size(40.dp))
        Column(Modifier.weight(1f).padding(start = 16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonLine(pulse, Modifier.fillMaxWidth(0.78f))
            SkeletonLine(pulse, Modifier.fillMaxWidth(0.42f))
        }
    }
}

@Composable
private fun AccountVideoSkeleton() {
    val pulse = rememberSkeletonPulse()
    Row(Modifier.fillMaxWidth().padding(start = 12.dp, end = 12.dp, bottom = 14.dp),
        verticalAlignment = androidx.compose.ui.Alignment.Top) {
        SkeletonTile(pulse, Modifier.width(148.dp).aspectRatio(16f / 9f))
        Column(Modifier.weight(1f).padding(start = 10.dp, top = 4.dp, end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)) {
            SkeletonLine(pulse, Modifier.fillMaxWidth())
            SkeletonLine(pulse, Modifier.fillMaxWidth(0.82f))
            Spacer(Modifier.height(2.dp))
            SkeletonLine(pulse, Modifier.fillMaxWidth(0.52f))
        }
        SkeletonTile(pulse, Modifier.padding(top = 4.dp).width(4.dp).height(18.dp))
    }
}

@Composable
internal fun SkeletonTile(pulse: State<Float>, modifier: Modifier) {
    val color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.075f)
    Box(modifier.drawBehind {
        drawRoundRect(color.copy(alpha = color.alpha * pulse.value), cornerRadius = CornerRadius(8.dp.toPx()))
    })
}

@Composable
internal fun PlaylistToolbar(create: () -> Unit, unlocked: Boolean, toggle: () -> Unit, creating: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(tr("ui_26a411b0b5a8"), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
        WiActionIcon(Icons.Outlined.Add, tr("ui_ced0a0713fc7"), create, selected = creating)
        WiActionIcon(if (unlocked) Icons.Outlined.LockOpen else Icons.Outlined.Lock,
            if (unlocked) tr("ui_bad5683602eb") else tr("ui_70efc26144cd"), toggle, selected = unlocked)
    }
}

@Composable
internal fun PlaylistNextPage(token: String?, loading: Boolean, failed: Boolean, more: () -> Unit) {
    if (token != null && !failed) {
        Spacer(Modifier.height(1.dp))
        if (!loading) LaunchedEffect(token) { more() }
    }
}
