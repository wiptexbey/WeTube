package dev.PLACEHOLDER.app

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dev.PLACEHOLDER.app.data.repository.BrowseRepository
import dev.PLACEHOLDER.app.data.repository.ShortFeedMemory
import dev.PLACEHOLDER.app.data.repository.rankShortFeed
import dev.PLACEHOLDER.app.data.repository.HomeDiscovery
import dev.PLACEHOLDER.app.data.repository.RecommendationFeedbackStore
import dev.PLACEHOLDER.app.data.repository.VideoRepository
import dev.PLACEHOLDER.app.data.repository.userMessage
import dev.PLACEHOLDER.app.data.repository.requiresSearchRestart
import dev.PLACEHOLDER.app.model.ChannelDetails
import dev.PLACEHOLDER.app.model.CommentItem
import dev.PLACEHOLDER.app.model.Page
import dev.PLACEHOLDER.app.model.PlaylistDetails
import dev.PLACEHOLDER.app.model.SearchFilter
import dev.PLACEHOLDER.app.model.SearchResult
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.model.diverseVideoFeed
import javax.inject.Inject
import kotlin.coroutines.coroutineContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

data class HubState(
    val homeCategory: String = "Tümü",
    val feed: List<VideoItem> = emptyList(),
    val feedToken: String? = null,
    val homeLoadFinished: Boolean = false,
    val homeRefreshing: Boolean = false,
    val homeExhausted: Boolean = false,
    val homeRetryPending: Boolean = false,
    val rouletteVideos: List<VideoItem> = emptyList(),
    val rouletteLoaded: Boolean = false,
    val shorts: List<VideoItem> = emptyList(),
    val shortsToken: String? = null,
    val channel: ChannelDetails? = null,
    val channelTab: String = "videos",
    val channelVideos: List<VideoItem> = emptyList(),
    val channelToken: String? = null,
    val communityPosts: List<dev.PLACEHOLDER.app.model.CommunityPost> = emptyList(),
    val communityToken: String? = null,
    val communitySelected: dev.PLACEHOLDER.app.model.CommunityPost? = null,
    val communityDiscussion: dev.PLACEHOLDER.app.model.CommunityDiscussion? = null,
    val playlist: PlaylistDetails? = null,
    val playlistVideos: List<VideoItem> = emptyList(),
    val playlistToken: String? = null,
    val comments: List<CommentItem> = emptyList(),
    val commentsToken: String? = null,
    val replies: List<CommentItem> = emptyList(),
    val repliesToken: String? = null,
    val loading: Set<String> = emptySet(),
    val errors: Map<String, String> = emptyMap(),
    val subscriptionVideos: List<VideoItem> = emptyList(),
    val subscriptionAvatars: Map<String, String> = emptyMap(),
    val cardAvatars: Map<String, String> = emptyMap(),
    val subscriptionRefreshPending: Boolean = false,
)

@HiltViewModel
class HubViewModel @Inject constructor(
    private val browse: BrowseRepository,
    private val discovery: HomeDiscovery,
    private val videos: VideoRepository,
    private val recommendations: RecommendationFeedbackStore,
    private val recommendationEngine: dev.PLACEHOLDER.app.data.repository.RecommendationEngine,
    private val shortMemory: ShortFeedMemory,
    private val recording: dev.PLACEHOLDER.app.data.repository.HistoryRecording,
    private val playback: dev.PLACEHOLDER.app.media.PlaybackConnection,
    private val avatarStore: dev.PLACEHOLDER.app.data.repository.ChannelAvatarStore,
) : ViewModel() {
    private val mutable = MutableStateFlow(HubState())
    val state = mutable.asStateFlow()
    val recommendationProfile = recommendationEngine.profileState
    val hiddenRecommendations = recommendations.hidden
    private val jobs = mutableMapOf<String, Job>()
    private val generations = mutableMapOf<String, Int>()
    private val initialized = mutableSetOf<String>()
    private var commentsUrl = ""
    private var subscriptionUrls = emptyList<String>()
    init {
        viewModelScope.launch {
            avatarStore.state.collect { cached ->
                mutable.update { it.copy(cardAvatars = cached + it.cardAvatars,
                    subscriptionAvatars = cached.filterKeys { url -> url in subscriptionUrls } + it.subscriptionAvatars) }
            }
        }
    }
    private val cardAvatarAttempts = linkedMapOf<String, Long>()
    private val cardAvatarJobs = mutableSetOf<String>()
    fun cardAvatar(video: VideoItem) {
        val persistAvatar = !recording.incognito.value
        val url = video.channelUrl?.takeIf { it.startsWith("https://") } ?: return
        val now = android.os.SystemClock.elapsedRealtime()
        if (url in mutable.value.cardAvatars || url in cardAvatarJobs ||
            cardAvatarAttempts[url]?.let { now - it < 60_000 } == true) return
        cardAvatarAttempts[url] = now
        while (cardAvatarAttempts.size > 256) cardAvatarAttempts.remove(cardAvatarAttempts.keys.first())
        cardAvatarJobs.add(url)
        viewModelScope.launch {
            try {
                val avatar = avatarGate.withPermit {
                    playback.awaitVideoNetworkPriority()
                    browse.channel(url).avatarUrl?.takeIf(String::isNotBlank)
                } ?: return@launch
                mutable.update { it.copy(cardAvatars = (it.cardAvatars + (url to avatar)).entries.toList().takeLast(256).associate { it.toPair() }) }
                if (persistAvatar && !recording.incognito.value) avatarStore.put(url, avatar)
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { /* Initials remain visible until a later retry. */ }
            finally { cardAvatarJobs.remove(url) }
        }
    }
    fun analysisAvatar(channel: dev.PLACEHOLDER.app.data.repository.WatchChannelStats) {
        channel.url?.let { url -> cardAvatar(VideoItem(channel.key, channel.name, channel.name, url, channelUrl = url)); return }
        val key = "analysis:${channel.key}"
        val now = android.os.SystemClock.elapsedRealtime()
        if (key in mutable.value.cardAvatars || key in cardAvatarJobs || cardAvatarAttempts[key]?.let { now - it < 60_000 } == true) return
        cardAvatarAttempts[key] = now; cardAvatarJobs.add(key)
        viewModelScope.launch {
            try {
                val avatar = avatarGate.withPermit {
                    playback.awaitVideoNetworkPriority()
                    browse.search(channel.name, dev.PLACEHOLDER.app.model.SearchFilter.CHANNELS).items
                        .filterIsInstance<dev.PLACEHOLDER.app.model.SearchResult.Channel>()
                        .firstOrNull { it.name.equals(channel.name, ignoreCase = true) }?.thumbnailUrl
                } ?: return@launch
                mutable.update { it.copy(cardAvatars = (it.cardAvatars + (key to avatar)).entries.toList().takeLast(256).associate { entry -> entry.toPair() }) }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { }
            finally { cardAvatarJobs.remove(key) }
        }
    }
    private val avatarAttempts = mutableSetOf<String>()
    private val avatarGate = Semaphore(2)
    private var channelUrl = ""
    private var playlistUrl = ""
    private data class HomeSnapshot(val videos: List<VideoItem>, val token: String?, val exhausted: Boolean, val query: String?, val seen: Set<String>)
    private val homeSnapshots = linkedMapOf<String, HomeSnapshot>()
    private var homeQuery: String? = null
    private var homeSourcePages = 0
    private val homePageTokens = linkedSetOf<String>()
    private var homeRetryJob: Job? = null
    private var networkAvailable = true
    private var homeVisible = true
    private var homeOwner: String? = null
    private var homeAnchorId: String? = null
    private var prependHomeResults = false
    fun setHomeAnchor(category: String, id: String?) { if (mutable.value.homeCategory == category) homeAnchorId = id }
    fun setNetworkAvailable(available: Boolean) {
        val changed = networkAvailable != available
        networkAvailable = available
        if (!available) homeRetryJob?.cancel()
        else if (changed && (mutable.value.homeRetryPending || mutable.value.homeExhausted)) {
            emptyHomePages = 0
            scheduleHomeRetry(immediate = true)
        }
    }
    fun setHomeVisible(visible: Boolean) {
        homeVisible = visible
        if (!visible) {
            homeRetryJob?.cancel()
            if ("roulette" in mutable.value.loading) {
                cancel("roulette")
                mutable.update { it.copy(rouletteLoaded = false) }
            }
        } else if (mutable.value.homeRetryPending && homeRetryJob?.isActive != true) scheduleHomeRetry(immediate = true)
    }
    fun setFeedOwner(owner: String, localActive: Boolean = true) {
        if (homeOwner == owner) return
        val changed = homeOwner != null
        homeOwner = owner
        if (changed) {
            val category = mutable.value.homeCategory
            clearHomeMemory()
            mutable.update { it.copy(homeCategory = category) }
            if (homeVisible && localActive) feed(refresh = true)
        }
    }
    private fun scheduleHomeRetry(immediate: Boolean = false) {
        mutable.update { it.copy(homeRetryPending = true, homeExhausted = false) }
        homeRetryJob?.cancel()
        if (!homeRetryAllowed(emptyHomePages)) {
            mutable.update { it.copy(homeRetryPending = false, homeExhausted = true) }
            return
        }
        if (!networkAvailable || !homeVisible) return
        val category = mutable.value.homeCategory
        homeRetryJob = viewModelScope.launch {
            kotlinx.coroutines.delay(if (immediate) 200 else categoryRetryDelay(emptyHomePages))
            if (category != mutable.value.homeCategory || !networkAvailable || !homeVisible) return@launch
            mutable.update { it.copy(homeRetryPending = false) }
            feed(more = mutable.value.feedToken != null || mutable.value.feed.isNotEmpty(), refresh = mutable.value.feedToken == null && mutable.value.feed.isEmpty())
        }
    }
    private var emptyHomePages = 0
    fun recordImpressions(ids: List<String>) = recommendationEngine.impressions(ids)
    internal suspend fun setRecommendationHidden(key: String, hide: Boolean): Boolean =
        recommendations.setHidden(key, hide)

    internal fun clearRecommendationFeedback() = viewModelScope.launch {
        recommendations.clear()
    }

    fun subscriptionAvatar(url: String) {
        val persistAvatar = !recording.incognito.value
        if (url !in subscriptionUrls || url in mutable.value.subscriptionAvatars || !avatarAttempts.add(url)) return
        viewModelScope.launch {
            try {
                if (url in mutable.value.subscriptionAvatars || url !in subscriptionUrls) return@launch
                val avatar = avatarGate.withPermit { browse.channel(url).avatarUrl } ?: return@launch
                if (url in subscriptionUrls) {
                    mutable.update { it.copy(subscriptionAvatars = it.subscriptionAvatars + (url to avatar)) }
                    if (persistAvatar && !recording.incognito.value) avatarStore.put(url, avatar)
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { /* The channel initial stays visible when its image cannot be fetched. */ }
        }
    }

    private var rouletteOwner = ""
    private var rouletteRound = 0
    private val rouletteCursors = mutableMapOf<String, String?>()
    private val rouletteSeen = linkedSetOf<String>()
    fun roulette(urls: List<String>, nextRound: Boolean = false) {
        val channels = urls.distinct().sorted()
        if (channels.isEmpty()) {
            cancel("roulette")
            rouletteOwner = ""; rouletteCursors.clear(); rouletteSeen.clear()
            mutable.update { it.copy(rouletteVideos = emptyList(), rouletteLoaded = false) }
            return
        }
        val owner = recommendationEngine.feedIdentity() + channels.joinToString()
        if (rouletteOwner != owner) {
            cancel("roulette")
            rouletteOwner = owner; rouletteRound = 0; rouletteCursors.clear(); rouletteSeen.clear()
            mutable.update { it.copy(rouletteVideos = emptyList(), rouletteLoaded = false) }
        } else if (!nextRound && ("roulette" in mutable.value.loading || mutable.value.rouletteLoaded)) return
        if ("roulette" in mutable.value.loading) return
        if (nextRound) {
            rouletteSeen.addAll(mutable.value.rouletteVideos.map { it.id })
            while (rouletteSeen.size > 2000) rouletteSeen.remove(rouletteSeen.first())
            rouletteRound++
        }
        val round = rouletteRound
        val excluded = rouletteSeen.toSet()
        load("roulette", {
            val profile = recommendationEngine.awaitProfile()
            val selected = dev.PLACEHOLDER.app.data.repository.rouletteSubscriptionChannels(channels, profile, round)
            val candidates = mutableListOf<VideoItem>()
            loadSubscriptionPages(selected, { url ->
                playback.awaitVideoNetworkPriority()
                val popular = browse.popularChannel(url, rouletteCursors[url])
                val page = if (popular.items.none { it.id !in excluded }) {
                    val uploads = browse.channelTab(url, "videos")
                    uploads.copy(nextPageToken = uploads.nextPageToken?.let { "uploads:$it" })
                } else popular
                coroutineContext.ensureActive()
                rouletteCursors[url] = page.nextPageToken
                page.items.map { it.copy(channelUrl = url) }
            }) { _, items -> candidates += items }
            val allowed = recommendationEngine.generalFeed(candidates.filterNot { it.id in excluded }, separateCreators = false)
            dev.PLACEHOLDER.app.data.repository.subscribedRouletteVideos(allowed, channels.toSet(), profile, excluded, round)
        }) { state, videos -> state.copy(rouletteVideos = videos.ifEmpty { state.rouletteVideos }, rouletteLoaded = true) }
    }

    private var subscriptionLoadedAt = 0L
    fun subscriptions(urls: List<String>, refresh: Boolean = false) {
        val persistAvatars = !recording.incognito.value
        val reload = refresh || (subscriptionLoadedAt > 0 && android.os.SystemClock.elapsedRealtime() - subscriptionLoadedAt >= 120_000)
        val channels = urls.distinct().sorted()
        mutable.update { it.copy(subscriptionAvatars = avatarStore.state.value.filterKeys { url -> url in channels } + it.subscriptionAvatars) }
        val key = "subscriptions"
        if (!reload && channels == subscriptionUrls &&
            (key in mutable.value.loading || mutable.value.subscriptionVideos.isNotEmpty())
        ) {
            return
        }
        if (channels != subscriptionUrls) mutable.update {
            it.copy(subscriptionVideos = it.subscriptionVideos.filter { video -> video.channelUrl in channels },
                subscriptionAvatars = it.subscriptionAvatars.filterKeys { url -> url in channels })
        }
        avatarAttempts.retainAll(channels.toSet())
        if (reload) avatarAttempts.clear()
        subscriptionUrls = channels
        mutable.update { it.copy(subscriptionRefreshPending = reload) }
        if (channels.isEmpty()) {
            cancel(key)
            mutable.update { it.copy(subscriptionVideos = emptyList(), subscriptionAvatars = emptyMap(), subscriptionRefreshPending = false) }
            return
        }
        load(key, {
            coroutineScope {
                val previous = mutable.value.subscriptionVideos.filter { it.channelUrl in channels }
                val pages = linkedMapOf<String, List<VideoItem>>()
                var visible = previous
                loadSubscriptionPages(channels, { url ->
                    playback.awaitVideoNetworkPriority()
                    browse.channelTab(url, "videos", refresh = reload).items.take(20).map { it.copy(channelUrl = url) }
                }) { url, items ->
                    pages[url] = items
                    if (persistAvatars && !recording.incognito.value) items.firstOrNull { !it.channelAvatarUrl.isNullOrBlank() }?.channelAvatarUrl?.let { avatar -> viewModelScope.launch { avatarStore.put(url, avatar) } }
                    mutable.update { it.copy(subscriptionAvatars = updateSubscriptionAvatars(it.subscriptionAvatars, url, items)) }
                    if ((previous.isEmpty() || reload) && (items.isNotEmpty() || previous.isEmpty())) {
                        visible = subscriptionFeedVideos(channels, pages, previous)
                        mutable.update { it.copy(subscriptionVideos = visible, subscriptionRefreshPending = false) }
                    }
                }
                if (pages.isEmpty() && previous.isEmpty()) error("Abonelik akışı yüklenemedi. Yeniden dene.")
                subscriptionFeedVideos(channels, pages, previous)
            }
        }) { state, videos ->
            subscriptionLoadedAt = android.os.SystemClock.elapsedRealtime()
            state.copy(subscriptionVideos = videos)
        }
    }

    fun ensureFeed() {
        if (mutable.value.feed.isEmpty() && "home" !in mutable.value.loading) feed(refresh = true)
    }

    fun feed(shorts: Boolean = false, more: Boolean = false, refresh: Boolean = false) {
        if (!shorts && !networkAvailable) { scheduleHomeRetry(); return }
        if (!shorts && isInactiveHomeCategory(mutable.value.homeCategory)) {
            mutable.update { it.copy(feed = emptyList(), feedToken = null, homeLoadFinished = true, homeExhausted = true, homeRetryPending = false) }
            return
        }
        val key = if (shorts) "shorts" else "home"
        if (!shorts && mutable.value.homeRetryPending && more && !refresh) return
        if (!shorts && refresh) {
            // A manual refresh supersedes a pending next page instead of being ignored.
            if (key in mutable.value.loading) cancel(key)
            homeRetryJob?.cancel()
            prependHomeResults = true
            mutable.update { it.copy(homeRetryPending = false, homeRefreshing = true) }
        }
        if (!more && !initialized.add(key) && !refresh) return
        if (key in mutable.value.loading) {
            if (!refresh || more) return
            cancel(key)
        }
        val token = if (!more) {
            null
        } else if (shorts) {
            mutable.value.shortsToken
        } else {
            mutable.value.feedToken
        }.takeUnless { !shorts && more && homeQuery != null && homeSourcePages >= 1 }
        if (more && token == null && (shorts || mutable.value.homeExhausted)) return
        if (!shorts) {
            if (!more) { homePageTokens.clear(); emptyHomePages = 0 }
            else if (homeFeedCategory(mutable.value.homeCategory) == "Tümü" && token != null && !acceptHomePageToken(homePageTokens, token)) {
                emptyHomePages++
                homePageTokens.clear()
                mutable.update { it.copy(feedToken = null, homeExhausted = false) }
                scheduleHomeRetry()
                return
            }
        }
        val category = homeFeedCategory(mutable.value.homeCategory)
        if (!shorts && (!more || token == null)) {
            load(key, {
                discovery.refresh(refresh, category, if (more || refresh) homeExcludedIds(mutable.value.feed, refreshing = refresh) else emptySet())
            }) { state, (query, page) ->
                homeQuery = query
                homeSourcePages = 0
                val fresh = if (more) page.items.filterNot { item -> state.feed.any { it.id == item.id } } else page.items
                emptyHomePages = if (fresh.isEmpty()) emptyHomePages + 1 else 0
                val append = more && !prependHomeResults
                if (fresh.isNotEmpty()) prependHomeResults = false
                state.copy(feed = mergeCategoryFeed(category, state.feed, fresh, append, homeAnchorId),
                    homeExhausted = false,
                    feedToken = page.nextPageToken)
            }
            return
        }
        val query = homeQuery
        var resolvedQuery = query
        load(key, {
            try {
            if (shorts) {
                coroutineScope {
                    val history = async { videos.history.first().take(80) }
                    val memory = async { shortMemory.snapshot() }
                    var page = browse.feed(true, token)
                    val watched = history.await()
                    val (seen, failed, creators) = memory.await()
                    val existing = if (more) mutable.value.shorts else emptyList()
                    val visited = hashSetOf(token)
                    val collected = mutableListOf<VideoItem>()
                    repeat(3) { index ->
                        collected += page.items
                        val selected = rankShortFeed(collected, watched, seen, failed, creators, existing)
                        val next = page.nextPageToken?.takeUnless { it in visited }
                        val recentCreators = creators.take(12).toSet()
                        val hasNewCreator = selected.any { it.channel.trim().lowercase() !in recentCreators }
                        if ((selected.size >= 4 && selected.map { it.channel }.distinct().size >= 2 && hasNewCreator) || next == null || index == 2) {
                            return@coroutineScope Page(selected, next)
                        }
                        visited += next
                        page = browse.feed(true, next)
                    }
                    error("Unreachable Shorts page limit")
                }
            } else if (more && query != null && token != null) {
                discovery.next(query, token, category, mutable.value.feed.mapTo(hashSetOf()) { it.id })
            } else if (query == null && category != "Tümü") {
                val recovered = discovery.refresh(category = category)
                resolvedQuery = recovered.first
                recovered.second
            } else if (query == null) {
                val page = browse.feed(token = token)
                page.copy(items = recommendationEngine.generalFeed(page.items))
            } else {
                val page = browse.search(query, SearchFilter.VIDEOS, token, refresh = refresh && !more)
                val videos = page.items.filterIsInstance<SearchResult.Video>().map { it.video }
                Page(
                    if (category == "Canlı") videos.filter { it.isLive } else videos,
                    page.nextPageToken,
                )
            }
            } catch (error: Exception) {
                if (error is CancellationException || shorts || !error.requiresSearchRestart()) throw error
                val recovered = discovery.refresh(category = category)
                resolvedQuery = recovered.first
                recovered.second
            }
        }) { state, page ->
            if (shorts) {
                state.copy(
                    shorts = merge(if (more) state.shorts else emptyList(), page.items),
                    shortsToken = page.nextPageToken.takeUnless {
                        it == token || (more && state.shorts.size + page.items.size >= 500)
                    },
                )
            } else {
                val fresh = page.items.any { next -> state.feed.none { it.id == next.id } }
                emptyHomePages = if (fresh) 0 else emptyHomePages + 1
                homeQuery = resolvedQuery
                homeSourcePages++
                val append = more && !prependHomeResults
                if (fresh) prependHomeResults = false
                state.copy(
                    feed = mergeCategoryFeed(category, state.feed, page.items, append, homeAnchorId),
                    homeExhausted = false,
                    feedToken = page.nextPageToken.takeUnless {
                        it == token
                    },
                )
            }
        }
    }

    fun invalidateHomeCategories() {
        cancel("home")
        homeRetryJob?.cancel()
        discovery.clearCategorySessions()
        homeSnapshots.clear()
        homePageTokens.clear()
        homeQuery = null
        homeAnchorId = null
        emptyHomePages = 0
        initialized.remove("home")
        mutable.update { it.copy(homeRetryPending = false, homeExhausted = false) }
    }

    fun clearHomeMemory() {
        roulette(emptyList())
        discovery.clearCategorySessions()
        homeRetryJob?.cancel()
        cancel("home")
        homeAnchorId = null
        prependHomeResults = false
        homeSnapshots.clear(); homePageTokens.clear(); homeQuery = null; emptyHomePages = 0
        initialized.remove("home")
        mutable.update { it.copy(feed = emptyList(), feedToken = null, homeCategory = "Tümü", homeExhausted = false, homeLoadFinished = false, homeRetryPending = false) }
    }

    fun selectHomeCategory(category: String, loadFeed: Boolean = true) {
        if (mutable.value.homeCategory == category) return
        homeRetryJob?.cancel()
        homeAnchorId = null
        prependHomeResults = false
        val previous = mutable.value
        if (previous.feed.isNotEmpty()) homeSnapshots[homeFeedCategory(previous.homeCategory)] = HomeSnapshot(previous.feed.takeLast(HOME_WINDOW_SIZE), previous.feedToken, previous.homeExhausted, homeQuery, homePageTokens.toSet())
        while (homeSnapshots.size > 8) homeSnapshots.remove(homeSnapshots.keys.first())
        cancel("home")
        emptyHomePages = 0
        val cached = if (isInactiveHomeCategory(category)) null else homeSnapshots[homeFeedCategory(category)]
        homeQuery = cached?.query
        homePageTokens.clear()
        cached?.seen?.let(homePageTokens::addAll)
        mutable.update { it.copy(homeCategory = category, feed = cached?.videos.orEmpty(), feedToken = cached?.token,
            homeExhausted = cached?.exhausted ?: false, homeLoadFinished = cached != null, homeRetryPending = false) }
        if (cached == null && loadFeed) feed(refresh = true)
    }

    fun channel(url: String, refresh: Boolean = false) {
        if (!refresh && channelUrl == url &&
            (mutable.value.channel != null || "channel" in mutable.value.loading)) return
        val sameChannel = channelUrl == url
        channelUrl = url
        cancel("community")
        if (!sameChannel) mutable.update { it.copy(channel = null, channelTab = "videos", channelVideos = emptyList(),
            channelToken = null, communityPosts = emptyList(), communityToken = null) }
        load("channel", {
            val info = browse.channel(url, refresh)
            coroutineContext.ensureActive()
            val tab = if (sameChannel) mutable.value.channelTab.takeUnless { it == "posts" } ?: "videos"
                else info.tabs.firstOrNull { it.id != "posts" }?.id ?: "videos"
            // Keep the profile visible even if loading its videos fails.
            mutable.update { if (channelUrl == url) it.copy(channel = info, channelTab = tab) else it }
            Triple(info, tab, browse.channelTab(info.url, tab, refresh = refresh))
        }) { state, (info, tab, page) ->
            if (channelUrl != url || state.channelTab != tab) state else state.copy(
                channel = info, channelTab = tab, channelVideos = page.items, channelToken = page.nextPageToken)
        }
    }

    fun channelTab(tab: String, more: Boolean = false) {
        val current = mutable.value
        val channel = current.channel ?: return
        if (tab == "posts") {
            if ("community" in current.loading) return
            cancel("channel")
            val token = if (more) current.communityToken ?: return else null
            if (!more) mutable.update { it.copy(channelTab = tab, channelToken = null) }
            load("community", { browse.community(channel.url, token) }) { state, page ->
                if (state.channel?.url != channel.url || state.channelTab != tab) state else state.copy(
                    communityPosts = ((if (more) state.communityPosts else emptyList()) + page.items).distinctBy { it.id },
                    communityToken = page.nextPageToken)
            }
            return
        }
        if (more && "channel" in current.loading) return
        val token = if (more) current.channelToken ?: return else null
        cancel("community")
        if (!more) mutable.update { it.copy(channelTab = tab, channelVideos = if (it.channelTab == tab) it.channelVideos else emptyList(), channelToken = null) }
        load("channel", { browse.channelTab(channel.url, tab, token, refresh = !more) }) { state, page ->
            if (state.channel?.url != channel.url || state.channelTab != tab) state else state.copy(
                channelVideos = merge(if (more) state.channelVideos else emptyList(), page.items), channelToken = page.nextPageToken)
        }
    }

    fun updateCommunity(post: dev.PLACEHOLDER.app.model.CommunityPost) {
        mutable.update { state -> state.copy(communityPosts = state.communityPosts.map { if (it.id == post.id) post else it },
            communitySelected = if (state.communitySelected?.id == post.id) post else state.communitySelected) }
    }
    fun closeCommunityComments() {
        cancel("community-comments")
        mutable.update { it.copy(communitySelected = null, communityDiscussion = null) }
    }
    fun communityComments(post: dev.PLACEHOLDER.app.model.CommunityPost, more: Boolean = false) {
        val current = mutable.value
        if (more && "community-comments" in current.loading) return
        val token = if (more) current.communityDiscussion?.page?.nextPageToken ?: return else null
        if (!more) mutable.update { it.copy(communitySelected = post, communityDiscussion = null) }
        load("community-comments", { browse.communityComments(post.id, token) }) { state, result ->
            if (state.communitySelected?.id != post.id) state else state.copy(communityDiscussion = if (!more) result else
                result.copy(initialToken = state.communityDiscussion?.initialToken,
                    page = result.page.copy(items = (state.communityDiscussion?.page?.items.orEmpty() + result.page.items).distinctBy { it.id })))
        }
    }

    fun playlist(url: String, more: Boolean = false, refresh: Boolean = true) {
        if (!refresh && !more && playlistUrl == url &&
            (mutable.value.playlist != null || "playlist" in mutable.value.loading)
        ) {
            return
        }
        if (more && (playlistUrl != url || "playlist" in mutable.value.loading)) return
        val token = if (more) mutable.value.playlistToken ?: return else null
        if (!more) {
            playlistUrl = url
            mutable.update {
                it.copy(playlist = null, playlistVideos = emptyList(), playlistToken = null)
            }
        }
        load("playlist", { browse.playlist(url, token) }) { state, details ->
            state.copy(
                playlist = details,
                playlistVideos = merge(
                    if (more) state.playlistVideos else emptyList(),
                    details.page.items,
                ),
                playlistToken = details.page.nextPageToken,
            )
        }
    }

    fun comments(url: String, more: Boolean = false) {
        if (more && "comments" in mutable.value.loading) return
        val token = if (more && commentsUrl == url) mutable.value.commentsToken ?: return else null
        if (!more) {
            cancel("replies")
            mutable.update {
                it.copy(comments = if (commentsUrl == url) it.comments else emptyList(), replies = emptyList(), repliesToken = null)
            }
        }
        commentsUrl = url
        load("comments", { browse.comments(url, token) }) { state, page ->
            state.copy(
                comments = ((if (more) state.comments else state.comments.filter { it.postedByViewer }) + page.items).distinctBy {
                    it.id
                },
                commentsToken = page.nextPageToken,
            )
        }
    }

    fun addCommunityPostedComment(postId: String, comment: CommentItem) {
        mutable.update { state ->
            if (state.communitySelected?.id != postId) state else state.copy(
                communityDiscussion = state.communityDiscussion?.let { it.copy(page = it.page.copy(
                    items = (listOf(comment) + it.page.items).distinctBy { row -> row.id })) })
        }
    }

    fun addPostedComment(comment: CommentItem) {
        mutable.update { it.copy(comments = (listOf(comment) + it.comments).distinctBy { row -> row.id }) }
    }

    fun changeComment(id: String, text: String? = null, liked: Boolean? = null, remove: Boolean = false) {
        fun update(items: List<CommentItem>) = items.mapNotNull { comment ->
            if (comment.id != id) comment else if (remove) null else comment.copy(text = text ?: comment.text,
                viewerLiked = liked ?: comment.viewerLiked,
                likeCount = if (liked == null || liked == comment.viewerLiked || comment.likeCount < 0) comment.likeCount
                    else (comment.likeCount + if (liked) 1 else -1).coerceAtLeast(0))
        }
        mutable.update { state -> state.copy(comments = update(state.comments), replies = update(state.replies),
            communityDiscussion = state.communityDiscussion?.let { it.copy(page = it.page.copy(items = update(it.page.items))) }) }
    }

    fun replies(token: String, more: Boolean = false) {
        if (more && "replies" in mutable.value.loading) return
        if (!more) mutable.update { it.copy(replies = emptyList(), repliesToken = null) }
        val url = commentsUrl
        load("replies", {
            browse.replies(url, token)
        }) { state, page ->
            val previous = if (more) state.replies else emptyList()
            state.copy(
                replies = (previous + page.items).distinctBy { it.id },
                repliesToken = page.nextPageToken,
            )
        }
    }

    private fun cancel(key: String) {
        generations[key] = (generations[key] ?: 0) + 1
        jobs.remove(key)?.cancel()
        mutable.update { it.copy(loading = it.loading - key, errors = it.errors - key,
            homeRefreshing = if (key == "home") false else it.homeRefreshing) }
    }

    private fun <T> load(key: String, fetch: suspend () -> T, apply: (HubState, T) -> HubState) {
        val generation = (generations[key] ?: 0) + 1
        generations[key] = generation
        jobs[key]?.cancel()
        mutable.update { it.copy(loading = it.loading + key, errors = it.errors - key) }
        jobs[key] = viewModelScope.launch {
            try {
                val result = fetch()
                coroutineContext.ensureActive()
                if (generations[key] == generation) {
                    mutable.update { apply(it, result) }
                    if (key == "home") {
                        if (emptyHomePages > 0) scheduleHomeRetry() else mutable.update { it.copy(homeRetryPending = false) }
                    }
                }
            } catch (
                cancelled: CancellationException,
            ) {
                throw cancelled
            } catch (error: Exception) {
                android.util.Log.e("WeTubeSource", generateSequence<Throwable>(error) { it.cause }.take(8).joinToString(" -> ") { it.javaClass.simpleName + ": " + it.message.orEmpty().replace(Regex("https?://\\S+"), "[url]").take(240) })
                if (generations[key] ==
                    generation
                ) {
                    initialized.remove(key)
                    if (key == "home") homePageTokens.clear()
                    mutable.update {
                        it.copy(
                            errors =
                                it.errors + (key to error.userMessage()),
                        )
                    }
                    if (key == "home") { emptyHomePages++; scheduleHomeRetry() }
                }
            } finally {
                if (generations[key] ==
                    generation
                ) {
                    mutable.update {
                        it.copy(
                            loading = it.loading - key,
                            homeLoadFinished = it.homeLoadFinished || key == "home",
                            homeRefreshing = if (key == "home") false else it.homeRefreshing,
                            rouletteLoaded = it.rouletteLoaded || key == "roulette",
                            subscriptionRefreshPending = if (key == "subscriptions") false else it.subscriptionRefreshPending,
                        )
                    }
                }
            }
        }
    }

    private fun merge(previous: List<VideoItem>, next: List<VideoItem>) =
        (previous + next).distinctBy {
            it.id
        }.take(500)
}

internal fun subscriptionFeedVideos(channels: List<String>, pages: Map<String, List<VideoItem>>, previous: List<VideoItem>): List<VideoItem> {
    val retained = previous.groupBy { it.channelUrl }
    val groups = channels.map { (pages[it] ?: retained[it]).orEmpty().distinctBy { video -> video.id }
        .sortedByDescending { video -> video.publishedAtMs }.take(20) }
        .sortedByDescending { it.firstOrNull()?.publishedAtMs }
    val interleaved = ArrayList<VideoItem>(500)
    val seen = hashSetOf<String>()
    outer@ for (index in 0 until (groups.maxOfOrNull { it.size } ?: 0)) {
        for (group in groups) {
            group.getOrNull(index)?.takeIf { seen.add(it.id) }?.let(interleaved::add)
            if (interleaved.size >= 500) break@outer
        }
    }
    return dev.PLACEHOLDER.app.model.freshDiverseFeed(interleaved, 500)
}

internal suspend fun loadSubscriptionPages(channels: List<String>, fetch: suspend (String) -> List<VideoItem>,
    publish: (String, List<VideoItem>) -> Unit) = coroutineScope {
    val next = java.util.concurrent.atomic.AtomicInteger()
    List(minOf(4, channels.size)) { async {
        while (true) {
            val url = channels.getOrNull(next.getAndIncrement()) ?: break
            val items = withTimeoutOrNull(20_000) {
                try { fetch(url) }
                catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { null }
            }
            coroutineContext.ensureActive()
            if (items != null) publish(url, items)
        }
    } }.awaitAll()
}

internal fun appendSubscriptionVideos(visible: List<VideoItem>, incoming: List<VideoItem>): List<VideoItem> =
    diverseVideoFeed(visible + incoming.sortedByDescending { it.publishedAtMs }, 500)

internal fun updateSubscriptionAvatars(existing: Map<String, String>, requestedChannel: String, items: List<VideoItem>): Map<String, String> {
    val avatar = items.firstNotNullOfOrNull { it.channelAvatarUrl?.takeIf(String::isNotBlank) } ?: return existing
    return existing + (requestedChannel to avatar)
}

internal fun refreshedHomeVideos(previous: List<VideoItem>, incoming: List<VideoItem>): List<VideoItem> =
    diverseVideoFeed(incoming + previous, HOME_WINDOW_SIZE)

internal const val HOME_WINDOW_SIZE = 1000
internal fun appendHomeVideos(previous: List<VideoItem>, incoming: List<VideoItem>): List<VideoItem> {
    val seen = previous.mapTo(hashSetOf()) { it.id }
    val fresh = dev.PLACEHOLDER.app.data.repository.diverseGeneralTopics(incoming.filter { seen.add(it.id) }, previous)
    // Include the boundary card when mixing only the new page; never reorder visible cards.
    val boundary = previous.takeLast(1)
    val appended = diverseVideoFeed(boundary + fresh, HOME_WINDOW_SIZE + 1).drop(boundary.size)
    return (previous + appended).takeLast(HOME_WINDOW_SIZE)
}
internal fun acceptHomePageToken(seen: MutableSet<String>, token: String?): Boolean {
    if (token == null || !seen.add(token)) return false
    if (seen.size > 128) seen.remove(seen.first())
    return true
}

internal fun homePageExhausted(hasNewItems: Boolean, continuation: String?, allowDiscovery: Boolean, emptyPages: Int = 3): Boolean =
    continuation == null && (!allowDiscovery || (!hasNewItems && emptyPages >= 3))

internal fun categoryRetryDelay(attempt: Int): Long = listOf(2_000L, 4_000L, 8_000L, 30_000L)[(attempt - 1).coerceIn(0, 3)]
