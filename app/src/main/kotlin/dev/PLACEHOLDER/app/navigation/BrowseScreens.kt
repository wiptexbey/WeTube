package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.NorthWest
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlaylistPlay
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.zIndex
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import dev.PLACEHOLDER.app.HubState
import dev.PLACEHOLDER.app.feature.search.SearchState
import dev.PLACEHOLDER.app.model.ChannelTab
import dev.PLACEHOLDER.app.model.SearchFilter
import dev.PLACEHOLDER.app.model.SearchResult
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.ui.component.VideoSkeleton
import dev.PLACEHOLDER.app.ui.component.VideoPressTarget
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun HomeFeed(
    state: HubState,
    history: List<VideoItem>,
    onCategory: (String) -> Unit,
    onRefresh: () -> Unit,
    onMore: () -> Unit,
    onOpenVideo: (VideoItem) -> Unit,
    preview: @Composable (VideoItem) -> Unit,
    card: @Composable (VideoItem) -> Unit,
    onImpressions: (List<String>) -> Unit = {},
    scrollState: androidx.compose.foundation.lazy.LazyListState? = null,
    onAnchor: (String?) -> Unit = {},
    watchedIds: Set<String> = emptySet(),
    onRouletteRound: () -> Unit = onMore,
    visible: Boolean = true,
) {
    val scrolls = remember { mutableMapOf<String, androidx.compose.foundation.lazy.LazyListState>() }
    if (scrollState != null) scrolls[state.homeCategory] = scrollState
    Column(Modifier.fillMaxSize()) {
        SlidingCategoryTabs(homeCategories, homeCategories.indexOf(state.homeCategory).coerceAtLeast(0),
            { index -> if (homeCategories[index] != state.homeCategory) onCategory(homeCategories[index]) })
        AnimatedContent(targetState = state, contentKey = { it.homeCategory },
            modifier = Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = { (fadeIn(tween(240)) togetherWith fadeOut(tween(180))).using(null) },
            label = "home category transition") { displayed ->
            val active = visible && displayed.homeCategory == state.homeCategory
            if (!dev.PLACEHOLDER.app.isInactiveHomeCategory(displayed.homeCategory)) {
                HomeFeedBody(displayed, history, onCategory, onRefresh, onMore,
                    { if (active) onOpenVideo(it) }, preview, card, onImpressions,
                    scrolls.getOrPut(displayed.homeCategory) { androidx.compose.foundation.lazy.LazyListState() },
                    onAnchor, watchedIds, active, onRouletteRound)
            } else Box(Modifier.fillMaxSize())
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun HomeFeedBody(
    state: HubState,
    history: List<VideoItem>,
    onCategory: (String) -> Unit,
    onRefresh: () -> Unit,
    onMore: () -> Unit,
    onOpenVideo: (VideoItem) -> Unit,
    preview: @Composable (VideoItem) -> Unit,
    card: @Composable (VideoItem) -> Unit,
    onImpressions: (List<String>) -> Unit = {},
    scrollState: androidx.compose.foundation.lazy.LazyListState? = null,
    onAnchor: (String?) -> Unit = {},
    watchedIds: Set<String> = emptySet(),
    active: Boolean = true,
    onRouletteRound: () -> Unit = onMore,
) {
    val colors = MaterialTheme.colorScheme
    val categoryScrolls = remember { mutableMapOf<String, androidx.compose.foundation.lazy.LazyListState>() }
    val scroll = scrollState ?: categoryScrolls.getOrPut(state.homeCategory) { androidx.compose.foundation.lazy.LazyListState() }
    dev.PLACEHOLDER.app.ui.component.PrefetchVideoCovers(state.feed, scroll, active && state.homeCategory != "Rulet", skipFirst = 2)
    val recordImpressions by androidx.compose.runtime.rememberUpdatedState(onImpressions)
    LaunchedEffect(scroll, state.feed, active) {
        if (!active) return@LaunchedEffect
        val ids = state.feed.mapTo(hashSetOf()) { it.id }
        snapshotFlow { scroll.layoutInfo.visibleItemsInfo.mapNotNull { (it.key as? String)?.takeIf(ids::contains) } }
            .collectLatest { visible ->
                if (visible.isNotEmpty()) { kotlinx.coroutines.delay(600); recordImpressions(visible) }
            }
    }
    val anchorCallback by androidx.compose.runtime.rememberUpdatedState(onAnchor)
    LaunchedEffect(scroll, state.feed, active) {
        if (!active) return@LaunchedEffect
        val ids = state.feed.mapTo(hashSetOf()) { it.id }
        snapshotFlow { scroll.layoutInfo.visibleItemsInfo.firstOrNull { it.key in ids }?.key as? String }
            .collect { anchorCallback(it) }
    }
    var manualRefresh by remember { mutableStateOf(false) }
    val loading = "home" in state.loading
    val loadNextPage by androidx.compose.runtime.rememberUpdatedState(onMore)
    val showShelves = state.homeCategory == "Tümü"
    val refreshScope = androidx.compose.runtime.rememberCoroutineScope()
    LaunchedEffect(loading, manualRefresh) {
        if (!loading && manualRefresh) {
            snapshotFlow { !scroll.isScrollInProgress }.first { it }
            manualRefresh = false
        }
    }
    val refresh: () -> Unit = {
        if (!manualRefresh && !state.homeRefreshing) {
            manualRefresh = true
            refreshScope.launch {
                if (scroll.firstVisibleItemIndex > 8) scroll.scrollToItem(8)
                scroll.animateScrollToItem(0)
            }
            onRefresh()
        }
    }
    val animateFirstFeed = remember { !state.homeLoadFinished && state.feed.isEmpty() }
    val reveal = animateFloatAsState(
        if (animateFirstFeed && state.feed.isEmpty()) 0f else 1f,
        animationSpec = tween(240),
        label = "home cards",
    )
    val showSkeleton = dev.PLACEHOLDER.app.showHomeSkeleton(state.feed.isNotEmpty(), loading, state.homeRetryPending, state.homeLoadFinished)
    val skeletonSweep = if (showSkeleton) dev.PLACEHOLDER.app.ui.component.rememberSkeletonPulse() else null
    val pendingCovers = dev.PLACEHOLDER.app.ui.component.initialCoverBatch(state.feed, active && state.homeCategory != "Rulet")
    val feedCard: @Composable (VideoItem, Boolean) -> Unit = { video, firstCards ->
        androidx.compose.runtime.CompositionLocalProvider(dev.PLACEHOLDER.app.ui.component.LocalPendingCoverBatch provides pendingCovers) {
        if (firstCards && animateFirstFeed) {
            Box(Modifier.graphicsLayer { alpha = reveal.value }) { card(video) }
        } else {
            card(video)
        }
        }
    }
    LaunchedEffect(active, manualRefresh, state.homeRefreshing, scroll, state.feed.size, state.feedToken, state.homeExhausted, state.homeCategory, loading, state.homeRetryPending, state.errors["home"]) {
        if (!active || manualRefresh || state.homeRefreshing) return@LaunchedEffect
        if (state.homeCategory != "Rulet" && !loading && !state.homeRetryPending && !state.homeExhausted && "home" !in state.errors) {
            if (state.feed.isEmpty()) {
                if (state.feedToken != null) onMore()
                return@LaunchedEffect
            }
            snapshotFlow {
                val layout = scroll.layoutInfo
                val last = layout.visibleItemsInfo.lastOrNull()?.index ?: -1
                layout.totalItemsCount > 0 && last >= layout.totalItemsCount - 12
            }.first { it }
            loadNextPage()
        }
    }
    if (state.homeCategory == "Rulet") {
        Column(Modifier.fillMaxSize()) {
            Box(Modifier.weight(1f).fillMaxWidth().padding(bottom = 80.dp), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    VideoRoulette(state.feed, loading || showSkeleton, onMore, onOpenVideo, watchedIds + history.map { it.id }, active = active, nextRound = onRouletteRound)
                    if (dev.PLACEHOLDER.app.showHomeFailure(state.feed.isNotEmpty(), loading, state.homeRetryPending)) {
                        state.errors["home"]?.let { FeedLoadNotice(it, false, refresh) }
                    }
                }
            }
        }
        return
    }
    PullToRefreshBox(
        isRefreshing = (manualRefresh || state.homeRefreshing) && loading && state.feed.isNotEmpty(),
        onRefresh = refresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        androidx.compose.runtime.CompositionLocalProvider(dev.PLACEHOLDER.app.ui.component.LocalArtworkScrollState provides scroll) {
        LazyColumn(
            Modifier.fillMaxSize(),
            state = scroll,
            contentPadding = PaddingValues(bottom = 96.dp),
        ) {
            if (state.homeCategory != "Rulet" && (showSkeleton || state.feed.isNotEmpty())) {
                item(key = "feed-heading") {
                    SectionTitle(if (showShelves) tr("ui_3ca5bbd5e898") else dev.PLACEHOLDER.app.common.UiText.source(state.homeCategory))
                }
            }
            if (showSkeleton && state.homeCategory != "Rulet") {
                items(2, key = { "home-placeholder:$it" }) { index ->
                    VideoSkeleton(
                        if (index == 0) Modifier.semantics { contentDescription = tr("ui_5aa74579f4d3") }
                        else Modifier,
                        sweep = skeletonSweep,
                    )
                }
            }
            if (state.homeCategory == "Rulet") {
                item(key = "video-roulette") { VideoRoulette(state.feed, loading || showSkeleton || state.homeRetryPending, onMore, onOpenVideo, watchedIds + history.map { it.id }, active = active, nextRound = onRouletteRound) }
            }
            val categoryVideos = if (state.homeCategory == "Rulet" || showSkeleton) emptyList() else state.feed
            val featuredCount = if (showShelves) 2 else 0
            items(categoryVideos.take(featuredCount), key = VideoItem::id, contentType = { "video" }) { video ->
                feedCard(video, true)
            }
            val nextCount = if (showShelves) 2 else 0
            items(categoryVideos.drop(featuredCount).take(nextCount), key = VideoItem::id, contentType = { "video" }) { video ->
                feedCard(video, false)
            }
            if (showShelves && categoryVideos.size >= 4 && history.isNotEmpty() && !showSkeleton) {
                item(key = "home-history") {
                    if (pendingCovers.isNotEmpty()) Column(Modifier.padding(bottom = 14.dp)) {
                        SectionTitle(tr("ui_98f0f4623659"))
                        val pulse = dev.PLACEHOLDER.app.ui.component.rememberSkeletonPulse()
                        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            repeat(3) {
                                Box(Modifier.width(184.dp).height(138.dp).background(colors.surfaceContainer, MaterialTheme.shapes.medium)) {
                                    androidx.compose.foundation.Canvas(Modifier.fillMaxSize()) {
                                        drawRect(androidx.compose.ui.graphics.Color.White.copy(alpha = .035f + .025f * pulse.value))
                                    }
                                }
                            }
                        }
                    } else ContinueWatchingShelf(history, onOpenVideo, preview)
                }
            }
            items(categoryVideos.drop(featuredCount + nextCount), key = VideoItem::id, contentType = { "video" }) { video ->
                feedCard(video, !showShelves)
            }
            item {
                if (dev.PLACEHOLDER.app.showHomeFailure(state.feed.isNotEmpty(), loading, state.homeRetryPending)) {
                    state.errors["home"]?.let { FeedLoadNotice(it, false, refresh) }
                }
                if (state.feed.isEmpty() && !showSkeleton && "home" !in state.errors) {
                    if (state.homeRetryPending) FeedLoadNotice("Bu kategorinin içerikleri henüz alınamadı. Bağlantı geldiğinde yeniden denenecek.", false, refresh)
                    else EmptyPanel(tr("ui_051d132e4dfd"), tr("ui_1c7d46e5e587"))
                }
                if (loading && state.feed.isNotEmpty() && !manualRefresh && !state.homeRefreshing) VideoSkeleton()
            }
        }
        }
    }
}

@Composable
private fun ContinueWatchingShelf(
    history: List<VideoItem>,
    open: (VideoItem) -> Unit,
    preview: @Composable (VideoItem) -> Unit,
) {
    Column(Modifier.padding(bottom = 14.dp)) {
        SectionTitle(tr("ui_98f0f4623659"))
        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(history, key = VideoItem::id) { video ->
                Surface(
                    modifier = Modifier.width(184.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    Column {
                        VideoPressTarget(
                            Modifier.fillMaxWidth().aspectRatio(16f / 9f),
                            { open(video) }, if (video.isLive) null else ({ preview(video) }),
                        ) {
                            AsyncImage(
                                video.thumbnailUrl, null,
                                Modifier.fillMaxSize().background(MaterialTheme.colorScheme.surfaceContainerLow),
                                contentScale = ContentScale.Crop,
                            )
                        }
                        Text(
                            video.title,
                            Modifier.fillMaxWidth().clickable { open(video) }.padding(horizontal = 10.dp, vertical = 8.dp),
                            style = MaterialTheme.typography.labelLarge,
                            minLines = 2,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeShortsShelf(
    videos: List<VideoItem>,
    nextPage: String?,
    loading: Boolean,
    failed: Boolean,
    open: (VideoItem) -> Unit,
    more: () -> Unit,
    preview: @Composable (VideoItem) -> Unit,
) {
    val scroll = rememberLazyListState()
    LaunchedEffect(nextPage, loading, failed, videos.size) {
        if (nextPage != null && !loading && !failed) {
            snapshotFlow {
                val last = scroll.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1
                last >= 0 && last >= videos.lastIndex - 2
            }.first { it }
            more()
        }
    }
    Column(Modifier.padding(bottom = 14.dp)) {
        Row(Modifier.padding(start = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(WiIcons.Shorts, null, Modifier.size(22.dp), tint = MaterialTheme.colorScheme.primary)
            SectionTitle("Shorts")
        }
        LazyRow(
            state = scroll,
            verticalAlignment = Alignment.CenterVertically,
            contentPadding = PaddingValues(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(videos, key = VideoItem::id) { video ->
                Surface(
                    modifier = Modifier.width(128.dp).aspectRatio(9f / 14f),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                ) {
                    VideoPressTarget(Modifier.fillMaxSize(), { open(video) }, { preview(video) }) {
                        dev.PLACEHOLDER.app.ui.component.VideoArtwork(video.thumbnailUrl, Modifier.fillMaxSize())
                        Box(Modifier.fillMaxSize().background(shortShelfScrim))
                        Text(
                            video.title,
                            Modifier.align(Alignment.BottomStart).padding(10.dp),
                            color = Color.White,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
            if (loading || (failed && nextPage != null)) {
                item(key = "shorts-more") {
                    if (loading) CircularProgressIndicator(Modifier.size(22.dp), strokeWidth = 2.dp)
                    else TextButton(more) { Text(tr("ui_7ba41f54b2fe")) }
                }
            }
        }
    }
}

private val shortShelfScrim = Brush.verticalGradient(0.4f to Color.Transparent, 1f to Color.Black.copy(alpha = 0.85f))

private val homeCategories = listOf("Tümü", "Müzik", "Oyun", "Rulet")

@Composable
internal fun SearchFeed(
    state: SearchState,
    input: String,
    onSubmit: (String) -> Unit,
    onFilter: (SearchFilter) -> Unit,
    onMore: () -> Unit,
    onRetry: () -> Unit,
    onChannel: (String) -> Unit,
    onPlaylist: (String) -> Unit,
    row: @Composable (VideoItem) -> Unit,
    onRemoveRecent: (String) -> Unit,
) {
    var duration by rememberSaveable { mutableStateOf(SearchDuration.ALL) }
    var sort by rememberSaveable { mutableStateOf(SearchOrder.SOURCE) }
    var localFilters by remember { mutableStateOf(false) }
    val showingResults = input.trim().take(200) == state.query && state.query.isNotBlank()
    var automaticPages by rememberSaveable(state.query, state.filter, duration) { mutableStateOf(0) }
    val visibleResults = remember(state.results, state.filter, duration, sort) {
        if (state.filter == SearchFilter.VIDEOS) filterSearchVideos(state.results, duration, sort) else state.results
    }.let { results -> results.filterIsInstance<SearchResult.Channel>() + results.filterNot { it is SearchResult.Channel } }
    LaunchedEffect(showingResults, state, duration, visibleResults.isEmpty()) {
        if (showingResults && state.filter == SearchFilter.VIDEOS && duration != SearchDuration.ALL &&
            visibleResults.isEmpty() && state.nextPageToken != null && !state.loading && !state.loadingMore &&
            state.error == null && automaticPages < 2
        ) {
            automaticPages++
            onMore()
        }
    }
    val coverScroll = rememberLazyListState()
    dev.PLACEHOLDER.app.ui.component.PrefetchVideoCovers(visibleResults.filterIsInstance<SearchResult.Video>().map { it.video }, coverScroll)
    androidx.compose.runtime.CompositionLocalProvider(dev.PLACEHOLDER.app.ui.component.LocalArtworkScrollState provides coverScroll) {
    LazyColumn(Modifier.fillMaxSize(), state = coverScroll, contentPadding = PaddingValues(bottom = 96.dp)) {
        if (!showingResults) {
            items(
                (state.suggestions + state.recentQueries).distinct().filter {
                    input.isBlank() ||
                        it.contains(input, true)
                }.take(12),
                key = { "suggest:$it" },
            ) { suggestion ->
                ListItem(
                    headlineContent = {
                        Text(suggestion)
                    },
                    leadingContent = { Icon(if (suggestion in state.recentQueries) Icons.Outlined.History else WiIcons.Search, null) },
                    trailingContent = {
                        if (suggestion in state.recentQueries) {
                            IconButton({ onRemoveRecent(suggestion) }) { Icon(WiIcons.Close, tr("ui_10b67649efb4")) }
                        } else Icon(Icons.Outlined.NorthWest, null)
                    },
                    modifier = Modifier.clickable { onSubmit(suggestion) },
                )
            }
            return@LazyColumn
        }
        item {
            SlidingCategoryTabs(SearchFilter.entries.map { it.label() }, SearchFilter.entries.indexOf(state.filter),
                { index -> if (SearchFilter.entries[index] != state.filter) onFilter(SearchFilter.entries[index]) })
            if (state.filter == SearchFilter.VIDEOS) {
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        tr("ui_92f7b859ad67"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f),
                    )
                    Box {
                        WiActionIcon(Icons.Outlined.Tune, tr("ui_3ee7a710f9d7"), { localFilters = true }, Modifier.size(40.dp), selected = localFilters)
                        DropdownMenu(localFilters, { localFilters = false }) {
                            SearchDuration.entries.forEach { selected ->
                                DropdownMenuItem({ Text(selected.label + if (duration == selected) " ✓" else "") }, {
                                    duration = selected
                                    localFilters = false
                                })
                            }
                            SearchOrder.entries.forEach { selected ->
                                DropdownMenuItem({ Text(selected.label + if (sort == selected) " ✓" else "") }, {
                                    sort = selected
                                    localFilters = false
                                })
                            }
                        }
                    }
                }
            }
        }
        if (state.loading) items(2) { VideoSkeleton() }
        items(visibleResults, key = { result ->
            when (result) {
                is SearchResult.Video -> "v:${result.video.id}"
                is SearchResult.Channel -> "c:${result.url}"
                is SearchResult.Playlist -> "p:${result.url}"
            }
        }) { result ->
            when (result) {
                is SearchResult.Video -> row(result.video)

                is SearchResult.Channel -> ListItem(
                    headlineContent = { Text(result.name) },
                    supportingContent = {
                        Text(
                            if (result.subscriberCount >=
                                0
                            ) {
                                tr("subscriber_count", compactSubscriberCount(result.subscriberCount))
                            } else {
                                tr("ui_5ccfb11288bd")
                            },
                        )
                    },
                    leadingContent = {
                        AccountAvatar(result.name, result.thumbnailUrl, Modifier.size(88.dp))
                    },
                    trailingContent = { LocalSubscribeButton(result.url, result.name) },
                    modifier = Modifier.clickable { onChannel(result.url) },
                )

                is SearchResult.Playlist -> ListItem(
                    headlineContent = {
                        Text(result.name, maxLines = 2)
                    },
                    supportingContent = { Text(tr("ui_527407acf521", result.channel)) },
                    leadingContent = {
                        Icon(Icons.Outlined.PlaylistPlay, null, Modifier.size(48.dp))
                    },
                    modifier = Modifier.clickable { onPlaylist(result.url) },
                )
            }
        }
        item {
            state.error?.takeIf { it.isNotBlank() }?.let { ErrorPanel(it, onRetry) }
            if (!state.loading && !state.loadingMore && visibleResults.isEmpty() && state.query.isNotBlank() &&
                state.error == null
            ) {
                val filtered = state.filter == SearchFilter.VIDEOS && duration != SearchDuration.ALL
                EmptyPanel(
                    if (filtered) tr("ui_17ad22d80fee") else tr("ui_cdf964e758d0"),
                    if (filtered && state.nextPageToken != null) tr("ui_20c9145987bf")
                    else tr("ui_51aec61e247a"),
                )
            }
            if (state.query.isBlank() &&
                state.recentQueries.isEmpty()
            ) {
                EmptyPanel(tr("ui_b07bcee1b971"), tr("ui_a87c5ddf5ae6"))
            }
            MoreButton(state.nextPageToken != null, state.loadingMore, onMore)
        }
    }
    }
}

@Composable
internal fun ChannelFeed(
    state: HubState,
    followed: Boolean,
    notifications: Boolean,
    onFollow: () -> Unit,
    onNotifications: () -> Unit,
    onTab: (String) -> Unit,
    onMore: () -> Unit,
    onRetry: () -> Unit,
    card: @Composable (VideoItem) -> Unit,
    accountSubscription: Boolean?,
    accountBusy: Boolean,
    onAccountSubscription: () -> Unit,
    communityComments: (dev.PLACEHOLDER.app.model.CommunityPost) -> Unit,
    openShort: (VideoItem) -> Unit,
) {
    val coverScroll = rememberLazyListState()
    dev.PLACEHOLDER.app.ui.component.PrefetchVideoCovers(state.channelVideos, coverScroll)
    androidx.compose.runtime.CompositionLocalProvider(dev.PLACEHOLDER.app.ui.component.LocalArtworkScrollState provides coverScroll) {
    LazyColumn(Modifier.fillMaxSize(), state = coverScroll, contentPadding = PaddingValues(bottom = 96.dp)) {
        val channel = state.channel
        if (channel == null && "channel" in state.loading) item(key = "channel-profile-skeleton") { ChannelHeaderSkeleton() }
        if (channel != null) {
            item {
                Column(Modifier.padding(horizontal = 20.dp, vertical = 16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        AccountAvatar(channel.name, channel.avatarUrl, Modifier.size(80.dp))
                        Column(Modifier.padding(start = 16.dp).weight(1f)) {
                            Text(
                                channel.name,
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                            )
                            if (channel.subscriberCount >=
                                0
                            ) {
                                Text(
                                    tr("subscriber_count", compactSubscriberCount(channel.subscriberCount)),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                    var expanded by remember(channel.url) { mutableStateOf(false) }
                    Text(
                        channel.description,
                        maxLines = if (expanded) 100 else 2,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(vertical = 12.dp).clickable {
                            expanded =
                                !expanded
                        },
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = if (accountSubscription != null) onAccountSubscription else onFollow,
                            modifier = Modifier.height(48.dp).weight(1f),
                            shape = androidx.compose.foundation.shape.RoundedCornerShape(16.dp),
                            colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                                containerColor = if (accountSubscription ?: followed) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.onSurface,
                                contentColor = if (accountSubscription ?: followed) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.surface),
                            enabled = accountSubscription == null || !accountBusy) {
                            Text(if (accountSubscription ?: followed) tr("ui_6231fcb9a05a") else tr("ui_be0af096d497"))
                        }
                        if (followed || accountSubscription == true) {
                            IconButton(onClick = onNotifications) {
                                Icon(
                                    if (notifications) {
                                        Icons.Outlined.NotificationsActive
                                    } else {
                                        Icons.Outlined.NotificationsOff
                                    },
                                    tr("ui_01d801a96aaf"),
                                )
                            }
                        }
                    }
                    if (accountSubscription == null) Text(
                        tr("ui_25dda46377cb"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                SlidingCategoryTabs(channel.tabs.map { channelTabTitle(it.id) },
                    channel.tabs.indexOfFirst { it.id == state.channelTab }.coerceAtLeast(0),
                    { index -> channel.tabs.getOrNull(index)?.let { onTab(it.id) } })
            }
        }
        if (state.channelTab == "posts" && state.channel != null) {
            if ("community" in state.loading && state.communityPosts.isEmpty()) items(3) { CommunityPostSkeleton() }
            items(state.communityPosts, key = { "post:${it.id}" }) { post ->
                CommunityPostCard(post.copy(author = post.author.ifBlank { channel?.name.orEmpty() },
                    avatarUrl = post.avatarUrl ?: channel?.avatarUrl), { communityComments(post) })
            }
            item {
                state.errors["community"]?.let { ErrorPanel(it, onRetry) }
                if (state.communityPosts.isEmpty() && "community" !in state.loading && state.errors["community"] == null)
                    Text(tr("community_empty"), Modifier.padding(24.dp), style = MaterialTheme.typography.bodyMedium)
                MoreButton(state.communityToken != null, "community" in state.loading, onMore)
            }
        } else {
        if ("channel" in state.loading &&
            state.channelVideos.isEmpty()
        ) {
            if (state.channelTab == "shorts") item { ChannelShortsSkeleton() }
            else items(2) { VideoSkeleton() }
        }
        if (state.channelTab == "shorts") {
            items(state.channelVideos.chunked(2), key = { "short-row:${it.first().id}" }) { pair ->
                Row(Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    pair.forEach { video ->
                        Column(Modifier.weight(1f).clickable { openShort(video) }) {
                            dev.PLACEHOLDER.app.ui.component.VideoArtwork(video.thumbnailUrl,
                                Modifier.fillMaxWidth().aspectRatio(9f / 16f).clip(MaterialTheme.shapes.medium), contentScale = ContentScale.Crop)
                            Text(video.title, Modifier.padding(top = 6.dp), maxLines = 2, overflow = TextOverflow.Ellipsis, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    if (pair.size == 1) androidx.compose.foundation.layout.Spacer(Modifier.weight(1f))
                }
            }
        } else items(state.channelVideos, key = { it.id }) { card(it) }
        item {
            state.errors["channel"]?.let { ErrorPanel(it, onRetry) }
            MoreButton(state.channelToken != null, "channel" in state.loading, onMore)
        }
        }
    }
    }
}

@Composable
internal fun PublicPlaylistFeed(
    state: HubState,
    playAll: (Boolean) -> Unit,
    onMore: () -> Unit,
    onRetry: () -> Unit,
    row: @Composable (VideoItem) -> Unit,
) {
    val coverScroll = rememberLazyListState()
    dev.PLACEHOLDER.app.ui.component.PrefetchVideoCovers(state.playlistVideos, coverScroll)
    androidx.compose.runtime.CompositionLocalProvider(dev.PLACEHOLDER.app.ui.component.LocalArtworkScrollState provides coverScroll) {
    LazyColumn(Modifier.fillMaxSize(), state = coverScroll, contentPadding = PaddingValues(bottom = 128.dp)) {
        if (state.playlist == null && "playlist" in state.loading) items(2) { VideoSkeleton() }
        state.playlist?.let { playlist ->
            item {
                Column(Modifier.padding(16.dp)) {
                    Text(playlist.name, style = MaterialTheme.typography.headlineSmall)
                    Text(playlist.channel, Modifier.padding(vertical = 8.dp))
                    Text(
                        playlist.description,
                        maxLines = 4,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
        items(state.playlistVideos, key = { it.id }) { row(it) }
        item {
            state.errors["playlist"]?.let { ErrorPanel(it, onRetry) }
            PlaylistNextPage(state.playlistToken, "playlist" in state.loading, state.errors["playlist"] != null, onMore)
        }
    }
    }
}

@Composable
internal fun MoreButton(available: Boolean, loading: Boolean, onClick: () -> Unit) {
    if (loading) {
        Box(Modifier.fillMaxWidth().padding(16.dp), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(24.dp))
        }
    } else if (available) {
        TextButton(onClick, Modifier.fillMaxWidth()) { Text(tr("ui_4a97783ed441")) }
    }
}

@Composable
internal fun SectionTitle(title: String) {
    Text(
        title,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
    )
}

@Composable
internal fun EmptyPanel(title: String, message: String) {
    Column(Modifier.padding(24.dp)) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(
            dev.PLACEHOLDER.app.common.UiText.source(message),
            Modifier.padding(top = 8.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private fun SearchFilter.label(): String = when (this) {
    SearchFilter.ALL -> tr("ui_8daf748e7123")
    SearchFilter.VIDEOS -> tr("ui_9c3e0af68fed")
    SearchFilter.CHANNELS -> tr("ui_9e1bd9726070")
    SearchFilter.PLAYLISTS -> tr("ui_872c1fda9c39")
}
