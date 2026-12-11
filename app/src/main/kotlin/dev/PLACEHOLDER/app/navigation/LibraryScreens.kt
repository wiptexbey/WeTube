package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import coil3.compose.AsyncImage
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import dev.PLACEHOLDER.app.HubState
import dev.PLACEHOLDER.app.LinkedAccountState
import dev.PLACEHOLDER.app.AccountCollection
import dev.PLACEHOLDER.app.showLibrarySkeleton
import androidx.compose.runtime.LaunchedEffect
import dev.PLACEHOLDER.app.database.DownloadRecord
import dev.PLACEHOLDER.app.database.FollowRecord
import dev.PLACEHOLDER.app.database.LocalNotificationRecord
import dev.PLACEHOLDER.app.database.PlaylistRecord
import dev.PLACEHOLDER.app.model.MP3_DOWNLOAD
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.ui.component.VideoSkeleton
import kotlin.math.roundToInt

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun SubscriptionsFeed(
    follows: List<FollowRecord>,
    state: HubState,
    onChannel: (String) -> Unit,
    onRefresh: () -> Unit,
    card: @Composable (VideoItem) -> Unit,
    accountError: String?,
    accountLoading: Boolean,
    loadAvatar: (String) -> Unit,
    accountAvatars: Map<String, String>,
) {
    val channelSeed = subscriptionChannelSessionSeed
    val channelOrder = remember(follows, channelSeed) { follows.sortedBy { (it.channelUrl + channelSeed).hashCode() } }
    var showChannels by rememberSaveable { mutableStateOf(false) }
    val avatars = remember(state.subscriptionVideos, state.subscriptionAvatars, accountAvatars) {
        accountAvatars.mapKeys { "https://www.youtube.com/channel/${it.key}" } +
            state.subscriptionVideos.filter { it.channelUrl != null && it.channelAvatarUrl != null }
                .associate { it.channelUrl to it.channelAvatarUrl } + state.subscriptionAvatars
    }
    val avatarContext = androidx.compose.ui.platform.LocalContext.current
    val warmAvatars = remember(follows, avatars) { channelOrder.take(8).mapNotNull { avatars[it.channelUrl] }.distinct() }
    androidx.compose.runtime.DisposableEffect(warmAvatars, avatarContext) {
        val requests = warmAvatars.map { url ->
            avatarContext.avatarImageLoader().enqueue(coil3.request.ImageRequest.Builder(avatarContext)
                .data(url).memoryCacheKey(url).size(192, 192).build())
        }
        onDispose { requests.forEach { it.dispose() } }
    }
    val scroll = androidx.compose.foundation.lazy.rememberLazyListState()
    dev.PLACEHOLDER.app.ui.component.PrefetchVideoCovers(state.subscriptionVideos, scroll)
    val loading = "subscriptions" in state.loading
    var manualRefresh by remember { mutableStateOf(false) }
    LaunchedEffect(loading) { if (!loading) manualRefresh = false }
    val refresh = { manualRefresh = true; onRefresh() }
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = manualRefresh && loading && state.subscriptionRefreshPending, onRefresh = refresh, modifier = Modifier.fillMaxSize()) {
        androidx.compose.runtime.CompositionLocalProvider(dev.PLACEHOLDER.app.ui.component.LocalArtworkScrollState provides scroll) {
        LazyColumn(Modifier.fillMaxSize(), state = scroll, contentPadding = PaddingValues(bottom = 128.dp)) {
            if (follows.isNotEmpty()) item(key = "channels") {
                Surface(Modifier.padding(horizontal = 12.dp, vertical = 8.dp).fillMaxWidth(),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow) {
                    androidx.compose.foundation.layout.Column {
                        Row(Modifier.fillMaxWidth().clickable { showChannels = true }.padding(horizontal = 16.dp, vertical = 14.dp), verticalAlignment = Alignment.CenterVertically) {
                            Text(tr("ui_36b86b9a93f3"), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                            Text("${follows.size}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        LazyRow(contentPadding = PaddingValues(start = 12.dp, end = 12.dp, bottom = 12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(channelOrder, key = { it.channelUrl }) { channel ->
                                androidx.compose.foundation.layout.Column(
                                    Modifier.width(72.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
                                        .clickable { onChannel(channel.channelUrl) }.padding(vertical = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    SubscriptionAvatar(channel, avatars[channel.channelUrl], loadAvatar, Modifier.size(52.dp))
                                    Text(channel.name, style = MaterialTheme.typography.labelSmall,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                                        maxLines = 2, minLines = 2, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }
            item(key = "heading") {
                Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Text(tr("ui_ddc7a2260e85"), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)

                }
            }
            val loadError = accountError ?: state.errors["subscriptions"]
            if (loadError != null) item {
                FeedLoadNotice(loadError, state.subscriptionVideos.isNotEmpty() || follows.isNotEmpty(), refresh)
            }
            if (follows.isEmpty() && !accountLoading && accountError == null) item {
                EmptyPanel(tr("ui_56d0ec1f40fc"), tr("ui_de9a2833c1d2"))
            }
            if (state.subscriptionVideos.isEmpty() && (accountLoading || loading)) items(2) { VideoSkeleton() }
            items(state.subscriptionVideos, key = { it.id }) { card(it) }
        }
        }
    }
    if (showChannels) SubscriptionChannelsScreen(follows, avatars, loadAvatar,
        { showChannels = false }, { showChannels = false; onChannel(it) })

}

@Composable
private fun SubscriptionAvatar(channel: FollowRecord, avatar: String?, loadAvatar: (String) -> Unit, modifier: Modifier) {
    LaunchedEffect(channel.channelUrl, avatar) { if (avatar.isNullOrBlank()) loadAvatar(channel.channelUrl) }
    AccountAvatar(channel.name, avatar, modifier)
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
internal fun LibraryFeed(
    history: List<VideoItem>,
    saved: List<VideoItem>,
    lists: List<PlaylistRecord>,
    downloads: List<DownloadRecord>,
    downloadTitles: Map<String, String>,
    onList: (PlaylistRecord) -> Unit,
    onCreate: () -> Unit,
    onRename: (PlaylistRecord) -> Unit,
    onDelete: (PlaylistRecord) -> Unit,
    onClearHistory: () -> Unit,
    onDownloadPlay: (String) -> Unit,
    onDownloadPause: (String) -> Unit,
    onDownloadResume: (String) -> Unit,
    onDownloadRemove: (String) -> Unit,
    row: @Composable (VideoItem) -> Unit,
    onAccount: () -> Unit,
    initialTab: Int,
    liked: List<VideoItem>,
    onDownloadExport: (String, Uri) -> Unit,
    onDownloadCaptions: (String) -> Unit,
    account: LinkedAccountState,
    refreshAccount: () -> Unit,
    loadCollection: (String, Boolean, Boolean) -> Unit,
    loadAccountLists: () -> Unit,
    moreAccountLists: () -> Unit,
    openAccountList: (String) -> Unit,
    playlistOrders: Map<String, List<String>>,
    movePlaylist: (String, List<String>, String, Int) -> Unit,
    deleteAccountPlaylist: (String) -> Unit,
    savePlaylistOrder: (String, List<String>) -> Unit,
    creatingPlaylist: Boolean = false,
    tabRequestKey: Int = 0,
    analysis: androidx.compose.foundation.lazy.LazyListScope.() -> Unit = {},
    onAnalysisScrolling: (Boolean) -> Unit = {},
    downloadMetadata: Map<String, VideoItem> = emptyMap(),
    onDownloadAvatar: (VideoItem) -> Unit = {},
) {
    var tab by rememberSaveable { mutableIntStateOf(initialTab) }
    LaunchedEffect(initialTab, tabRequestKey) { if (tabRequestKey > 0) tab = initialTab }
    var sortingUnlocked by rememberSaveable { mutableStateOf(false) }
    var draftOrders by remember { mutableStateOf(emptyMap<String, List<String>>()) }
    val libraryScroll = rememberLazyListState()
    val reportAnalysisScroll by rememberUpdatedState(onAnalysisScrolling)
    LaunchedEffect(libraryScroll) {
        androidx.compose.runtime.snapshotFlow { tab == 5 && libraryScroll.isScrollInProgress }
            .collect { reportAnalysisScroll(it) }
    }
    val online = account.title != null && account.nativeSession
    val covers = when (tab) {
        0 -> (history + if (online) account.history.orEmpty() else emptyList()).distinctBy { it.id }
        1 -> (if (online) account.collections["WL"]?.videos.orEmpty() else emptyList()) + saved
        4 -> (if (online) account.collections["LL"]?.videos.orEmpty() else emptyList()) + liked
        else -> emptyList()
    }
    dev.PLACEHOLDER.app.ui.component.PrefetchVideoCovers(covers, libraryScroll)
    val accountIds = dev.PLACEHOLDER.app.data.library.orderedPlaylistIds(account.playlists.keys.toList(), (draftOrders[account.libraryAccountId] ?: playlistOrders[account.libraryAccountId]).orEmpty())
    val localById = lists.filterNot { it.id == "local-favorites" }.associateBy { it.id }
    val localIds = dev.PLACEHOLDER.app.data.library.orderedPlaylistIds(localById.keys.toList(), (draftOrders["local"] ?: playlistOrders["local"]).orEmpty())
    LaunchedEffect(playlistOrders, sortingUnlocked) {
        if (!sortingUnlocked) draftOrders = draftOrders.filter { (owner, ids) -> playlistOrders[owner] != ids }
    }
    val saveCurrent by rememberUpdatedState(savePlaylistOrder)
    val drag = remember(libraryScroll) { PlaylistDragState(libraryScroll,
        ids = { owner -> draftOrders[owner].orEmpty() },
        change = { owner, ids -> draftOrders = draftOrders + (owner to ids) },
        save = { owner, ids -> saveCurrent(owner, ids) }) }
    fun lockOrder() {
        drag.finish()
        draftOrders.forEach { (owner, ids) -> savePlaylistOrder(owner, ids) }
        sortingUnlocked = false
    }
    fun toggleOrder() {
        if (sortingUnlocked) lockOrder() else {
            draftOrders = mapOf("local" to localIds) + (account.libraryAccountId?.let { mapOf(it to accountIds) } ?: emptyMap())
            sortingUnlocked = true
        }
    }
    fun moveInEditor(owner: String, available: List<String>, id: String, direction: Int) {
        if (sortingUnlocked) {
            val moved = dev.PLACEHOLDER.app.data.library.movePlaylistId(available, emptyList(), id, direction)
            draftOrders = draftOrders + (owner to moved)
            savePlaylistOrder(owner, moved)
        } else movePlaylist(owner, available, id, direction)
    }
    val density = LocalDensity.current
    LaunchedEffect(drag.key) { if (drag.key != null) with(density) { drag.autoScroll(64.dp.toPx(), 600.dp.toPx()) } }
    LaunchedEffect(tab) { if (tab != 2 && sortingUnlocked) lockOrder() }
    var deletingAccountList by rememberSaveable { mutableStateOf<String?>(null) }
    deletingAccountList?.let { id ->
        ActionConfirmationSheet(tr("ui_563766b8deed"), tr("ui_ec8837b81a1e", account.playlists[id].orEmpty()),
            dismiss = { deletingAccountList = null }, confirm = { deletingAccountList = null; deleteAccountPlaylist(id) },
            confirmLabel = tr("ui_cc17b507a590"), enabled = !account.busy)
    }
    LaunchedEffect(tab, account.sessionVersion, account.canUseAccount, account.busy) {
        if (!online || !account.canUseAccount) return@LaunchedEffect
        when (tab) {
            1 -> loadCollection("WL", false, false)
            4 -> loadCollection("LL", false, false)
            2 -> if (!account.playlistsLoading && !account.playlistsReady && account.playlistsError == null) loadAccountLists()
        }
    }
    var downloadMenuId by rememberSaveable { mutableStateOf<String?>(null) }
    var exportId by rememberSaveable { mutableStateOf<String?>(null) }
    var removeId by rememberSaveable { mutableStateOf<String?>(null) }
    fun finishExport(uri: Uri?) {
        val id = exportId
        exportId = null
        if (id != null && uri != null) onDownloadExport(id, uri)
    }
    val export = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("video/mp4")) {
        finishExport(it)
    }
    val exportAudio = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("audio/mpeg"),
    ) { finishExport(it) }
    val refreshing = online && when (tab) {
        0 -> account.historyLoading
        1 -> account.collections["WL"]?.loading == true
        2 -> account.playlistsLoading
        4 -> account.collections["LL"]?.loading == true
        else -> false
    }
    var manualRefresh by remember { mutableStateOf(false) }
    LaunchedEffect(refreshing) { if (!refreshing) manualRefresh = false }
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(isRefreshing = manualRefresh && refreshing, onRefresh = {
        manualRefresh = online
        if (online) when (tab) {
            0 -> refreshAccount()
            1 -> loadCollection("WL", true, false)
            2 -> loadAccountLists()
            4 -> loadCollection("LL", true, false)
        }
    }, modifier = Modifier.fillMaxSize()) {
    androidx.compose.runtime.CompositionLocalProvider(dev.PLACEHOLDER.app.ui.component.LocalArtworkScrollState provides libraryScroll) {
    LazyColumn(Modifier.fillMaxSize(), state = libraryScroll, contentPadding = PaddingValues(bottom = 128.dp)) {
        if (initialTab != 3) {
            item {
                Row(
                    Modifier.fillMaxWidth().clickable(onClick = onAccount).padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AccountAvatar(account.title, account.avatarUrl, Modifier.size(48.dp))
                    Column(Modifier.padding(start = 12.dp)) {
                        Text(
                            account.title ?: tr("ui_befba6c4540a"),
                            style = MaterialTheme.typography.headlineSmall,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(tr("ui_5ff617134fd3"), style = MaterialTheme.typography.bodySmall)
                    }
                }
                SlidingCategoryTabs(listOf(tr("ui_be3bbb54e5af"), tr("ui_f1ec7829e8e8"), tr("ui_b03c096b09bd"), tr("ui_aedef1a1961a"), tr("ui_d3287ad9dafe"), androidx.compose.ui.res.stringResource(dev.PLACEHOLDER.app.R.string.watch_analysis)), tab, { tab = it })
            }
        }
        when (tab) {
            5 -> analysis()
            4 -> {
                if (online) {
                    item { AccountCollectionHeader(tr("ui_8e10a122ad8c")) }
                    accountCollectionItems(account.collections["LL"] ?: AccountCollection(), row,
                        { loadCollection("LL", true, false) }, { loadCollection("LL", false, true) }, localCount = liked.size)
                    if (liked.isNotEmpty()) item { SectionTitle(tr("ui_6f3175c37074")) }
                }
                items(liked, key = { it.id }) { row(it) }
                if (liked.isEmpty() && !online) item {
                    EmptyPanel(tr("ui_4c817a6ad88a"), tr("ui_5d5a27043d90"))
                }
            }
            0 -> {
                if (account.title != null && account.nativeSession) {
                    item {
                        SectionTitle(tr("ui_3542142f887c"))
                        account.watchSyncError?.let { Text(dev.PLACEHOLDER.app.common.UiText.source(it), Modifier.padding(horizontal = 16.dp), style = MaterialTheme.typography.bodySmall) }
                        account.historyError?.let { ErrorPanel(it, refreshAccount) }
                        if (account.historyError == null && showLibrarySkeleton(account.historyLoading, account.history.orEmpty().size, history.size)) VideoSkeleton()
                    }
                    items((history + account.history.orEmpty()).distinctBy { it.id }, key = { "youtube:${it.id}" }) { row(it) }
                }
                if (history.isNotEmpty()) {
                    item {
                        TextButton(onClearHistory, Modifier.padding(horizontal = 8.dp)) {
                            Text(if (account.nativeSession) tr("ui_d85413d9f380") else tr("ui_8f61bb187601"))
                        }
                    }
                }
                if (account.title == null || !account.nativeSession) items(history, key = { it.id }) { row(it) }
                if (history.isEmpty() && account.history.isNullOrEmpty() &&
                    (!online || (account.history != null && !account.historyLoading && account.historyError == null))) {
                    item {
                        EmptyPanel(tr("ui_6860c784ad43"), tr("ui_3e565469ded1"))
                    }
                }
            }

            1 -> {
                item { Text(tr("ui_fa59e8d4f6e2"), Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                if (online) {
                    item { AccountCollectionHeader(tr("ui_f0946e47ce91")) }
                    accountCollectionItems(account.collections["WL"] ?: AccountCollection(), row,
                        { loadCollection("WL", true, false) }, { loadCollection("WL", false, true) }, localCount = saved.size)
                    if (saved.isNotEmpty()) item { SectionTitle(tr("ui_46c926c42d1d")) }
                }
                items(saved, key = { it.id }) { row(it) }
                if (saved.isEmpty() && !online) {
                    item {
                        EmptyPanel(
                            tr("ui_9227194cdc35"),
                            tr("ui_291128c1c584"),
                        )
                    }
                }
            }

            2 -> {
                item {
                    PlaylistToolbar({ if (sortingUnlocked) lockOrder(); onCreate() }, sortingUnlocked, ::toggleOrder, creatingPlaylist)
                }
                if (online) {
                    item {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp)) {
                            Text(tr("ui_6faf8f845a08"), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
                        }
                        account.playlistsError?.let { ErrorPanel(it, loadAccountLists) }

                    }
                    if (!account.playlistsReady && account.playlistsLoading && account.playlists.isEmpty() && account.playlistsError == null) items(7) { PlaylistSkeleton() }
                    items(accountIds, key = { "account-list:$it" }) { id ->
                        val index = accountIds.indexOf(id)
                        val scope = account.libraryAccountId
                        PlaylistCatalogRow(account.playlists.getValue(id), "YouTube", { openAccountList(id) },
                            up = if (index > 0 && scope != null) ({ moveInEditor(scope, accountIds, id, -1) }) else null,
                            down = if (index < accountIds.lastIndex && scope != null) ({ moveInEditor(scope, accountIds, id, 1) }) else null,
                            top = if (index > 0 && scope != null) ({ moveInEditor(scope, accountIds, id, -index) }) else null,
                            bottom = if (index < accountIds.lastIndex && scope != null) ({ moveInEditor(scope, accountIds, id, accountIds.lastIndex - index) }) else null,
                            delete = if (id.startsWith("PL") && !account.busy) ({ deletingAccountList = id }) else null,
                            modifier = Modifier.animateItem(placementSpec = if (drag.key == "account-list:$id") null else tween(180, easing = FastOutSlowInEasing)),
                            unlocked = sortingUnlocked && scope != null, dragging = drag.key == "account-list:$id",
                            dragOffset = { drag.translation }, startDrag = { scope?.let { drag.start("account-list:$id", it) } },
                            dragBy = drag::drag, finishDrag = drag::finish)
                    }
                    item { PlaylistNextPage(account.playlistsToken, account.playlistsLoading, account.playlistsError != null, moreAccountLists) }
                    if (lists.isNotEmpty()) item { SectionTitle(tr("ui_8653814c92a2")) }
                }
                items(localIds, key = { "local-list:$it" }) { id ->
                    val playlist = localById.getValue(id)
                    val index = localIds.indexOf(id)
                    PlaylistCatalogRow(playlist.name, tr("ui_ee5b318477ce"), { onList(playlist) },
                        up = if (index > 0) ({ moveInEditor("local", localIds, id, -1) }) else null,
                        down = if (index < localIds.lastIndex) ({ moveInEditor("local", localIds, id, 1) }) else null,
                        top = if (index > 0) ({ moveInEditor("local", localIds, id, -index) }) else null,
                        bottom = if (index < localIds.lastIndex) ({ moveInEditor("local", localIds, id, localIds.lastIndex - index) }) else null,
                        delete = { onDelete(playlist) }, rename = { onRename(playlist) }, modifier = Modifier.animateItem(placementSpec = if (drag.key == "local-list:$id") null else tween(180, easing = FastOutSlowInEasing)),
                        unlocked = sortingUnlocked, dragging = drag.key == "local-list:$id",
                        dragOffset = { drag.translation }, startDrag = { drag.start("local-list:$id", "local") },
                        dragBy = drag::drag, finishDrag = drag::finish)
                }

            }

            3 -> {
                if (downloads.isEmpty()) item { EmptyPanel(tr("ui_46ba9f8ecad9"), tr("ui_d1ce5b0dd71b")) }
                items(downloads, key = { it.videoId }) { download ->
                    val title = downloadTitles[download.videoId] ?: tr("ui_bc17c1f0179a")
                    Row(Modifier.fillMaxWidth().clickable {
                        if (download.state == "COMPLETE") onDownloadPlay(download.videoId) else downloadMenuId = download.videoId
                    }.padding(start = 16.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        val id = download.videoId.substringBefore(':')
                        if (id.matches(Regex("[A-Za-z0-9_-]{11}"))) AsyncImage(
                            "https://i.ytimg.com/vi/$id/hqdefault.jpg", null,
                            placeholder = androidx.compose.ui.graphics.vector.rememberVectorPainter(WiIcons.Download),
                            error = androidx.compose.ui.graphics.vector.rememberVectorPainter(WiIcons.Download),
                            modifier = Modifier.width(136.dp).height(78.dp).clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp)),
                            contentScale = ContentScale.Crop)
                        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
                            Text(title, maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.titleSmall)
                            downloadMetadata[download.videoId]?.let { video ->
                                LaunchedEffect(video.id, video.channelAvatarUrl) { if (video.channelAvatarUrl.isNullOrBlank()) onDownloadAvatar(video) }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    AccountAvatar(video.channel, video.channelAvatarUrl, Modifier.size(24.dp))
                                    Text(video.channel, maxLines = 1, overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(if (download.qualityHeight == MP3_DOWNLOAD) tr("download_audio") else "${download.qualityHeight}p",
                                style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (download.state != "COMPLETE") DownloadProgress(download)
                        }
                        IconButton({ downloadMenuId = download.videoId }, Modifier.size(44.dp)) {
                            Icon(WiIcons.More, tr("download_options"), Modifier.size(22.dp))
                        }
                    }
                }
            }
        }
    }
    }
    }
    downloads.firstOrNull { it.videoId == downloadMenuId }?.let { download ->
        val title = downloadTitles[download.videoId] ?: tr("ui_bc17c1f0179a")
        ContentPanel({ downloadMenuId = null }) {
            PanelHeading(title, { downloadMenuId = null })
            Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                DownloadProgress(download)
                DownloadTransferInfo(download)
                download.error?.let { Text(dev.PLACEHOLDER.app.common.UiText.source(it), style = MaterialTheme.typography.bodySmall) }
                if (download.state == "COMPLETE") {
                    DownloadRowAction({ downloadMenuId = null; onDownloadPlay(download.videoId) }) { Icon(WiIcons.Play, null, Modifier.size(20.dp)); Text(tr("ui_29a6290cbbb6")) }
                    DownloadRowAction({
                        downloadMenuId = null
                        exportId = download.videoId
                        val name = title.take(80).map { if (it.isLetterOrDigit() || it in " -_") it else '_' }.joinToString("").trim().ifEmpty { "WeTube-video" }
                        if (download.qualityHeight == MP3_DOWNLOAD) exportAudio.launch("$name.mp3") else export.launch("$name.mp4")
                    }) { Icon(WiIcons.Share, null, Modifier.size(20.dp)); Text(tr("ui_934a2b45f341")) }
                    if (download.qualityHeight != MP3_DOWNLOAD) DownloadRowAction({ downloadMenuId = null; onDownloadCaptions(download.videoId) }) { Text(tr("ui_01f4c39c1036")) }
                } else if (downloadTransferAction(download.state) == DownloadTransferAction.PAUSE) {
                    DownloadRowAction({ onDownloadPause(download.videoId) }) { Icon(WiIcons.Pause, null, Modifier.size(20.dp)); Text(tr("ui_37568733f25e")) }
                } else if (downloadTransferAction(download.state) == DownloadTransferAction.RESUME) {
                    DownloadRowAction({ onDownloadResume(download.videoId) }) { Icon(WiIcons.Play, null, Modifier.size(20.dp)); Text(tr("ui_ba789d8b04af")) }
                }
                DownloadRowAction({ downloadMenuId = null; removeId = download.videoId }) { Icon(WiIcons.Trash, null, Modifier.size(20.dp)); Text(tr("ui_353ad5e3937a")) }
            }
        }
    }
    removeId?.let { id ->
        ActionConfirmationSheet(tr("ui_b9877453125b"), tr("ui_ac61e7eb1c95", downloadTitles[id] ?: tr("ui_bc17c1f0179a")),
            dismiss = { removeId = null }, confirm = { removeId = null; onDownloadRemove(id) }, confirmLabel = tr("ui_8807a78242e9"))
    }
}

@Composable
private fun DownloadProgress(download: DownloadRecord) {
    val progress = if (download.totalBytes > 0) {
        (download.downloadedBytes.toFloat() / download.totalBytes).coerceIn(0f, 1f)
    } else {
        null
    }
    Row(
        Modifier.fillMaxWidth().padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Crossfade(download.state, animationSpec = tween(150), label = "download status") { state ->
            Surface(
                color = if (state == "FAILED") {
                    MaterialTheme.colorScheme.errorContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
                shape = MaterialTheme.shapes.small,
            ) {
                Text(
                    if (state == "FINALIZING") {
                        if (download.qualityHeight == MP3_DOWNLOAD) tr("ui_3a45eca928ae")
                        else tr("ui_156084410e4f")
                    } else state.label(),
                    Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                    style = MaterialTheme.typography.labelMedium,
                )
            }
        }
        if (progress != null && download.state in listOf("RUNNING", "PAUSED")) {
            Text(
                "%${(progress * 100).roundToInt().coerceAtMost(99)}",
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
    val bar = Modifier.fillMaxWidth().padding(top = 8.dp)
    if (download.state == "FINALIZING" || (download.state == "RUNNING" && progress == null)) {
        LinearProgressIndicator(bar)
    } else if (progress != null && download.state == "RUNNING") {
        val animated = animateFloatAsState(progress, tween(220), label = "download progress")
        LinearProgressIndicator(progress = { animated.value }, modifier = bar)
    } else if (progress != null && download.state == "PAUSED") {
        LinearProgressIndicator(progress = { progress }, modifier = bar)
    }
}

@Composable
internal fun LocalPlaylistFeed(
    name: String,
    videos: List<VideoItem>,
    playAll: (Boolean) -> Unit,
    onMove: (Int, Int) -> Unit,
    onRemove: (VideoItem) -> Unit,
    row: @Composable (VideoItem) -> Unit,
) {
    val coverScroll = rememberLazyListState()
    dev.PLACEHOLDER.app.ui.component.PrefetchVideoCovers(videos, coverScroll)
    androidx.compose.runtime.CompositionLocalProvider(dev.PLACEHOLDER.app.ui.component.LocalArtworkScrollState provides coverScroll) {
    LazyColumn(Modifier.fillMaxSize(), state = coverScroll, contentPadding = PaddingValues(bottom = 128.dp)) {
        item {
            SectionTitle(name)
        }
        items(videos.withIndex().toList(), key = { it.value.id }) { (index, video) ->
            row(video)
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                horizontalArrangement = Arrangement.End,
            ) {
                IconButton({
                    onMove(index, index - 1)
                }, enabled = index > 0) { Icon(Icons.Outlined.ArrowUpward, tr("ui_59e47510761c")) }
                IconButton({
                    onMove(index, index + 1)
                }, enabled = index < videos.lastIndex) {
                    Icon(Icons.Outlined.ArrowDownward, tr("ui_93776f6d308e"))
                }
                IconButton({
                    onRemove(video)
                }) { Icon(Icons.Outlined.DeleteOutline, tr("ui_c3010f766199")) }
            }
        }
    }
    }
}

@Composable
internal fun NotificationsFeed(notifications: List<LocalNotificationRecord>, onOpen: (LocalNotificationRecord) -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var allowed by remember { mutableStateOf(androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()) }
    androidx.lifecycle.compose.LifecycleEventEffect(androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
        allowed = androidx.core.app.NotificationManagerCompat.from(context).areNotificationsEnabled()
    }
    val openSettings = {
        context.openExternalSafely(android.content.Intent(android.provider.Settings.ACTION_APP_NOTIFICATION_SETTINGS)
            .putExtra(android.provider.Settings.EXTRA_APP_PACKAGE, context.packageName)); Unit
    }
    val colors = MaterialTheme.colorScheme
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(bottom = 128.dp)) {
        if (!allowed || notifications.isEmpty()) item {
            Column(Modifier.fillMaxWidth().fillParentMaxHeight(if (notifications.isEmpty()) 0.82f else 0.55f).padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                Surface(shape = androidx.compose.foundation.shape.RoundedCornerShape(28.dp), color = colors.surfaceContainerHigh) {
                    Icon(WiIcons.Bell, null, Modifier.padding(22.dp).size(42.dp), tint = colors.onSurface)
                }
                Spacer(Modifier.height(24.dp))
                Text(if (allowed) tr("ui_4499eb3f5522") else tr("ui_7f1fd21dee8a"), style = MaterialTheme.typography.titleLarge,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                Text(if (allowed) tr("ui_75e4f1ced61d") else tr("ui_68145722534f"),
                    Modifier.padding(top = 10.dp, bottom = 24.dp), style = MaterialTheme.typography.bodyMedium,
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center, color = colors.onSurfaceVariant)
                if (!allowed) Button(openSettings, Modifier.widthIn(max = 320.dp).fillMaxWidth().heightIn(min = 54.dp),
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(18.dp),
                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = colors.onSurface, contentColor = colors.surface)) {
                    Icon(WiIcons.Bell, null, Modifier.size(20.dp))
                    Text(tr("ui_fd2025583874"))
                } else WiActionIcon(Icons.Outlined.Settings, tr("ui_fead6c27f1d6"), openSettings)
            }
        } else item {
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically) {
                Text(tr("ui_98c9c310cc4b"), style = MaterialTheme.typography.titleMedium)
                WiActionIcon(Icons.Outlined.Settings, tr("ui_fead6c27f1d6"), openSettings)
            }
        }
        items(notifications, key = { it.id }) { item ->
            WiSettingRow(headlineContent = { Text(item.title, maxLines = 2) },
                leadingContent = { Icon(if (item.read) Icons.Outlined.NotificationsNone else Icons.Outlined.Notifications, null) },
                supportingContent = { Text(tr("ui_a7e98d086b6c")) },
                modifier = Modifier.clickable { onOpen(item) })
        }
    }
}

private fun String.label(): String = when (this) {
    "COMPLETE" -> tr("ui_f9c5262f71da")
    "RUNNING" -> tr("ui_205e281d5163")
    "FINALIZING" -> tr("ui_7b0c9900735b")
    "QUEUED" -> tr("ui_e667b7ab0cd6")
    "PAUSED" -> tr("ui_0cf0c04e4f84")
    "FAILED" -> tr("ui_c2aad9627d26")
    else -> this
}

@Composable
private fun DownloadRowAction(onClick: () -> Unit, content: @Composable androidx.compose.foundation.layout.RowScope.() -> Unit) {
    Surface(onClick = onClick, modifier = Modifier.fillMaxWidth(), shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f), contentColor = MaterialTheme.colorScheme.onSurface) {
        androidx.compose.material3.ProvideTextStyle(MaterialTheme.typography.labelLarge) {
            Row(Modifier.heightIn(min = 44.dp).padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp), content = content)
        }
    }
}

private val subscriptionChannelSessionSeed = kotlin.random.Random.nextInt()
