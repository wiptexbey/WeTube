package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.shape.RoundedCornerShape
import kotlinx.serialization.json.Json
import kotlin.math.abs
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import dev.PLACEHOLDER.app.ui.component.rememberSkeletonPulse
import dev.PLACEHOLDER.app.model.VideoItem
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.PLACEHOLDER.app.LinkedAccountState
import dev.PLACEHOLDER.app.database.PlaylistRecord
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

internal data class MusicShortcut(val id: String, val name: String, val remote: Boolean) {
    val key: String get() = (if (remote) "remote:" else "local:") + id
}
internal fun musicShortcutOptions(local: List<PlaylistRecord>, remote: Map<String, String>): List<MusicShortcut> =
    local.map { MusicShortcut(it.id, it.name, false) } + remote.map { MusicShortcut(it.key, it.value, true) }

@Composable
internal fun MusicListShortcuts(local: List<PlaylistRecord>, account: LinkedAccountState,
    loadLists: () -> Unit, moreLists: () -> Unit,
    readTracks: suspend (MusicShortcut, Int) -> List<VideoItem>,
    play: (List<VideoItem>, Boolean) -> Unit, download: (List<VideoItem>) -> Unit,
    open: (MusicShortcut) -> Unit) {
    val context = LocalContext.current
    val coverWidth = (LocalConfiguration.current.screenWidthDp - 32).coerceIn(160, 290).dp
    val prefs = remember { context.getSharedPreferences("music-shortcuts", 0) }
    val owner = if (account.title != null) account.libraryAccountId ?: "pending" else "local"
    var pins by remember(owner) { mutableStateOf(emptySet<String>()) }
    var order by remember(owner) { mutableStateOf(emptyList<String>()) }
    var loaded by remember(owner) { mutableStateOf(false) }
    var choosing by remember(owner) { mutableStateOf(false) }
    var draft by remember(owner) { mutableStateOf(emptySet<String>()) }
    val scope = rememberCoroutineScope()
    val currentOwner by rememberUpdatedState(owner)
    var covers by remember(owner) { mutableStateOf(account.musicPlaylistCovers.mapKeys { "remote:${it.key}" }) }
    var coverErrors by remember(owner) { mutableStateOf(emptySet<String>()) }
    var busy by remember(owner) { mutableStateOf<String?>(null) }
    var feedback by remember(owner) { mutableStateOf<String?>(null) }
    var downloadRequest by remember(owner) { mutableStateOf<Pair<String, List<VideoItem>>?>(null) }
    fun act(list: MusicShortcut, action: String) {
        if (busy != null) return
        busy = list.key
        feedback = null
        scope.launch {
            try {
                val tracks = readTracks(list, if (action == "download") Int.MAX_VALUE else 200).distinctBy { it.id }.filterNot { it.isLive }
                if (currentOwner != owner) return@launch
                if (tracks.isEmpty()) feedback = tr("ui_2b666b7fbe9f")
                else if (action == "download") downloadRequest = list.name to tracks
                else play(tracks, action == "shuffle")
            } catch (_: kotlinx.coroutines.TimeoutCancellationException) {
                if (currentOwner == owner) feedback = tr("ui_83c94c38c22d")
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) { if (currentOwner == owner) feedback = error.message?.take(160) ?: tr("ui_9290d28fd5a9") }
            finally { busy = null }
        }
    }
    LaunchedEffect(owner) {
        pins = withContext(Dispatchers.IO) { prefs.getStringSet(owner, emptySet()).orEmpty().toSet() }
        order = withContext(Dispatchers.IO) { runCatching {
            Json.decodeFromString<List<String>>(prefs.getString("$owner.order", "[]") ?: "[]")
        }.getOrDefault(emptyList()) }
        loaded = true
    }
    LaunchedEffect(owner, loaded, account.playlistsReady, account.canUseAccount) {
        if (loaded && pins.any { it.startsWith("remote:") } && account.canUseAccount &&
            !account.playlistsReady && !account.playlistsLoading && account.playlistsError == null) loadLists()
    }
    val options = remember(local, account.playlists, owner) {
        musicShortcutOptions(local, if (account.title != null) account.playlists else emptyMap())
    }
    fun persistOrder(next: List<String>) {
        order = next.distinct()
        prefs.edit().putString("$owner.order", Json.encodeToString(order)).apply()
    }
    fun save(next: Set<String>) {
        prefs.edit().putStringSet(owner, next.toSet()).apply(); pins = next.toSet()
        persistOrder((order.filter { it in next } + next).distinct())
    }
    val selected = options.filter { it.key in pins }.sortedBy { order.indexOf(it.key).takeIf { index -> index >= 0 } ?: Int.MAX_VALUE }
    val currentKeys by rememberUpdatedState(selected.map { it.key })
    fun move(key: String, target: Int) { persistOrder(moveMusicShortcut(currentKeys, key, target)) }
    Column {
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("ui_5541b91e3633"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton({
                draft = pins
                choosing = true
                if (account.canUseAccount && !account.playlistsReady && !account.playlistsLoading) loadLists()
            }, enabled = loaded && owner != "pending") { Text(tr("ui_64b2d350ce46")) }
        }
        feedback?.let { Text(dev.PLACEHOLDER.app.common.UiText.source(it), Modifier.padding(horizontal = 20.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.error,
            style = MaterialTheme.typography.bodySmall) }
        if (selected.isEmpty()) {
            Text(if (account.playlistsLoading && pins.isNotEmpty()) tr("ui_5c52ee3fc6f7") else tr("ui_cf53d6531579"),
                Modifier.padding(horizontal = 20.dp, vertical = 8.dp), style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant)
        } else LazyRow(contentPadding = PaddingValues(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            items(selected, key = MusicShortcut::key) { list ->
                LaunchedEffect(owner, list.key, busy) {
                    if (busy == null && list.key !in covers) {
                        try {
                            coverErrors = coverErrors - list.key
                            val first = readTracks(list, 4).take(4)
                            if (currentOwner == owner) covers = covers + (list.key to first)
                        } catch (cancelled: CancellationException) { throw cancelled }
                        catch (_: Exception) { if (currentOwner == owner) coverErrors = coverErrors + list.key }
                    }
                }
                var menu by remember(list.key) { mutableStateOf(false) }
                Card(onClick = { open(list) }, modifier = Modifier.width(coverWidth).animateItem()
                    .pointerInput(list.key, owner) {
                        var travel = 0f
                        detectDragGesturesAfterLongPress(onDragStart = { travel = 0f }, onDrag = { change, delta ->
                            change.consume(); travel += delta.x
                            if (abs(travel) >= 92.dp.toPx()) {
                                val index = currentKeys.indexOf(list.key)
                                val target = index + if (travel > 0) 1 else -1
                                if (target in currentKeys.indices) move(list.key, target)
                                travel = 0f
                            }
                        })
                    }) {
                    Box(Modifier.padding(12.dp).fillMaxWidth().aspectRatio(1f)
                        .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(6.dp))
                        .clip(RoundedCornerShape(6.dp))) {
                        MusicPlaylistCover(covers[list.key].orEmpty(), Modifier.fillMaxSize(),
                            loading = list.key !in covers && list.key !in coverErrors)
                        Box(Modifier.align(Alignment.TopEnd).padding(4.dp)) {
                            IconButton({ menu = true }, Modifier.size(36.dp).background(Color.Black.copy(alpha = 0.35f), CircleShape)) {
                                Icon(WiIcons.More, tr("ui_c3705539f753", list.name), Modifier.size(20.dp), tint = Color.White)
                            }
                            DropdownMenu(menu, { menu = false }) {
                                DropdownMenuItem({ Text(tr("ui_6025c18889fc")) }, { menu = false; act(list, "play") }, enabled = busy == null)
                                DropdownMenuItem({ Text(tr("ui_5bb7aae0a356")) }, { menu = false; act(list, "shuffle") }, enabled = busy == null)
                                DropdownMenuItem({ Text(tr("ui_0fff153ad2a7")) }, { menu = false; act(list, "download") }, enabled = busy == null)
                                DropdownMenuItem({ Text(tr("ui_3b653c60bac9")) }, { menu = false; move(list.key, currentKeys.indexOf(list.key) - 1) }, enabled = currentKeys.indexOf(list.key) > 0)
                                DropdownMenuItem({ Text(tr("ui_28d6dded5305")) }, { menu = false; move(list.key, currentKeys.indexOf(list.key) + 1) }, enabled = currentKeys.indexOf(list.key) < currentKeys.lastIndex)
                                DropdownMenuItem({ Text(tr("ui_9d2e20af9e76")) }, { menu = false; save(pins - list.key) })
                            }
                        }
                        FilledIconButton({ act(list, "play") }, enabled = busy == null,
                            modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp).size(36.dp)) {
                            if (busy == list.key) CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                            else Icon(WiIcons.Play, tr("ui_661d3d099077", list.name), Modifier.size(20.dp))
                        }
                    }
                    Text(list.name, Modifier.padding(start = 12.dp, end = 12.dp, bottom = 12.dp), style = MaterialTheme.typography.titleSmall,
                        maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }
    downloadRequest?.let { (name, tracks) ->
        AlertDialog(onDismissRequest = { downloadRequest = null }, title = { Text(tr("ui_e26cd7235753")) },
            text = { Text(tr("ui_ec0bf3ff59bb", name, tracks.size)) },
            confirmButton = { TextButton({ download(tracks); downloadRequest = null }) { Text(tr("ui_70c79ed9e48f")) } },
            dismissButton = { TextButton({ downloadRequest = null }) { Text(tr("ui_85e2d0874200")) } })
    }
    if (choosing) AlertDialog(onDismissRequest = { choosing = false },
        title = { Text(tr("ui_99e031714fa9")) },
        text = {
            LazyColumn(Modifier.fillMaxWidth().heightIn(max = 380.dp)) {
                if (options.isEmpty() && !account.playlistsLoading) item { Text(tr("ui_ca676c9be673")) }
                items(options, key = MusicShortcut::key) { list ->
                    Row(Modifier.fillMaxWidth().clickable { draft = if (list.key in draft) draft - list.key else draft + list.key },
                        verticalAlignment = Alignment.CenterVertically) {
                        Checkbox(list.key in draft, null)
                        Column(Modifier.weight(1f).padding(vertical = 8.dp)) {
                            Text(list.name, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            Text(if (list.remote) tr("ui_1834add3ee42") else tr("ui_275d98ceca01"), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
                if (account.playlistsLoading || account.playlistsLoadingMore) item { PlaylistSkeleton() }
                account.playlistsError?.let { message -> item { ErrorPanel(message, loadLists) } }
                if (account.playlistsToken != null && !account.playlistsLoadingMore) item { TextButton(moreLists) { Text(tr("ui_e5b991b13053")) } }
            }
        },
        confirmButton = { TextButton({ save(draft); choosing = false }) { Text(tr("ui_b809440772a6")) } },
        dismissButton = { TextButton({ choosing = false }) { Text(tr("ui_85e2d0874200")) } })
}

internal fun musicCoverTiles(videos: List<VideoItem>): List<VideoItem?> = (0..3).map { videos.getOrNull(it) }
internal fun musicPlaybackQueue(videos: List<VideoItem>, shuffle: Boolean): List<VideoItem> {
    val tracks = videos.distinctBy { it.id }.filterNot { it.isLive }
    return (if (shuffle) tracks.shuffled() else tracks).take(200)
}

@Composable
private fun MusicPlaylistCover(videos: List<VideoItem>, modifier: Modifier = Modifier, loading: Boolean = false) {
    val pulse = if (loading) rememberSkeletonPulse() else null
    val tiles = remember(videos) { musicCoverTiles(videos) }
    Column(modifier) {
        repeat(2) { row ->
            Row(Modifier.fillMaxWidth().weight(1f)) {
                repeat(2) { column ->
                    val video = tiles[row * 2 + column]
                    Box(Modifier.weight(1f).fillMaxHeight().background(MaterialTheme.colorScheme.surfaceContainerHigh), contentAlignment = Alignment.Center) {
                        if (pulse != null) SkeletonTile(pulse, Modifier.fillMaxSize().padding(2.dp))
                        else {
                            Icon(WiIcons.Music, null, Modifier.size(26.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f))
                            video?.let { MusicArtwork(it, Modifier.fillMaxSize()) }
                        }
                    }
                }
            }
        }
    }
}

internal fun moveMusicShortcut(order: List<String>, key: String, target: Int): List<String> {
    val index = order.indexOf(key)
    if (index < 0 || target !in order.indices || index == target) return order
    return order.toMutableList().apply { add(target, removeAt(index)) }
}
