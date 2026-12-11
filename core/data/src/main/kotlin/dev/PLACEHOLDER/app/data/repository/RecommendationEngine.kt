package dev.PLACEHOLDER.app.data.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.PLACEHOLDER.app.data.library.LocalLibrary
import dev.PLACEHOLDER.app.model.VideoItem
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.*

@Singleton
class RecommendationEngine @Inject constructor(@ApplicationContext private val context: Context,
    videos: VideoRepository, library: LocalLibrary, feedback: RecommendationFeedbackStore,
    private val recording: HistoryRecording, private val browse: BrowseRepository) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val recent = MutableStateFlow(emptyList<String>())
    private val preferences = scope.async(Dispatchers.IO) {
        context.getSharedPreferences("recommendation-impressions", Context.MODE_PRIVATE).also {
            recent.value = it.getString("recent", "").orEmpty().split(',').filter(String::isNotBlank).take(1000)
        }
    }
    private val accountProfile = MutableStateFlow(RecommendationProfile())
    fun setAccountProfile(value: RecommendationProfile) { accountProfile.value = value }
    private val savedMusicSources = combine(videos.saved, library.playlists.map { playlists ->
        withContext(Dispatchers.IO) {
            val result = linkedMapOf<String, VideoItem>()
            for (playlist in playlists.take(30)) {
                library.playlistVideos(playlist.id).take(300 - result.size).forEach { result.putIfAbsent(it.id, it) }
                if (result.size >= 300) break
            }
            result.values.toList()
        }
    }) { saved, playlistVideos -> (saved + playlistVideos).distinctBy { it.id }.take(300) }
    private val localProfile = combine(videos.history, library.likedVideos, savedMusicSources, library.follows, feedback.hidden) { history, liked, saved, follows, hidden ->
        RecommendationProfile(history.take(80), liked.take(80).map { it.video() }, saved.take(80),
            follows.mapTo(hashSetOf()) { it.channelUrl }, hidden,
            followedChannels = follows.associate { it.channelUrl to it.name })
    }
    private val profile = combine(localProfile, accountProfile, library.watchProgress) { local, account, progress ->
        val merged = mergeRecommendationProfiles(local, account)
        val data = withContext(Dispatchers.IO) {
            merged.copy(history = merged.history.map { enrichCategoryMetadata(context, it) },
                liked = merged.liked.map { enrichCategoryMetadata(context, it) },
                saved = merged.saved.map { enrichCategoryMetadata(context, it) })
        }
        val ids = data.history.mapTo(hashSetOf()) { it.id }
        data.copy(progress = progress.filter { it.videoId in ids }.associate { it.videoId to it.positionMs })
    }.stateIn(scope, SharingStarted.Eagerly, null)
    suspend fun awaitProfile(): RecommendationProfile {
        if (recording.incognito.value) return RecommendationProfile()
        val owner = accountProfile.value.ownerId
        val value = withTimeoutOrNull(1_500) { profile.filterNotNull().first { it.ownerId == owner } }
        return if (recording.incognito.value) RecommendationProfile() else value ?: RecommendationProfile(ownerId = owner)
    }
    private var write: Job? = null
    fun impressions(ids: List<String>) {
        if (recording.incognito.value || ids.isEmpty()) return
        scope.launch {
            preferences.await()
            if (recording.incognito.value) return@launch
            synchronized(this@RecommendationEngine) {
                recent.update { (ids.distinct() + it.filterNot(ids::contains)).take(1000) }
                write?.cancel()
                write = scope.launch(Dispatchers.IO) { delay(750); preferences.await().edit().putString("recent", recent.value.joinToString(",")).apply() }
            }
        }
    }
    private var privateIdentity = java.util.UUID.randomUUID().toString()
    private var wasPrivate = false
    @Synchronized fun feedIdentity(): String {
        val private = recording.incognito.value
        if (private && !wasPrivate) privateIdentity = java.util.UUID.randomUUID().toString()
        wasPrivate = private
        return if (private) "private:$privateIdentity" else "account:${accountProfile.value.ownerId ?: "local"}"
    }
    val incognito: Boolean get() = recording.incognito.value
    fun currentProfile(): RecommendationProfile = if (recording.incognito.value) RecommendationProfile() else profile.value ?: RecommendationProfile()
    suspend fun rank(candidates: List<VideoItem>, anchor: VideoItem? = null, rotation: Int = 0,
        excluded: Set<String> = emptySet(), maxPerCreator: Int = Int.MAX_VALUE): List<VideoItem> = withContext(Dispatchers.Default) {
        rankRecommendations(candidates.filterNot { it.id in excluded }, awaitProfile(),
            if (recording.incognito.value) emptyList() else recent.value, anchor, rotation, maxPerCreator = maxPerCreator)
    }
    val profileState get() = profile
    suspend fun generalFeed(candidates: List<VideoItem>, rotation: Int = 0, excluded: Set<String> = emptySet(), separateCreators: Boolean = true): List<VideoItem> {
        val current = awaitProfile()
        val enriched = withContext(Dispatchers.IO) { candidates.filterNot { it.id in excluded }.map { enrichCategoryMetadata(context, it) } }
        val allowed = generalFeedVideos(enriched, current)
        val verified = verifyGeneralMusic(allowed) { video ->
            browse.contentCategory(video.url).also { if (!recording.incognito.value) storeCategoryMetadata(context, video.id, it) }
        }
        return withContext(Dispatchers.Default) { rankGeneralRecommendations(verified, current,
            if (recording.incognito.value) emptyList() else recent.value, rotation, separateCreators) }
    }
}
