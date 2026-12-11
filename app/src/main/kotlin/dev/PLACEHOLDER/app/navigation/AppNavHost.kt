package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Build
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.systemBarsIgnoringVisibility
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.PlayCircle
import androidx.compose.material.icons.filled.Subscriptions
import androidx.compose.material.icons.outlined.AccountCircle
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.NotificationsNone
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.PlaylistAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Subscriptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.PLACEHOLDER.app.model.recommendationChannelKey
import dev.PLACEHOLDER.app.model.recommendationVideoKey
import dev.PLACEHOLDER.app.model.visibleRecommendations
import androidx.lifecycle.repeatOnLifecycle
import coil3.compose.AsyncImage
import dev.PLACEHOLDER.app.LinkedAccountState
import dev.PLACEHOLDER.app.AccountViewModel
import dev.PLACEHOLDER.app.HubViewModel
import dev.PLACEHOLDER.app.LibraryViewModel
import dev.PLACEHOLDER.app.R
import dev.PLACEHOLDER.app.VideoAppViewModel
import dev.PLACEHOLDER.app.database.PlaylistRecord
import dev.PLACEHOLDER.app.database.FollowRecord
import dev.PLACEHOLDER.app.feature.search.SearchViewModel
import dev.PLACEHOLDER.app.innertube.VideoAddress
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.ui.component.VideoCard
import dev.PLACEHOLDER.app.ui.component.VideoRow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlin.math.abs

@OptIn(ExperimentalMaterial3Api::class, androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
internal fun AppNavHost(
    account: AccountViewModel,
    accountRequest: Int,
    appearance: Appearance,
    onAppearanceChange: (Appearance) -> Unit,
    reopenApp: () -> Unit,
    playerRequest: Int = 0,
    externalVideoUrl: String? = null,
    startupPreparing: Boolean = false,
    homeRefreshRequest: Int = 1,
    model: VideoAppViewModel = hiltViewModel(),
    search: SearchViewModel = hiltViewModel(),
    hub: HubViewModel = hiltViewModel(),
    library: LibraryViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    var foreground by remember { mutableStateOf(true) }
    ExternalLinkPrompt()
    var screen by remember { mutableStateOf("home") }
    var rouletteEntrance by remember { mutableStateOf(false) }
    var backStack by remember { mutableStateOf(arrayListOf<String>()) }
    var input by remember { mutableStateOf("") }
    var fullscreen by rememberSaveable { mutableStateOf(false) }
    var miniOrigin by remember { mutableStateOf<MiniFrame?>(null) }
    var detailUrl by remember { mutableStateOf("") }
    var chooseList by remember { mutableStateOf<VideoItem?>(null) }
    var editList by remember { mutableStateOf<PlaylistRecord?>(null) }
    var newList by remember { mutableStateOf(false) }
    var listName by remember { mutableStateOf("") }
    var deleteList by remember { mutableStateOf<PlaylistRecord?>(null) }
    var clearHistory by remember { mutableStateOf(false) }
    var commentsUrl by remember { mutableStateOf<String?>(null) }
    var liveChatVideo by remember { mutableStateOf<VideoItem?>(null) }
    var commentFeedback by remember { mutableStateOf<String?>(null) }
    var showAccount by rememberSaveable { mutableStateOf(false) }
    var requestedLibraryTab by remember { mutableIntStateOf(0) }
    var libraryRequestKey by remember { mutableIntStateOf(0) }
    LaunchedEffect(accountRequest) {
        if (accountRequest > 0) showAccount = true
    }
    var downloadVideo by remember { mutableStateOf<VideoItem?>(null) }
    var pendingAccountUrl by rememberSaveable { mutableStateOf<String?>(null) }
    var notificationChannel by remember { mutableStateOf<String?>(null) }
    val localSaved by model.saved.collectAsStateWithLifecycle()
    val history by model.history.collectAsStateWithLifecycle()
    val shell = remember(model) {
        model.playback.status.map {
            ShellPlayback(it.video, it.playing, it.error, it.buffering && !it.hasVideoFrame)
        }
            .distinctUntilChanged()
    }
    val playback by shell.collectAsStateWithLifecycle(ShellPlayback())
    val pip by model.playback.inPictureInPicture.collectAsStateWithLifecycle()
    val opening by model.openState.collectAsStateWithLifecycle()
    val incognito by library.historyRecording.incognito.collectAsStateWithLifecycle()
    val state by hub.state.collectAsStateWithLifecycle()
    val recommendationProfile by hub.recommendationProfile.collectAsStateWithLifecycle()
    val usesAllFeed = dev.PLACEHOLDER.app.homeFeedCategory(state.homeCategory) == "Tümü"
    val hiddenRecommendations by hub.hiddenRecommendations.collectAsStateWithLifecycle()
    val follows by library.follows.collectAsStateWithLifecycle()
    val accountState by account.state.collectAsStateWithLifecycle()
    var refreshedHomeRequest by remember(accountState.libraryAccountId, incognito) { mutableStateOf(0) }
    var startupPrepared by remember { mutableStateOf(false) }
    LaunchedEffect(startupPreparing, incognito, accountState.sessionVersion, screen, opening.loading, playback.video?.id) {
        if (!startupPreparing || startupPrepared || incognito || screen != "home" || opening.loading || playback.video != null) return@LaunchedEffect
        val cards = androidx.compose.runtime.snapshotFlow {
            val accountHome = accountState.canUseAccount && accountState.nativeSession
            when (dev.PLACEHOLDER.app.homeContentSource(accountState.restoring, accountHome,
                !accountState.home.isNullOrEmpty(), accountState.homeError != null, accountState.homeLoading)) {
                dev.PLACEHOLDER.app.HomeContentSource.RESTORING -> emptyList()
                dev.PLACEHOLDER.app.HomeContentSource.ACCOUNT -> accountState.home.orEmpty()
                dev.PLACEHOLDER.app.HomeContentSource.DISCOVERY -> state.feed
            }
        }.first { it.isNotEmpty() }.distinctBy { it.id }.take(4)
        startupPrepared = true
        kotlinx.coroutines.withTimeoutOrNull(2400) {
            kotlinx.coroutines.coroutineScope {
                launch {
                    try { cards.firstOrNull { !it.isLive && !it.isShort }?.let { model.warmLaunchVideo(it) } }
                    catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                    catch (_: Exception) { /* Warm-up failure must not block the feed. */ }
                }
                launch {
                    val loader = coil3.SingletonImageLoader.get(context)
                    val width = context.resources.displayMetrics.widthPixels.coerceIn(640, 1280)
                    kotlinx.coroutines.coroutineScope {
                        cards.drop(2).forEach { card -> launch {
                            val artwork = dev.PLACEHOLDER.app.model.videoArtworkUrl(card.thumbnailUrl) ?: return@launch
                            try {
                                loader.execute(coil3.request.ImageRequest.Builder(context).data(artwork)
                                    .memoryCacheKey(artwork).size(width, width * 9 / 16).build())
                            } catch (cancelled: kotlinx.coroutines.CancellationException) { throw cancelled }
                            catch (_: Exception) { /* A missing cover must not block startup. */ }
                        } }
                    }
                }
            }
        }
    }
    val entrance = remember(screen, rouletteEntrance) {
        androidx.compose.animation.core.Animatable(if (screen == "player" && rouletteEntrance) 0f else 1f)
    }
    LaunchedEffect(screen, rouletteEntrance) {
        if (screen == "player" && rouletteEntrance) entrance.animateTo(1f,
            tween(300, easing = androidx.compose.animation.core.FastOutSlowInEasing))
    }
    val saved = if (accountState.nativeSession && accountState.title != null) accountState.collections["WL"]?.videos.orEmpty() else localSaved
    val localPendingSaves by model.pendingSaves.collectAsStateWithLifecycle()
    val pendingSaves = if (accountState.nativeSession && accountState.title != null) accountState.pendingSaves else localPendingSaves
    val savedIds = remember(saved, pendingSaves) {
        pendingSavedIds(saved.mapTo(hashSetOf()) { it.id }, pendingSaves)
    }
    val saveVideo: (VideoItem) -> Unit = { video ->
        if (accountState.nativeSession && accountState.title != null) account.toggleWatchLater(video) else model.toggleSaved(video)
    }
    LaunchedEffect(playback.video?.id, accountState.sessionVersion, accountState.canUseAccount, accountState.busy) {
        if (playback.video != null && accountState.canUseAccount && accountState.nativeSession) {
            account.loadCollection("WL")
            account.loadCollection("LL")
        }
    }
    val displayedFollows = remember(follows, accountState.title, accountState.subscriptions) {
        val remote = accountState.subscriptions.map { (id, title) ->
            FollowRecord("https://www.youtube.com/channel/$id", title)
        }
        if (accountState.title != null) remote else follows
    }
    val followedUrls = remember(displayedFollows) { displayedFollows.map { it.channelUrl } }
    val waitingRouletteSubscriptions = !incognito && accountState.canUseAccount && !accountState.subscriptionsReady
    val subscriptionRoulette = state.homeCategory == "Rulet" && !incognito && (followedUrls.isNotEmpty() || waitingRouletteSubscriptions)
    val playlists by library.playlists.collectAsStateWithLifecycle()
    val visibleDetailUrl = if (screen == "player") backStack.lastOrNull().orEmpty() else detailUrl
    val localPlaylist = if (visibleDetailUrl == "local-favorites") {
        playlists.firstOrNull { it.id == visibleDetailUrl }?.copy(name = tr("ui_8e10a122ad8c"))
            ?: PlaylistRecord("local-favorites", tr("ui_8e10a122ad8c"), 0)
    } else playlists.firstOrNull { it.id == visibleDetailUrl }
    val notifications by library.notifications.collectAsStateWithLifecycle()
    val libraryMessage by library.message.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val online = NetworkNotice(snackbar, model.playback, showNotice = dev.PLACEHOLDER.app.networkNoticeNeeded(screen,
        opening.offlinePath != null || model.playback.status.value.offline), onConnectionChanged = hub::setNetworkAvailable)
    LaunchedEffect(model) { model.saveFailures.collect { snackbar.showSnackbar(it) } }
    LaunchedEffect(accountState.message) {
        if (online && !showAccount && commentsUrl == null) {
            accountState.message?.let { snackbar.showSnackbar(it) }
        }
    }
    val scope = rememberCoroutineScope()
    var searchFocusRequest by remember { androidx.compose.runtime.mutableIntStateOf(0) }
    val browserError = {
        scope.launch { snackbar.showSnackbar(tr("ui_ae447a40bd72")) }
        Unit
    }
    val localName = localProfileName()
    val localPhoto = localProfilePhoto()
    val requestLike: (VideoItem) -> Unit = {
        if (accountState.canUseAccount) account.toggleLike(it.id, it)
        else if (accountState.title == null && localName.isNotBlank()) library.toggleFavorite(it)
        else pendingAccountUrl = model.normalizedLink(it.url)
    }
    val requestComments: (VideoItem) -> Unit = { video ->
        if (video.isLive || (model.playback.currentPlan?.video?.id == video.id && model.playback.currentPlan?.isLive == true)) {
            liveChatVideo = video
        } else {
            commentFeedback = null
            commentsUrl = video.url
            hub.comments(video.url)
        }
    }
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    val screenStates = rememberSaveableStateHolder()
    fun changeScreen(destination: String) {
        val currentStatus = model.playback.status.value
        if (screen == "player" && destination != "player" && discardUnstartedVideo(opening.loading,
                opening.error != null || currentStatus.error != null, currentStatus.buffering, currentStatus.hasVideoFrame)) model.stop()
        if (destination != "player") rouletteEntrance = false
        if (destination != "player") miniOrigin = null
        if (screen == "shorts" && destination != "shorts") model.leaveShorts()
        if (screen == "home" && destination != "home" && destination != "shorts") {
            model.cancelShortPreparation()
        }
        screen = primaryDestination(destination)
    }
    fun navigate(destination: String, detail: String = "") {
        if (destination == screen && detail == detailUrl) return
        backStack = ArrayList(backStack.takeLast(30) + listOf(screen, detailUrl))
        changeScreen(destination)
        detailUrl = detail
    }
    val homeScrolls = remember { mutableMapOf<String, androidx.compose.foundation.lazy.LazyListState>() }
    var lastHomeTap by remember { androidx.compose.runtime.mutableLongStateOf(0L) }
    var homeScrollJob by remember { mutableStateOf<kotlinx.coroutines.Job?>(null) }
    fun selectTab(destination: String) {
        if (screen == destination) {
            if (destination == "home") {
                val now = android.os.SystemClock.elapsedRealtime()
                if (now - lastHomeTap < 350 || homeScrollJob?.isActive == true) return
                lastHomeTap = now
                val scroll = homeScrolls.getOrPut(state.homeCategory) { androidx.compose.foundation.lazy.LazyListState() }
                when (dev.PLACEHOLDER.app.homeTapAction(scroll.firstVisibleItemIndex, scroll.firstVisibleItemScrollOffset,
                    state.homeRefreshing || accountState.homeRefreshing, scroll.isScrollInProgress)) {
                    dev.PLACEHOLDER.app.HomeTapAction.TOP -> homeScrollJob = scope.launch {
                        if (scroll.firstVisibleItemIndex > 8) scroll.scrollToItem(8)
                        scroll.animateScrollToItem(0)
                    }
                    dev.PLACEHOLDER.app.HomeTapAction.REFRESH -> if (usesAllFeed && !incognito && accountState.canUseAccount && accountState.nativeSession)
                        account.loadHome(refresh = true) else hub.feed(refresh = true)
                    else -> Unit
                }
            }
            return
        }
        backStack = if (destination == "home") arrayListOf() else arrayListOf("home", "")
        changeScreen(destination)
        detailUrl = ""
    }
    val togglePrivate = {
        scope.launch {
            if (!library.historyRecording.incognito.value) {
                library.historyRecording.setIncognito(true)
                hub.clearHomeMemory()
                model.clearPrivatePlayback()
                search.clearSession(); input = ""; showAccount = false
                selectTab("home")
                hub.feed()
            } else {
                model.clearPrivatePlayback()
                library.historyRecording.setIncognito(false)
                hub.clearHomeMemory()
                search.clearSession(); input = ""; showAccount = false
                selectTab("home")
            }
        }
        Unit
    }
    val permission =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) notificationChannel?.let { library.followNotifications(it, true) }
            notificationChannel = null
        }
    val open: (VideoItem) -> Unit = { video ->
        searchFocusRequest = 0
        rouletteEntrance = screen == "home" && state.homeCategory == "Rulet"
        focus.clearFocus()
        keyboard?.hide()
        fullscreen = false
        navigate("player")
        model.open(video.url, preview = video)
    }
    val submit: (String) -> Unit = { value ->
        if (value.isNotBlank()) {
            searchFocusRequest = 0
            input = value.trim().take(2000)
            focus.clearFocus()
            keyboard?.hide()
            val link = input.takeIf(VideoAddress::looksLikeLink)?.let(VideoAddress::playbackLink)
            if (link != null) {
                navigate("player")
                model.openLink(link)
            } else {
                navigate("search")
                search.search(input)
            }
        }
    }
    val channel: (String) -> Unit = { url ->
        hub.channel(url, refresh = false)
        navigate("channel", url)
    }
    val playlist: (
        String,
    ) -> Unit = { url ->
        navigate("playlist", url)
    }
    val playAll: (List<VideoItem>, Boolean) -> Unit = { videos, shuffle ->
        if (videos.isNotEmpty()) {
            navigate("player")
            model.playAll(videos, shuffle = shuffle)
        }
    }
    val download: (VideoItem) -> Unit = { video -> downloadVideo = video }
    fun enqueueDownload(video: VideoItem, height: Int, audio: Boolean, subtitles: Boolean) {
        library.download(video, height, audio, subtitles) { }
    }

    downloadVideo?.let { video ->
        DownloadQualitySheet(
            video = video,
            load = { library.downloadQualities(video, model.playback.currentPlan) },
            dismiss = { downloadVideo = null },
            confirm = { height, audio, subtitles ->
                downloadVideo = null
                enqueueDownload(video, height, audio, subtitles)
            },
        )
    }
    val videoActions: (VideoItem) -> List<Pair<String, () -> Unit>> = { video ->
        listOf(
            "Sıraya ekle" to { model.playback.enqueue(video) },
            "Listeye ekle" to { chooseList = video },
            (if (accountState.canUseAccount) tr("ui_86145fbd1098") else tr("ui_4be185ad39d1")) to { requestLike(video) },
            "İndir" to { download(video) },
        ) + if (screen == "accountPlaylist" && detailUrl != "LL" && accountState.nativeSession) listOf(
            "Bu listeden kaldır" to { account.removeFromAccountPlaylist(detailUrl, video.id); Unit },
        ) else emptyList()
    }
    fun hideRecommendation(key: String, message: String) {
        scope.launch {
            if (hub.setRecommendationHidden(key, true) && snackbar.showSnackbar(
                    message, actionLabel = tr("ui_78f0bc80e2b8"),
                ) == SnackbarResult.ActionPerformed
            ) hub.setRecommendationHidden(key, false)
        }
    }
    val recommendationActions: (VideoItem) -> List<Pair<String, () -> Unit>> = { video ->
        buildList {
            add("İlgilenmiyorum" to { hideRecommendation(video.recommendationVideoKey, tr("ui_a98b94fbbf9f")) })
            video.recommendationChannelKey?.let { key ->
                add("Kanalı önerme" to { hideRecommendation(key, tr("ui_152de56baabb")) })
            }
        }
    }
    val card: @Composable (VideoItem) -> Unit = { video ->
        val avatar = state.cardAvatars[video.channelUrl] ?: video.channelAvatarUrl
            ?: state.subscriptionAvatars[video.channelUrl]
            ?: video.channelUrl?.substringAfterLast('/')?.let { accountState.subscriptionAvatars[it] }
        LaunchedEffect(video.channelUrl, avatar) { if (avatar.isNullOrBlank()) hub.cardAvatar(video) }
        VideoCard(
            video.copy(channelAvatarUrl = avatar),
            {
                val entries = when (screen) {
                    "playlist" -> state.playlistVideos
                    "localPlaylist" -> library.playlistVideos.value
                    "accountPlaylist" -> accountState.collections[detailUrl]?.videos.orEmpty()
                    else -> emptyList()
                }
                val index = entries.indexOfFirst { it.id == video.id }
                if (index >= 0) { navigate("player"); model.playAll(entries, index) } else open(video)
            },
            onSave = { saveVideo(video) },
            isSaved = video.id in savedIds,
            onChannel = {
                video.channelUrl?.let(channel)
                    ?: submit(video.channel)
            },
            actions = if (screen == "home") videoActions(video) + recommendationActions(video)
            else videoActions(video),
            onAvatarError = { hub.cardAvatar(video) },
            preview = if (video.isLive) null else ({ VideoClipPreview(video, model) }),
        )
    }
    val row: @Composable (VideoItem) -> Unit = { video ->
        VideoRow(
            video,
            {
                val entries = when (screen) {
                    "playlist" -> state.playlistVideos
                    "localPlaylist" -> library.playlistVideos.value
                    "accountPlaylist" -> accountState.collections[detailUrl]?.videos.orEmpty()
                    else -> emptyList()
                }
                val index = entries.indexOfFirst { it.id == video.id }
                if (index >= 0) { navigate("player"); model.playAll(entries, index) } else open(video)
            },
            onSave = { saveVideo(video) },
            isSaved = video.id in savedIds,
            onChannel = {
                video.channelUrl?.let(channel)
                    ?: submit(video.channel)
            },
            actions = videoActions(video),
            preview = if (video.isLive) null else ({ VideoClipPreview(video, model) }),
        )
    }
    LaunchedEffect(online, homeRefreshRequest, screen, detailUrl, state.homeCategory, followedUrls, accountState.subscriptionsReady, accountState.title, accountState.nativeSession, accountState.sessionVersion, accountState.restoring, accountState.canUseAccount, incognito) {
        if (screen == "home" && (!online || accountState.restoring && !incognito)) return@LaunchedEffect
        when (screen) {
            "home" -> {
                if (subscriptionRoulette) return@LaunchedEffect
                if (homeRefreshRequest == 0) return@LaunchedEffect
                val refresh = homeRefreshRequest > refreshedHomeRequest
                if (refresh) {
                    refreshedHomeRequest = homeRefreshRequest
                    hub.invalidateHomeCategories()
                }
                if (!incognito && accountState.canUseAccount && accountState.nativeSession && usesAllFeed)
                    account.loadHome(refresh = refresh)
                else if (refresh) hub.feed(refresh = true) else hub.ensureFeed()
            }
            "channel" -> hub.channel(detailUrl, refresh = false)
            "playlist" -> hub.playlist(detailUrl, refresh = false)
            "localPlaylist" -> library.loadPlaylist(detailUrl)
        }
    }
    LaunchedEffect(screen, state.homeCategory, followedUrls, incognito, accountState.libraryAccountId, waitingRouletteSubscriptions) {
        if (screen == "home" && state.homeCategory == "Rulet" && !waitingRouletteSubscriptions)
            hub.roulette(if (incognito) emptyList() else followedUrls)
    }
    LaunchedEffect(screen, accountState.homeError, accountState.home.isNullOrEmpty(), accountState.homeLoading) {
        if (screen == "home" && usesAllFeed && !subscriptionRoulette && !accountState.restoring &&
            accountState.canUseAccount && accountState.nativeSession && accountState.home.isNullOrEmpty() &&
            accountState.homeError != null && !accountState.homeLoading) hub.ensureFeed()
    }
    LaunchedEffect(screen, detailUrl, accountState.sessionVersion, accountState.busy, accountState.canUseAccount) {
        if (screen == "accountPlaylist") account.loadCollection(detailUrl)
    }
    LaunchedEffect(Unit) {
        model.cancelShortPreparation()
        if (screen == "shorts" && state.channelVideos.isEmpty()) {
            val previousChannel = backStack.chunked(2).lastOrNull { it.firstOrNull() == "channel" }
            screen = if (previousChannel != null) "channel" else "home"
            detailUrl = previousChannel?.getOrNull(1).orEmpty()
            backStack = ArrayList(backStack.dropLast(2))
        }
        if (screen != primaryDestination(screen)) { screen = primaryDestination(screen); detailUrl = "" }
        backStack = ArrayList(backStack.chunked(2).flatMap { route ->
            listOf(primaryDestination(route.first()), route.getOrElse(1) { "" }.takeIf { primaryDestination(route.first()) == route.first() }.orEmpty())
        })
    }
    LaunchedEffect(screen, foreground) { hub.setHomeVisible(foreground && screen == "home") }
    LaunchedEffect(accountState.libraryAccountId, accountState.title, accountState.nativeSession, incognito) {
        hub.setFeedOwner("${accountState.libraryAccountId ?: accountState.title.orEmpty()}:${accountState.nativeSession}:$incognito",
            !usesAllFeed || incognito || !accountState.canUseAccount || !accountState.nativeSession)
    }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { hub.setHomeVisible(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_START) { foreground = true; account.refreshIfStale(); hub.setHomeVisible(screen == "home") }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { foreground = false; hub.setHomeVisible(false) }
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { model.cancelShortPreparation() }
    LaunchedEffect(screen, followedUrls) {
        if (screen ==
            "subscriptions"
        ) {
            hub.subscriptions(followedUrls)
        }
    }
    LaunchedEffect(libraryMessage) {
        libraryMessage?.let {
            snackbar.showSnackbar(it)
            library.clearMessage()
        }
    }
    LaunchedEffect(playerRequest, externalVideoUrl) {
        if (playerRequest > 0) {
            navigate("player")
            externalVideoUrl?.let(model::openLink)
        }
    }
    val immersive = fullscreen && screen == "player" && playback.video != null && !pip
    val window = LocalActivity.current?.window
    val lightBars = MaterialTheme.colorScheme.surface.luminance() > 0.5f
    val darkVideoChrome = screen == "shorts" || screen == "player"
    LaunchedEffect(window, lightBars, screen) {
        window?.let {
            WindowCompat.getInsetsController(it, it.decorView).apply {
                isAppearanceLightStatusBars = lightBars && !darkVideoChrome
                isAppearanceLightNavigationBars = lightBars && screen != "shorts"
            }
        }
    }
    val videoAspectRatio by remember(model) { model.playback.status.map { it.aspectRatio }.distinctUntilChanged() }
        .collectAsStateWithLifecycle(16f / 9f)
    FullscreenMode(immersive, isPortraitVideo(videoAspectRatio))
    LaunchedEffect(opening.error, playback.error) {
        if (opening.error != null ||
            playback.error != null
        ) {
            fullscreen = false
        }
    }
    val back: () -> Unit = {
        if (immersive) {
            fullscreen = false
        } else {
            val target = backStack.getOrNull(backStack.size - 2) ?: "home"
            changeScreen(target)
            detailUrl = backStack.lastOrNull().orEmpty()
            backStack = ArrayList(backStack.dropLast(2))
        }
    }
    BackHandler(screen != "home", back)
    if (pip) {
        PlayerContent(
            model.playback,
            playback.video?.id in savedIds,
            { playback.video?.let(saveVideo) },
            model::quality,
            fullscreen = immersive,
            onFullscreen = { fullscreen = false },
            onBack = back,
        )
        return
    }
    val backgroundRoute = playerBackgroundRoute(screen, detailUrl, backStack)
    val backgroundScreen = backgroundRoute.first
    val backgroundDetail = backgroundRoute.second
    WatchHistoryProvider(library, !incognito) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        CompositionLocalProvider(dev.PLACEHOLDER.app.ui.component.LocalCoverPrefetchEnabled provides (foreground && screen != "player")) {
        Scaffold(containerColor = Color.Transparent, snackbarHost = {}, topBar = {
            if (backgroundScreen != "player" && backgroundScreen != "shorts") {
                AppToolbar(
                    backgroundScreen,
                    when (backgroundScreen) {
                        "home" -> if (incognito) tr("ui_f45ca7193ec9") else stringResource(R.string.app_name)
                        "subscriptions" -> tr("ui_504b5f17ba68")
                        "you" -> tr("ui_f422ba85db54")
                        "downloads" -> tr("ui_aedef1a1961a")
                        "channel" -> state.channel?.name ?: tr("ui_5ccfb11288bd")
                        "playlist" -> tr("ui_16cf970540a4")
                        "localPlaylist" -> localPlaylist?.name ?: tr("ui_16cf970540a4")
                        "accountPlaylist" -> accountState.playlists[backgroundDetail] ?: tr("ui_16cf970540a4")
                        "notifications" -> tr("ui_ef68bc829cbc")
                        else -> tr("ui_e3258c515ad0")
                    },
                    input, {
                        input = it
                        search.updateQuery(it)
                    }, { submit(input) }, submit, back,
                    { input = ""; search.beginSearch(); searchFocusRequest++; navigate("search") }, { showAccount = true }, { navigate("notifications") },
                    focusSearchRequest = searchFocusRequest,
                    privateMode = incognito,
                    profileName = accountState.title ?: localName,
                    profilePhoto = if (accountState.title != null) accountState.avatarUrl else localPhoto,
                )
            }
        }, bottomBar = {
            if (backgroundScreen != "player" && backgroundScreen != "shorts") {
                Column {
                    val activeTab = when {
                        backgroundScreen == "downloads" -> "you"

                        primaryTabs.any { it.id == backgroundScreen } -> backgroundScreen

                        else -> backStack.chunked(2).lastOrNull { route ->
                            primaryTabs.any { it.id == route.firstOrNull() }
                        }?.firstOrNull()
                    }
                    BottomTabs(backgroundScreen, activeTab, appearance, ::selectTab)
                }
            }
        }) { padding ->
            androidx.compose.animation.Crossfade(backgroundScreen, animationSpec = tween(180), label = "screen fade") { displayedScreen ->
            screenStates.SaveableStateProvider(displayedScreen) {
                val backgroundScreen = displayedScreen
                val detailUrl = backgroundDetail
                val content = if (backgroundScreen == "shorts") Modifier
                else Modifier.wrapContentWidth().widthIn(max = 720.dp).fillMaxWidth()
                Box(Modifier.fillMaxSize().padding(androidx.compose.foundation.layout.PaddingValues(
                    start = padding.calculateStartPadding(androidx.compose.ui.platform.LocalLayoutDirection.current),
                    top = padding.calculateTopPadding(),
                    end = padding.calculateEndPadding(androidx.compose.ui.platform.LocalLayoutDirection.current))).then(content)) {
                    when (backgroundScreen) {
                        "home" -> if (!online) {
                            OfflineHome(onDownloads = { navigate("downloads") }, onSettings = {
                                context.openExternalSafely(Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS))
                            })
                        } else {
                            val accountHome = !incognito && accountState.canUseAccount && accountState.nativeSession && usesAllFeed
                            val homeSource = dev.PLACEHOLDER.app.homeContentSource(
                                accountState.restoring && !incognito && usesAllFeed, accountHome,
                                !accountState.home.isNullOrEmpty(), accountState.homeError != null, accountState.homeLoading)
                            val restoringHome = homeSource == dev.PLACEHOLDER.app.HomeContentSource.RESTORING
                            val useAccountHome = homeSource == dev.PLACEHOLDER.app.HomeContentSource.ACCOUNT
                            val extendAccount = !subscriptionRoulette && useAccountHome && accountState.homeExhausted
                            LaunchedEffect(extendAccount, accountState.sessionVersion) {
                                if (extendAccount) hub.ensureFeed()
                            }
                            val unfilteredSource = if (subscriptionRoulette) state.rouletteVideos else if (restoringHome) emptyList() else if (useAccountHome) (accountState.home.orEmpty() + if (extendAccount) state.feed else emptyList()).distinctBy(VideoItem::id) else state.feed
                            val source = remember(unfilteredSource, usesAllFeed, recommendationProfile, state.homeCategory) {
                                if (!usesAllFeed) unfilteredSource else {
                                    val profile = recommendationProfile ?: dev.PLACEHOLDER.app.data.repository.RecommendationProfile()
                                    val filtered = dev.PLACEHOLDER.app.data.repository.generalDiscoveryCandidates(
                                        dev.PLACEHOLDER.app.data.repository.generalFeedVideos(unfilteredSource, profile),
                                        dev.PLACEHOLDER.app.data.repository.generalRecommendationProfile(profile))
                                    if (state.homeCategory == "Rulet") filtered else dev.PLACEHOLDER.app.model.freshDiverseFeed(filtered)
                                }
                            }
                            val visibleFeed = remember(source, hiddenRecommendations, state.homeCategory) {
                                source.visibleRecommendations(hiddenRecommendations).filter { dev.PLACEHOLDER.app.data.repository.matchesRecommendationCategory(it, dev.PLACEHOLDER.app.homeFeedCategory(state.homeCategory)) }
                            }
                            val homeState = if (subscriptionRoulette) state.copy(feed = if (waitingRouletteSubscriptions) emptyList() else visibleFeed,
                                feedToken = null, homeExhausted = false, homeLoadFinished = state.rouletteLoaded,
                                loading = (state.loading - "home") + if (waitingRouletteSubscriptions || "roulette" in state.loading || !state.rouletteLoaded) setOf("home") else emptySet(),
                                errors = (state.errors - "home") + state.errors["roulette"]?.let { mapOf("home" to it) }.orEmpty())
                                else if (restoringHome) state.copy(feed = emptyList(), feedToken = null,
                                homeLoadFinished = false, homeExhausted = false, loading = state.loading + "home", errors = state.errors - "home")
                                else if (useAccountHome) state.copy(feed = visibleFeed,
                                feedToken = if (extendAccount) state.feedToken else accountState.homeToken,
                                homeRefreshing = accountState.homeRefreshing || (extendAccount && state.homeRefreshing),
                                homeExhausted = extendAccount && state.homeExhausted, homeLoadFinished = accountState.home != null || accountState.homeError != null,
                                loading = (state.loading - "home") + if (accountState.homeLoading || (accountState.home == null && accountState.homeError == null) || (extendAccount && "home" in state.loading)) setOf("home") else emptySet(),
                                errors = if (extendAccount) state.errors else (state.errors - "home") + accountState.homeError?.let { mapOf("home" to it) }.orEmpty())
                                else state.copy(feed = visibleFeed)
                            HomeFeed(homeState, history, { category ->
                                hub.selectHomeCategory(category, loadFeed =
                                    !(dev.PLACEHOLDER.app.homeFeedCategory(category) == "Tümü" && !incognito && accountState.canUseAccount && accountState.nativeSession))
                            }, {
                                if (subscriptionRoulette) hub.roulette(followedUrls, nextRound = true)
                                else if (accountHome) account.loadHome(refresh = true)
                                else hub.feed(refresh = true)
                            }, {
                                if (subscriptionRoulette) hub.roulette(followedUrls, nextRound = true)
                                else if (useAccountHome && !extendAccount) account.loadHome(more = true)
                                else hub.feed(more = true)
                            }, open,
                                { VideoClipPreview(it, model) }, card, hub::recordImpressions,
                                scrollState = homeScrolls.getOrPut(state.homeCategory) { androidx.compose.foundation.lazy.LazyListState() },
                                onAnchor = { hub.setHomeAnchor(state.homeCategory, it) },
                                watchedIds = if (incognito) emptySet() else accountState.history.orEmpty().mapTo(hashSetOf()) { it.id },
                                visible = foreground && screen == "home",
                                onRouletteRound = {
                                    if (subscriptionRoulette) hub.roulette(followedUrls, nextRound = true)
                                    else if (accountHome) account.loadHome(refresh = true) else hub.feed(refresh = true)
                                })
                        }

                        "shorts" -> ChannelShortsViewer(remember(state.channelVideos, state.channel?.avatarUrl) {
                            state.channelVideos.map { it.copy(channelAvatarUrl = it.channelAvatarUrl ?: state.channel?.avatarUrl) }
                        }, detailUrl, model, back,
                            { hub.channelTab("shorts", true) }, state.channelToken != null && "channel" !in state.loading,
                            requestLike, requestComments, saveVideo, savedIds, screen == "shorts")
                        "search" -> {
                            val result by search.state.collectAsStateWithLifecycle()
                            SearchFeed(
                                result, input, submit, search::setFilter,
                                search::loadMore, search::retry, channel, playlist, card, search::removeRecentSearch,
                            )
                        }

                        "channel" -> {
                            val current = state.channel
                            val follow = follows.firstOrNull { it.channelUrl == current?.url }
                            ChannelFeed(
                                state, follow != null, follow?.notificationsEnabled == true,
                                {
                                    current?.let {
                                        if (follow ==
                                            null
                                        ) {
                                            library.follow(it.url, it.name)
                                        } else {
                                            library.unfollow(it.url)
                                        }
                                    }
                                },
                                {
                                    current?.let { info ->
                                        if (follow?.notificationsEnabled ==
                                            true
                                        ) {
                                            library.followNotifications(info.url, false)
                                        } else if (Build.VERSION.SDK_INT >=
                                            33
                                        ) {
                                            notificationChannel = info.url
                                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                        } else {
                                            library.followNotifications(info.url, true)
                                        }
                                    }
                                }, {
                                    hub.channelTab(it)
                                }, {
                                    hub.channelTab(state.channelTab, true)
                                }, { if (state.channelTab == "posts") hub.channelTab("posts") else hub.channel(detailUrl, refresh = true) }, card,
                                accountSubscription = current?.id?.takeIf { accountState.title != null }
                                    ?.let { it in accountState.subscriptions },
                                accountBusy = accountState.busy || accountState.gmsConsentRequired || (!accountState.subscriptionsReady && current?.id !in accountState.subscriptions),
                                onAccountSubscription = {
                                    current?.id?.let { id ->
                                        account.setSubscribed(id, current.name, id !in accountState.subscriptions)
                                    }
                                },
                                communityComments = { hub.communityComments(it) },
                                openShort = { video -> navigate("shorts", video.id) },
                            )
                        }

                        "playlist" -> PublicPlaylistFeed(state, { shuffle ->
                            playAll(state.playlistVideos, shuffle)
                        }, { hub.playlist(detailUrl, true) }, { hub.playlist(detailUrl) }, row)

                        "subscriptions" -> SubscriptionsFeed(displayedFollows, state, channel, {
                            if (accountState.canUseAccount) account.refreshSubscriptions()
                            hub.subscriptions(followedUrls, true)
                        }, card, accountState.subscriptionsError, accountState.title != null && accountState.busy, hub::subscriptionAvatar, accountState.subscriptionAvatars)

                        "you", "downloads" -> LibraryRoute(
                            if (backgroundScreen == "downloads") 3 else requestedLibraryTab,
                            library, history, localSaved, row, { showAccount = true },
                            { record ->
                                navigate("localPlaylist", record.id)
                            },
                            {
                                listName = ""
                                newList = true
                            }, {
                                editList = it
                                listName = it.name
                            }, {
                                deleteList =
                                    it
                            },
                            { clearHistory = true }, { id ->
                                library.openDownload(id) { video, path ->
                                    navigate("player")
                                    model.openOffline(video, path)
                                }
                            }, accountState, account::sync, account, { id -> navigate("accountPlaylist", id) }, creatingPlaylist = newList, requestKey = libraryRequestKey,
                        )

                        "localPlaylist" -> {
                            val videos by library.playlistVideos.collectAsStateWithLifecycle()
                            LocalPlaylistFeed(
                                localPlaylist?.name.orEmpty(),
                                videos,
                                { shuffle -> playAll(videos, shuffle) },
                                { from, to ->
                                    localPlaylist?.let { library.movePlaylistVideo(it.id, from, to) }
                                },
                                { video ->
                                    localPlaylist?.let { library.removeFromPlaylist(it.id, video) }
                                },
                                row,
                            )
                        }
                        "accountPlaylist" -> AccountPlaylistScreen(
                            accountState.playlists[detailUrl] ?: tr("ui_16cf970540a4"),
                            accountState.collections[detailUrl] ?: dev.PLACEHOLDER.app.AccountCollection(), row,
                            { shuffle -> playAll(accountState.collections[detailUrl]?.videos.orEmpty(), shuffle) },
                            { account.loadCollection(detailUrl, refresh = true) },
                            { account.loadCollection(detailUrl, more = true) },
                        )

                        "notifications" -> NotificationsFeed(notifications) { item ->
                            library.action {
                                library.library.markNotificationRead(item.id)
                                library.library.downloadVideo(item.videoId)?.let(open)
                            }
                        }

                        "settings" -> SettingsScreen(
                            model.playback, library, appearance, onAppearanceChange,
                            hiddenRecommendations.size, hub::clearRecommendationFeedback,
                            search::clearRecentSearches,
                        ) { showAccount = true }
                    }
                }
            }
            }
        }
        }
        if (screen !in listOf("player", "shorts") && playback.video != null && !opening.loading &&
            opening.error == null && playback.error == null && !playback.starting && model.playback.status.value.video != null) {
            FloatingMiniPlayer(model.playback, { frame ->
                miniOrigin = frame
                navigate("player")
            }, model::stop)
        }
        if (screen == "player") {
            val insets = WindowInsets.systemBarsIgnoringVisibility.asPaddingValues()
            val top by androidx.compose.animation.core.animateDpAsState(if (immersive) 0.dp else insets.calculateTopPadding(), tween(240), label = "player top inset")
            val bottom by androidx.compose.animation.core.animateDpAsState(if (immersive) 0.dp else insets.calculateBottomPadding(), tween(240), label = "player bottom inset")
            Box(Modifier.fillMaxSize().padding(top = top, bottom = bottom).graphicsLayer {
                val progress = entrance.value
                scaleX = 0.68f + 0.32f * progress
                scaleY = 0.68f + 0.32f * progress
                alpha = 0.35f + 0.65f * progress
            }) {
                if (opening.loading) {
                    PlayerLoading(
                    preview = opening.preview,
                    back = back,
                    onLike = requestLike,
                    onComments = requestComments,
                    saved = opening.preview?.let { it.id in savedIds } == true,
                    showDownload = opening.offlinePath == null,
                    onSave = saveVideo,
                    onDownload = download,
                    onAddToPlaylist = { chooseList = it },
                    onSearchChannel = submit,
                    onOpenChannel = channel,
                    )
                } else {
                    Column(Modifier.fillMaxSize()) {
                        val failedSelection = opening.error != null &&
                        opening.url != playback.video?.url
                        if ((playback.video == null || failedSelection) && opening.error == null && playback.error == null) {
                            IconButton(back) { Icon(WiIcons.Back, tr("ui_4928cfc92f64")) }
                        }
                        val playbackError = opening.error ?: playback.error
                        val failure: (@Composable () -> Unit)? = if (playbackError != null) { {
                            PlaybackErrorScreen(playbackError, opening.unavailable, model::retryOpen, back,
                                issue = opening.issue,
                                official = (opening.url ?: playback.video?.url)?.let { url -> ({ context.openWebLink(url) }) },
                                networkSettings = { context.openExternalSafely(Intent(android.provider.Settings.ACTION_WIRELESS_SETTINGS)) },
                                lowerQuality = if (720 in model.playback.currentPlan?.availableHeights.orEmpty()) ({ model.quality(dev.PLACEHOLDER.app.model.VideoQuality.P720) }) else null)
                        } } else null
                        if (failure != null && (failedSelection || playback.video == null)) {
                            val preview = opening.preview
                            PlayerLoading(preview, back, requestLike, requestComments,
                                saved = preview?.id in savedIds, showDownload = opening.offlinePath == null,
                                onSave = saveVideo, onDownload = download, onAddToPlaylist = { chooseList = it },
                                onSearchChannel = submit, onOpenChannel = channel,
                                playbackFailure = failure, relatedVideos = state.feed, onOpenVideo = open)
                        }
                        if (playback.video == null && !opening.loading &&
                        opening.error == null
                        ) {
                            EmptyPanel(
                            tr("ui_5165a3a064e6"),
                            tr("ui_bff4ec6d951a"),
                            )
                        }
                        val related = remember(state.feed, history) { state.feed + history }
                        if (!failedSelection && playback.video != null) {
                            PlayerContent(
                            model.playback, playback.video?.id in savedIds,
                            { playback.video?.let(saveVideo) }, model::quality,
                            playbackFailure = failure,
                            fullscreen = immersive,
                            expandFrom = miniOrigin,
                            onFullscreen = { fullscreen = !fullscreen }, onBack = back,
                            relatedVideos = related,
                            hiddenRecommendations = hiddenRecommendations,
                            recommendationActions = { next -> listOf("Sıraya ekle" to { model.playback.enqueue(next) },
                                (if (next.id in savedIds) tr("ui_93a71d43a7d3") else tr("ui_05fa4daffc06")) to { saveVideo(next) }) + recommendationActions(next) },
                            onOpenVideo = open,
                            onSearchChannel = submit,
                            onOpenChannel = channel,
                            onDownload = download, onAddToPlaylist = {
                                chooseList = it
                            },
                            onComments = requestComments,
                            onLike = requestLike,
                            )
                        }
                    }
                }
            }
        }
        if (!immersive) SystemNavigationBackdrop()
        SnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter)
            .navigationBarsPadding().imePadding()
            .padding(bottom = if (screen == "player") 12.dp else 88.dp)) { data ->
            Surface(Modifier.padding(horizontal = 16.dp, vertical = 8.dp).fillMaxWidth(),
                shape = RoundedCornerShape(18.dp), color = if (data.visuals is NetworkSnackbar) Color(0xFF303134) else MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = if (data.visuals is NetworkSnackbar) Color.White else MaterialTheme.colorScheme.onSurface, shadowElevation = 6.dp) {
                Row(Modifier.padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.CenterVertically) {
                    Text(dev.PLACEHOLDER.app.common.UiText.source(data.visuals.message), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
                    data.visuals.actionLabel?.let { label ->
                        TextButton({ data.performAction() }) { Text(dev.PLACEHOLDER.app.common.UiText.source(label), color = MaterialTheme.colorScheme.onSurface) }
                    }
                    if (data.visuals.withDismissAction) IconButton({ data.dismiss() }) { Icon(WiIcons.Close, tr("ui_9e6ecd59558f")) }
                }
            }
        }
    }
    }
    liveChatVideo?.takeUnless { showAccount }?.let { video ->
        LiveChatSheet(video, account, accountState, { liveChatVideo = null }, { showAccount = true })
    }
    state.communitySelected?.takeUnless { showAccount }?.let { post ->
        val discussion = state.communityDiscussion
        key(post.id) {
            CommentsSheet(
                state = state.copy(comments = discussion?.page?.items.orEmpty(), commentsToken = discussion?.page?.nextPageToken,
                    replies = emptyList(), repliesToken = null,
                    loading = (state.loading - "comments") + if ("community-comments" in state.loading) setOf("comments") else emptySet(),
                    errors = (state.errors - "comments") + (state.errors["community-comments"]?.let { mapOf("comments" to it) } ?: emptyMap())),
                session = accountState, feedback = null, readOnly = true, allowReplies = false,
                link = "https://www.youtube.com/post/${post.id}", translate = account::translateComment,
                dismiss = hub::closeCommunityComments, more = { hub.communityComments(post, true) },
                retry = { hub.communityComments(post) }, replies = { _, _ -> }, connect = { }, post = { _, _, _ -> },
                author = { hub.closeCommunityComments(); channel(it) },
            )
        }
    }
    commentsUrl?.takeUnless { showAccount }?.let { url ->
        LaunchedEffect(url, accountState.handle, accountState.canUseAccount) { account.resolveCommentAuthor() }
        key(url) {
            CommentsSheet(
                state = state,
                session = accountState,
                feedback = commentFeedback,
                dismiss = { commentsUrl = null },
                more = { hub.comments(url, true) },
                replies = hub::replies,
                connect = { showAccount = true },
                retry = { hub.comments(url) },
                post = { _, draft, onPosted ->
                    VideoAddress.id(url)?.let { account.postComment(it, draft) { posted ->
                        hub.addPostedComment(posted)
                        onPosted()
                        commentFeedback = tr("ui_f9caa866d7f2")
                    } }
                },
                author = {
                    commentsUrl = null
                    channel(it)
                },
                link = url,
                seek = { position -> model.playback.controller.value?.seekTo(position) },
                translate = account::translateComment,
                operation = { comment, kind, text, done ->
                    if (!accountState.canUseAccount) showAccount = true else VideoAddress.id(url)?.let { id ->
                        account.commentInteraction(id, comment, kind, text) {
                            when (kind) {
                                dev.PLACEHOLDER.app.CommentOperation.DELETE -> hub.changeComment(comment.id, remove = true)
                                dev.PLACEHOLDER.app.CommentOperation.EDIT -> hub.changeComment(comment.id, text = text)
                                else -> Unit
                            }
                            commentFeedback = tr("community_action_done")
                            done()
                        }
                    }
                },
            )
        }
    }
    if (accountState.restartOffered && !accountState.busy) {
        AlertDialog(
            onDismissRequest = { account.finishConnection(reopen = false) },
            title = { Text(tr("ui_0d7c287f8905")) },
            text = { Text(tr("ui_c49efa72e340")) },
            confirmButton = {
                TextButton({
                    account.finishConnection(reopen = true)
                    reopenApp()
                }) { Text(tr("ui_fc1374ee8bc4")) }
            },
            dismissButton = {
                TextButton({ account.finishConnection(reopen = false) }) { Text(tr("ui_88cedbc53a9b")) }
            },
        )
    }
    if (showAccount) {
        AccountSheet(library, account, { showAccount = false }, {
            showAccount = false
            navigate("settings")
        }, browserError, togglePrivate, openLibrary = { page ->
            requestedLibraryTab = page; libraryRequestKey++
            navigate(if (page == 3) "downloads" else "you")
        })
    }
    pendingAccountUrl?.let { url ->
        AlertDialog(
            onDismissRequest = { pendingAccountUrl = null },
            title = { Text(tr("ui_d6ec65d099b1")) },
            text = { Text(when {
                accountState.canUseAccount -> tr("ui_a97910e63131")
                accountState.gmsConsentRequired -> tr("ui_f1458a3c05ad")
                else -> tr("ui_944f4ad3abe9")
            }) },
            confirmButton = {
                TextButton({
                    pendingAccountUrl = null
                    if (accountState.canUseAccount) VideoAddress.id(url)?.let { account.toggleLike(it) }
                    else showAccount = true
                }, enabled = !accountState.busy) {
                    Text(when {
                        accountState.canUseAccount -> tr("ui_0190532b0f40")
                        accountState.gmsConsentRequired -> tr("ui_7868317dc39e")
                        else -> tr("ui_9e7dc70dd1bb")
                    })
                }
            },
            dismissButton = { TextButton({ pendingAccountUrl = null }) { Text(tr("ui_14d2482077ea")) } },
        )
    }
    chooseList?.takeUnless { newList }?.let { video ->
        LaunchedEffect(video.id, accountState.title, accountState.canUseAccount, accountState.busy) {
            if (accountState.canUseAccount && !accountState.playlistsLoading && !accountState.playlistsReady && accountState.playlistsError == null) account.loadPlaylists()
        }
        ModalBottomSheet(onDismissRequest = { chooseList = null }) {
            LazyColumn(contentPadding = PaddingValues(bottom = 128.dp)) {
                item { SectionTitle(tr("ui_f42ee0b2d3eb")) }
                if (accountState.canUseAccount) {
                    item { SectionTitle(tr("ui_6faf8f845a08")) }
                    if (accountState.playlists.isEmpty() && accountState.playlistsLoading && accountState.playlistsError == null) {
                        items(3) { PlaylistSkeleton() }
                    } else if (accountState.playlists.isEmpty()) {
                        item {
                            TextButton(account::loadPlaylists, enabled = !accountState.playlistsLoading) {
                                Text(if (accountState.playlistsLoading) tr("ui_df19de30a5ee") else tr("ui_3f8dc059666f"))
                            }
                        }
                    }
                    items(accountState.playlists.entries.toList(), key = { "account:${it.key}" }) { (id, name) ->
                        ListItem(
                            headlineContent = { Text(name) },
                            modifier = Modifier.clickable(enabled = !accountState.busy) {
                                account.addToPlaylist(id, video.id) { chooseList = null }
                            },
                        )
                    }
                    if (accountState.playlistsLoadingMore) items(2) { PlaylistSkeleton() }
                    item { PlaylistNextPage(accountState.playlistsToken, accountState.playlistsLoading, accountState.playlistsError != null, account::morePlaylists) }
                    item { SectionTitle(tr("ui_8653814c92a2")) }
                }
                items(playlists, key = { "local:${it.id}" }) { list ->
                    ListItem(
                        headlineContent = {
                            Text(list.name)
                        },
                        leadingContent = {
                            Icon(Icons.Outlined.PlaylistAdd, null)
                        },
                        modifier = Modifier.clickable {
                            library.addToPlaylist(list.id, video)
                            chooseList =
                                null
                        },
                    )
                }
                item {
                    TextButton({
                        listName = ""
                        newList = true
                    }) {
                        Icon(Icons.Outlined.Add, null)
                        Text(tr("ui_74112cd34c88"))
                    }
                    Spacer(Modifier.height(24.dp))
                }
            }
        }
    }
    if (newList) CreatePlaylistSheet(accountState.title != null && accountState.nativeSession,
        accountState.busy, accountState.message, { newList = false }) { title, privacy ->
        if (accountState.title != null && accountState.nativeSession) {
            account.createAccountPlaylist(title, privacy, chooseList) { newList = false; chooseList = null }
        } else {
            library.createAndAdd(title, chooseList)
            newList = false
            chooseList = null
        }
    }
    if (editList != null) {
        AlertDialog(
            onDismissRequest = {
                newList = false
                editList = null
            },
            title = {
                Text(
                    if (editList ==
                        null
                    ) {
                        tr("ui_38200c57c7f9")
                    } else {
                        tr("ui_9586d96a8187")
                    },
                )
            },
            text = {
                OutlinedTextField(listName, {
                    listName = it.take(100)
                }, label = { Text(tr("ui_48d9bb0b14be")) }, singleLine = true)
            },
            confirmButton = {
                TextButton({
                    editList?.let { library.renamePlaylist(it.id, listName) }
                        ?: library.createAndAdd(listName, chooseList)
                    newList = false
                    editList = null
                    chooseList =
                        null
                }, enabled = listName.isNotBlank()) { Text(tr("ui_b809440772a6")) }
            },
            dismissButton = {
                TextButton({
                    newList = false
                    editList = null
                }) { Text(tr("ui_14d2482077ea")) }
            },
        )
    }
    deleteList?.let { list ->
        ConfirmDialog(tr("ui_563766b8deed"), tr("ui_731ba6082eaa"), {
            deleteList =
                null
        }) {
            library.deletePlaylist(list.id)
            deleteList = null
        }
    }
    if (clearHistory) {
        ConfirmDialog(tr("ui_e60208ffcc36"), tr("ui_6de133b1eb28"), {
            clearHistory =
                false
        }) {
            model.clearHistory()
            clearHistory = false
        }
    }
}

@Composable
private fun LibraryRoute(
    initialTab: Int,
    library: LibraryViewModel,
    history: List<VideoItem>,
    saved: List<VideoItem>,
    row: @Composable (VideoItem) -> Unit,
    onAccount: () -> Unit,
    onList: (PlaylistRecord) -> Unit,
    onCreate: () -> Unit,
    onRename: (PlaylistRecord) -> Unit,
    onDelete: (PlaylistRecord) -> Unit,
    onClear: () -> Unit,
    onDownload: (String) -> Unit,
    account: LinkedAccountState,
    refreshAccount: () -> Unit,
    accountModel: AccountViewModel,
    openAccountList: (String) -> Unit,
    creatingPlaylist: Boolean = false,
    requestKey: Int = 0,
) {
    val playlists by library.playlists.collectAsStateWithLifecycle()
    val playlistOrders by library.playlistOrders.collectAsStateWithLifecycle()
    val downloads by library.downloads.collectAsStateWithLifecycle()
    val titles by library.downloadTitles.collectAsStateWithLifecycle()
    val downloadedVideos by library.downloadVideos.collectAsStateWithLifecycle()
    val liked by library.likedVideos.collectAsStateWithLifecycle()
    val measured by library.watchAnalytics.state.collectAsStateWithLifecycle()
    val follows by library.follows.collectAsStateWithLifecycle()
    val hub: dev.PLACEHOLDER.app.HubViewModel = hiltViewModel()
    val hubState by hub.state.collectAsStateWithLifecycle()
    var analysisScrolling by remember { mutableStateOf(false) }
    val liveAnalysis = remember(measured, follows, account.subscriptions, account.subscriptionAvatars, hubState.cardAvatars, hubState.subscriptionAvatars) {
        val urls = follows.associate { it.name.lowercase(java.util.Locale.ROOT) to it.channelUrl } +
            account.subscriptions.entries.associate { it.value.lowercase(java.util.Locale.ROOT) to "https://www.youtube.com/channel/${it.key}" }
        fun enrich(result: dev.PLACEHOLDER.app.data.repository.WatchAnalytics) = result.copy(channels = result.channels.map { channel ->
            val url = channel.url ?: urls[channel.name.lowercase(java.util.Locale.ROOT)]
            val avatar = channel.avatar ?: hubState.cardAvatars[url ?: "analysis:${channel.key}"] ?: hubState.subscriptionAvatars[url]
                ?: account.subscriptionAvatars[url?.substringAfterLast('/')]
            channel.copy(url = url, avatar = avatar)
        })
        enrich(dev.PLACEHOLDER.app.data.repository.lifetimeWatchAnalytics(measured)) to enrich(
            dev.PLACEHOLDER.app.data.repository.WatchAnalytics(channels = measured.earlierChannels, categories = measured.earlierCategories))
    }
    var displayedAnalysis by remember { mutableStateOf(liveAnalysis) }
    LaunchedEffect(liveAnalysis, analysisScrolling) { if (!analysisScrolling) displayedAnalysis = liveAnalysis }
    val (summary, historicalSummary) = displayedAnalysis
    LibraryFeed(
        history, saved, playlists, downloads, titles, onList, onCreate, onRename, onDelete, onClear,
        onDownload, library::pauseDownload, library::resumeDownload, library::removeDownload, row,
        onAccount, initialTab, liked, library::exportDownload, library::downloadCaptions, account, refreshAccount,
        accountModel::loadCollection, accountModel::loadPlaylists, accountModel::morePlaylists, openAccountList,
        playlistOrders, library::movePlaylist, accountModel::deleteAccountPlaylist, library::savePlaylistOrder, creatingPlaylist, tabRequestKey = requestKey,
        onDownloadAvatar = { video -> hub.analysisAvatar(dev.PLACEHOLDER.app.data.repository.WatchChannelStats(
            dev.PLACEHOLDER.app.model.videoCreatorKey(video), video.channel, url = video.channelUrl)) },
        downloadMetadata = downloadedVideos.mapValues { (_, video) ->
            val url = video.channelUrl ?: follows.firstOrNull { it.name.equals(video.channel, true) }?.channelUrl
                ?: account.subscriptions.entries.firstOrNull { it.value.equals(video.channel, true) }?.key?.let { "https://www.youtube.com/channel/$it" }
            video.copy(channelUrl = url, channelAvatarUrl = video.channelAvatarUrl ?: hubState.cardAvatars[url ?: "analysis:${dev.PLACEHOLDER.app.model.videoCreatorKey(video)}"]
                ?: hubState.subscriptionAvatars[url] ?: account.subscriptionAvatars[url?.substringAfterLast('/')])
        },
        onAnalysisScrolling = { analysisScrolling = it },
        analysis = { watchAnalysisItems(summary, historicalSummary) { channel ->
            hub.analysisAvatar(channel)
        } },
    )
}

@Composable
private fun AppToolbar(
    screen: String,
    title: String,
    input: String,
    draft: (String) -> Unit,
    submit: () -> Unit,
    submitVoice: (String) -> Unit,
    back: () -> Unit,
    search: () -> Unit,
    account: () -> Unit,
    notifications: () -> Unit,
    profileName: String?,
    profilePhoto: String?,
    privateMode: Boolean,
    focusSearchRequest: Int = 0,
) {
    Row(
        Modifier.fillMaxWidth().background(
            MaterialTheme.colorScheme.surface,
        ).statusBarsPadding().heightIn(
            min = 56.dp,
        ).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (screen == "search") {
            val focus = remember { FocusRequester() }
            val keyboard = LocalSoftwareKeyboardController.current
            LaunchedEffect(focusSearchRequest) {
                if (focusSearchRequest > 0) {
                    focus.requestFocus()
                    withFrameNanos { }
                    keyboard?.show()
                }
            }
            IconButton(back) { Icon(WiIcons.Back, tr("ui_4928cfc92f64")) }
            OutlinedTextField(
                input, draft, Modifier.weight(1f).focusRequester(focus), placeholder = {
                    Text(if (privateMode) tr("ui_33bdf89df966") else stringResource(R.string.search_hint, stringResource(R.string.app_name)))
                }, singleLine = true,
                shape = RoundedCornerShape(
                    28.dp,
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    submit()
                }),
                trailingIcon = {
                    if (input.isNotEmpty()) {
                        IconButton({
                            draft("")
                        }) { Icon(WiIcons.Close, tr("ui_484ea3e53e5f")) }
                    }
                },
            )
            LocalButtonAppearance.current.buttons(ButtonGroup.SEARCH).forEach { button ->
                when (button) {
                    "search" -> IconButton(submit) { Icon(WiIcons.Search, tr("ui_b07bcee1b971")) }
                    "voice" -> SearchVoiceButton(submitVoice)
                }
            }
        } else {
            if (screen !in
                defaultTabs
            ) {
                IconButton(back) { Icon(WiIcons.Back, tr("ui_4928cfc92f64")) }
            }
            Text(
                title,
                style = if (screen == "home") MaterialTheme.typography.headlineSmall
                else MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f).padding(start = 12.dp),
            )
            LocalButtonAppearance.current.buttons(ButtonGroup.TOOLBAR).forEach { button ->
                when (button) {
                    "notifications" -> WiToolbarButton(WiIcons.Bell, tr("ui_ef68bc829cbc"), notifications)
                    "search" -> WiToolbarButton(WiIcons.Search, tr("ui_b07bcee1b971"), search)
                    "account" -> {
            IconButton(account, Modifier.semantics { contentDescription = tr("ui_5ff617134fd3") }) {
                if (privateMode) Icon(WiIcons.Private, tr("ui_f45ca7193ec9"), Modifier.size(28.dp))
                else AccountAvatar(profileName, profilePhoto, Modifier.size(30.dp))
            }
                    }
                }
            }

        }
    }
}

@Composable
private fun SearchVoiceButton(submit: (String) -> Unit) {
    val context = LocalContext.current
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)
                ?.firstOrNull { it.isNotBlank() }?.let(submit)
        }
    }
    IconButton(onClick = {
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
            .putExtra(RecognizerIntent.EXTRA_PROMPT, "WeTube’da ne aramak istersin?")
        try {
            launcher.launch(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(context, tr("ui_728ae62ee1b2"), Toast.LENGTH_SHORT).show()
        }
    }) { Icon(Icons.Outlined.Mic, tr("ui_a216f6d425c4")) }
}

private data class NavItem(val id: String, val label: String, val icon: ImageVector)

private val primaryTabs get() = listOf(
    NavItem("home", tr("ui_6f98bb3c701e"), WiIcons.Home),
    NavItem("subscriptions", tr("ui_504b5f17ba68"), WiIcons.Subscriptions),
    NavItem("you", tr("ui_5e1208cfa78c"), WiIcons.Menu),
)

private val solidTabs = mapOf(
    "home" to WiIcons.HomeSelected,
    "subscriptions" to WiIcons.SubscriptionsSelected, "you" to WiIcons.Menu,
)

@Composable
internal fun BottomTabs(
    screen: String,
    activeTab: String?,
    appearance: Appearance,
    select: (String) -> Unit,
    preview: Boolean = false,
) {
    Surface(color = Color.Transparent) {
        Box(Modifier.fillMaxWidth().then(if (preview) Modifier else Modifier.navigationBarsPadding()),
            contentAlignment = Alignment.Center) {
            Row(Modifier.padding(vertical = 6.dp).widthIn(max = 320.dp).fillMaxWidth().height(56.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerLow, RoundedCornerShape(22.dp)).selectableGroup(),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceEvenly) {
                appearance.tabOrder.mapNotNull { id -> primaryTabs.firstOrNull { it.id == id } }.forEach { tab ->
                    val selected = activeTab == tab.id
                    WiPressIcon(if (selected) solidTabs.getValue(tab.id) else tab.icon,
                        tab.label, { select(tab.id) }, Modifier.size(56.dp), selected)
                }
            }
        }
    }
}

private data class ShellPlayback(
    val video: VideoItem? = null,
    val playing: Boolean = false,
    val error: String? = null,
    val starting: Boolean = false,
)

@Composable
internal fun ErrorPanel(message: String, retry: () -> Unit) {
    Surface(Modifier.fillMaxWidth().padding(16.dp), shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainer, contentColor = MaterialTheme.colorScheme.onSurface) {
        Row(Modifier.padding(start = 16.dp, end = 8.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(dev.PLACEHOLDER.app.common.UiText.source(message), Modifier.weight(1f).semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium)
            WiActionIcon(WiIcons.Refresh, tr("ui_7ba41f54b2fe"), retry)
        }
    }
}

@Composable
private fun ConfirmDialog(title: String, text: String, dismiss: () -> Unit, confirm: () -> Unit) {
    ActionConfirmationSheet(title, text, dismiss, confirm, confirmLabel = if (title.contains("sil", true)) tr("ui_353ad5e3937a") else tr("ui_d13ec380628a"))
}
