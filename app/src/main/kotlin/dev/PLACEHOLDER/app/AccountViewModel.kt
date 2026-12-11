package dev.PLACEHOLDER.app

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.accounts.AuthenticatorException
import android.accounts.OperationCanceledException
import android.net.Uri
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONObject
import org.json.JSONArray
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonElement
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.media.PlaybackConnection
import dev.PLACEHOLDER.app.data.repository.HistoryRecording
import dev.PLACEHOLDER.app.data.repository.HistoryKind
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

@kotlinx.serialization.Serializable
data class AccountCollection(
    val videos: List<VideoItem> = emptyList(),
    val token: String? = null,
    val client: String? = null,
    val endpoint: String = "browse",
    val loaded: Boolean = false,
    val loading: Boolean = false,
    val loadingMore: Boolean = false,
    val error: String? = null,
    val setIds: Map<String, String> = emptyMap(),
    val localRatings: Map<String, Boolean> = emptyMap(),
)

internal fun AccountCollection.withoutVideo(videoId: String): AccountCollection = copy(
    videos = videos.filterNot { it.id == videoId }, setIds = setIds - videoId, error = null,
)

internal fun mergeConfirmedLikes(remote: AccountCollection, previous: AccountCollection?,
    serverVideos: List<VideoItem> = remote.videos, more: Boolean = false): AccountCollection {
    val changes = previous?.localRatings.orEmpty()
    val remoteIds = serverVideos.mapTo(hashSetOf()) { it.id }
    val pending = changes.filter { (id, liked) -> if (liked) id !in remoteIds else id in remoteIds || remote.token != null || more }
    val local = previous?.videos.orEmpty().filter { pending[it.id] == true }
    return remote.copy(videos = (local + remote.videos).distinctBy(VideoItem::id)
        .filterNot { changes[it.id] == false }, localRatings = pending)
}

internal fun canToggleFromCollection(collection: AccountCollection?, videoId: String): Boolean =
    collection?.loaded == true && if (collection.videos.any { it.id == videoId }) videoId in collection.setIds else collection.token == null

internal fun watchLaterNeedsEntryRead(collection: AccountCollection?, videoId: String): Boolean =
    collection?.videos?.any { it.id == videoId } == true && videoId !in collection.setIds

internal fun playlistEditConfirmed(response: JsonElement): Boolean {
    val objectValue = response as? kotlinx.serialization.json.JsonObject ?: return false
    if (objectValue["error"] != null) return false
    val status = (objectValue["status"] as? kotlinx.serialization.json.JsonPrimitive)?.content
    if (status != null) return status == "STATUS_SUCCEEDED"
    return listOf("actions", "playlistEditResults").any {
        (objectValue[it] as? kotlinx.serialization.json.JsonArray)?.isNotEmpty() == true
    }
}

internal fun showLibrarySkeleton(loading: Boolean, remoteCount: Int, localCount: Int = 0): Boolean =
    loading && remoteCount == 0 && localCount == 0

data class LinkedAccountState(
    val title: String? = null,
    val libraryAccountId: String? = null,
    val librarySyncedAt: Long = 0,
    val avatarUrl: String? = null,
    val handle: String? = null,
    val commentAuthorChannelId: String? = null,
    val restoring: Boolean = false,
    val busy: Boolean = false,
    val pendingSaves: Map<String, Boolean> = emptyMap(),
    val awaitingConsent: Boolean = false,
    val message: String? = null,
    val gmsAvailable: Boolean = false,
    val gmsInstalled: Boolean = false,
    val gmsSetupIssue: String? = null,
    val gmsAccounts: List<String> = emptyList(),
    val gmsConsentRequired: Boolean = false,
    val connectingGmsCore: Boolean = false,
    val gmsNotificationsBlocked: Boolean = false,
    val subscriptions: Map<String, String> = emptyMap(),
    val subscriptionAvatars: Map<String, String> = emptyMap(),
    val restartOffered: Boolean = false,
    val nativeSession: Boolean = false,
    val subscriptionsReady: Boolean = false,
    val subscriptionsError: String? = null,
    val history: List<VideoItem>? = null,
    val historyError: String? = null,
    val historyLoading: Boolean = false,
    val home: List<VideoItem>? = null,
    val recentHomeIds: List<String> = emptyList(),
    val homeCursor: HomeCursor? = null,
    val homeNeedsRefresh: Boolean = false,
    val musicPlaylistCovers: Map<String, List<VideoItem>> = emptyMap(),
    val musicHome: List<VideoItem>? = null,
    val musicHomeLoading: Boolean = false,
    val musicHomeError: String? = null,
    val musicHomeToken: String? = null,
    val musicHomeVisitor: String? = null,
    val musicHomePersonalized: Boolean = false,
    val musicHomeLoadedAt: Long = 0,
    val homeLoading: Boolean = false,
    val homeRefreshing: Boolean = false,
    val homeExhausted: Boolean = false,
    val homeError: String? = null,
    val homeToken: String? = null,
    val watchSyncError: String? = null,
    val sessionVersion: Int = 0,
    val playlists: Map<String, String> = emptyMap(),
    val playlistsReady: Boolean = false,
    val playlistsLoading: Boolean = false,
    val playlistsLoadingMore: Boolean = false,
    val playlistsToken: String? = null,
    val playlistsClient: String? = null,
    val playlistsError: String? = null,
    val collections: Map<String, AccountCollection> = emptyMap(),
    val ratings: Map<String, Boolean> = emptyMap(),
) {
    val canUseAccount: Boolean get() = title != null && !gmsConsentRequired
}

@HiltViewModel
class AccountViewModel @Inject constructor(
    @ApplicationContext context: Context,
    private val playback: PlaybackConnection,
    private val historyRecording: HistoryRecording,
    private val recommendationEngine: dev.PLACEHOLDER.app.data.repository.RecommendationEngine,
    private val localLibrary: dev.PLACEHOLDER.app.data.library.LocalLibrary,
    private val browse: dev.PLACEHOLDER.app.data.repository.BrowseRepository,
) : ViewModel() {
    private val store = context.getSharedPreferences("linked-account", Context.MODE_PRIVATE)
    private val accountDiagnostics = context.getSharedPreferences("account-diagnostics", Context.MODE_PRIVATE)
    private val libraryCache = AccountLibraryCache(java.io.File(context.noBackupFilesDir, "account-library"), ::accountKey)
    private val mutable = MutableStateFlow(LinkedAccountState(restoring = store.contains("session")))
    val state = mutable.asStateFlow()
    val configured = BuildConfig.ACCOUNT_CLIENT_ID.isNotEmpty()
    private val callback = "${BuildConfig.ACCOUNT_CALLBACK_SCHEME}:/oauth2redirect"
    private val gms = GmsCoreAccount(context)
    private var lastGmsToken: String? = null
    @Volatile private var accessCache: AccountAccessCache? = null
    private val accessMutex = Mutex()
    private var playlistsJob: Job? = null
    private val likeJobs = mutableMapOf<String, Job>()
    private val collectionWrites = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val libraryReads = Semaphore(2)

    private suspend fun <T> libraryRead(block: suspend () -> T): T = libraryReads.withPermit {
        playback.awaitVideoNetworkPriority()
        block()
    }
    private var gmsCheck: Job? = null
    private var operation: Job? = null
    private var syncJob: Job? = null
    private var subscriptionsSyncJob: Job? = null
    private var lastSyncAt = 0L
    @Volatile private var savedLibrary: CachedAccountLibrary? = null
    private var homeJob: Job? = null
    private var homeGeneration = 0
    private var homeEmptyPages = 0
    private val homePageTokens = linkedSetOf<String>()
    private var musicHomeJob: Job? = null
    private val reportedWatches = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    private val watchJobs = mutableMapOf<String, Job>()
    private val collectionJobs = mutableMapOf<String, Job>()

    private suspend fun cancelCollectionLoads(id: String? = null) = withContext(Dispatchers.Main) {
        if (id != null) collectionJobs.remove(id)?.cancel()
        else { collectionJobs.values.forEach { it.cancel() }; collectionJobs.clear() }
    }

    init {
        viewModelScope.launch(Dispatchers.Default) {
            state.map { it.recommendationProfile() }.distinctUntilChanged().collect { recommendationEngine.setAccountProfile(it) }
        }

        viewModelScope.launch {
            state.map { it.cachedLibrary() }.distinctUntilChanged().collect { cached ->
                if (cached != null) withContext(Dispatchers.IO) {
                    if (mutable.value.libraryAccountId == cached.accountId && savedLibrary != cached) runCatching {
                        libraryCache.write(cached)
                        if (mutable.value.libraryAccountId == cached.accountId) savedLibrary = cached
                    }
                }
            }
        }
        viewModelScope.launch {
            combine(playback.status, state.map { Triple(it.sessionVersion, it.canUseAccount, it.nativeSession) }.distinctUntilChanged(), historyRecording.paused) { playing, session, paused ->
                playing.video?.takeIf { session.second && session.third && playing.playing && !playing.buffering &&
                    !playing.offline && HistoryKind.WATCH !in paused }?.let { it to session.first }
            }.distinctUntilChanged().collectLatest { watched ->
                val (video, sessionVersion) = watched ?: return@collectLatest
                val key = "$sessionVersion:${video.id}"
                if (key in reportedWatches || watchJobs[key]?.isActive == true) return@collectLatest
                delay(3_000)
                val position = playback.controller.value?.currentPosition?.div(1_000)?.coerceAtLeast(0) ?: 3L
                // Once playback qualifies, buffering or leaving the player must not cancel the upload.
                watchJobs[key] = viewModelScope.launch {
                try {
                    withContext(Dispatchers.IO) {
                        var allowed = false
                        historyRecording.record(HistoryKind.WATCH) { allowed = true }
                        if (allowed) reportWatch(video, position, sessionVersion)
                    }
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (failure: Exception) {
                    val detail = (failure as? AccountFailure)?.message ?: "Bağlantı tamamlanamadı."
                    mutable.update { if (it.sessionVersion != sessionVersion) it else it.copy(watchSyncError = "İzleme eşitlenemedi: $detail") }
                } finally {
                    watchJobs.remove(key)
                }
                }
            }
        }
        viewModelScope.launch {
            playback.completedVideos.collect { video ->
                if (!historyRecording.incognito.value && mutable.value.canUseAccount && mutable.value.nativeSession) removeWatchedFromWatchLater(video)
            }
        }
        checkGmsCore()
        if (store.contains("session") || configured) syncJob = viewModelScope.launch {
            try { withContext(Dispatchers.IO) {
            val session = readSession()
            val title = session?.optString("title")
            val pending = store.getString("state", null) != null && pendingIsFresh()
            val id = session?.let(::libraryIdentity)
            val cached = id?.let(libraryCache::read)
            savedLibrary = cached
            mutable.update { it.copy(title = title, libraryAccountId = id, avatarUrl = session?.optString("avatar")?.takeIf(String::isNotBlank), handle = session?.optString("handle")?.takeIf(String::isNotBlank), awaitingConsent = pending, nativeSession = !session?.optString("gmsAccount").isNullOrBlank(), restoring = false).restoreLibrary(cached) }
            if (title != null && libraryNeedsRefresh(mutable.value.librarySyncedAt, System.currentTimeMillis())) {
                syncAccountLibrary()
                withContext(Dispatchers.Main) {
                    mutable.value.collections.keys.filter { it == "WL" || it == "LL" }.forEach { loadCollection(it, refresh = true) }
                    loadPlaylists()
                }
            }
            } } catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) { mutable.update { it.copy(message = (error as? AccountFailure)?.message ?: "Hesap verileri şu anda yenilenemedi.") } }
            finally { mutable.update { it.copy(restoring = false) } }
        }
    }

    fun checkGmsCore() {
        if (gmsCheck?.isActive == true) return
        gmsCheck = viewModelScope.launch {
            val status = withContext(Dispatchers.IO) { gms.serviceStatus() }
            mutable.update { it.copy(gmsAvailable = status.ready, gmsInstalled = status.installed,
                gmsSetupIssue = status.issue, gmsAccounts = status.accounts, gmsNotificationsBlocked = status.notificationsBlocked) }
        }
    }

    fun gmsSettings(): Intent = gms.settings()
    fun chooseGmsCoreAccount(): Intent = gms.chooseAccount()
    fun connectKnownGmsCoreAccount(name: String, activity: Activity) {
        if (name in mutable.value.gmsAccounts) connectGmsCore(gms.selectedAccount(name), activity)
    }
    fun gmsNotificationSettings(): Intent = gms.notificationSettings()

    fun cancelGmsCoreConnection() {
        if (mutable.value.connectingGmsCore) operation?.cancel()
    }

    fun connectGmsCore(selection: Intent?, activity: Activity) = runOperation(connectingGmsCore = true) {
        syncJob?.cancel()
        if (!gms.available()) throw AccountFailure(gms.serviceStatus().issue ?: "microG hesap hizmeti hazır değil. Bağlantı seçeneklerini kontrol et.")
        suspend fun authorize(): Pair<String, String> = try {
            gms.signIn(selection, activity)
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: OperationCanceledException) {
            throw AccountFailure("Hesap bağlantısı iptal edildi.")
        } catch (_: GmsCoreConsentUnavailable) {
            throw AccountFailure("GmsCore izni tamamlanmadı. Hesabı tekrar seçip izin ekranını tamamla.")
        } catch (_: GmsCoreNoResponse) {
            val blocked = gms.notificationsBlocked()
            mutable.update { it.copy(gmsNotificationsBlocked = blocked) }
            throw AccountFailure("GmsCore hesap isteğini tamamlamadı. Hesap doğrulaması, bağlantı veya uygulama kaydının reddedilmesi buna neden olabilir.")
        } catch (failure: AuthenticatorException) {
            throw AccountFailure(gmsAuthErrorMessage(failure.message))
        } catch (_: IOException) {
            throw AccountFailure("GmsCore hesap hizmetine ulaşılamadı. Bağlantını kontrol edip yeniden dene.")
        } catch (_: Exception) {
            throw AccountFailure("GmsCore, WeTube’a hesap izni veremedi. Hesap hizmeti uygulama kimliğini kabul etmelidir.")
        }
        fun channel(access: String): NativeAccountProfile = nativeAccountProfile(Json.parseToJsonElement(
            nativeAccount("account/accounts_list", access).toString(),
        )) ?: throw AccountFailure("Hesap hizmeti etkin profili doğrulamadı. Hesap bağlanmadı.")
        var credential = authorize()
        mutable.update { it.copy(message = "Kanal doğrulanıyor…") }
        val channel = try {
            channel(credential.second)
        } catch (failure: AccountFailure) {
            if (!failure.rejectedGmsToken) throw failure
            mutable.update { it.copy(message = "Hesap izni yenileniyor…") }
            credential = authorize()
            mutable.update { it.copy(message = "Kanal doğrulanıyor…") }
            channel(credential.second)
        }
        val (name, access) = credential
        currentCoroutineContext().ensureActive()
        val title = channel.title
        syncJob?.cancel()
        homeJob?.cancel()
        musicHomeJob?.cancel()
        playlistsJob?.cancel()
        cancelCollectionLoads()
        saveSession(JSONObject().put("title", title).put("gmsAccount", name).put("avatar", channel.photo).put("handle", channel.handle))
        val libraryId = libraryIdentity(JSONObject().put("gmsAccount", name))
        val cachedLibrary = libraryCache.read(libraryId)
        savedLibrary = cachedLibrary
        lastGmsToken = access
        clearPending()
        mutable.update {
            it.copy(title = title, libraryAccountId = libraryId, librarySyncedAt = 0, avatarUrl = channel.photo, handle = channel.handle, commentAuthorChannelId = null, awaitingConsent = false, gmsConsentRequired = false, connectingGmsCore = false,
                nativeSession = true, sessionVersion = it.sessionVersion + 1, restartOffered = true,
                musicPlaylistCovers = emptyMap(), musicHome = null, musicHomeLoading = false, musicHomeError = null, musicHomeToken = null,
                musicHomeVisitor = null, musicHomePersonalized = false, musicHomeLoadedAt = 0, home = null, homeExhausted = false, recentHomeIds = emptyList(), homeCursor = null, homeNeedsRefresh = false, homeToken = null, homeError = null,
                watchSyncError = null, collections = emptyMap(), ratings = emptyMap(), pendingSaves = emptyMap(), playlistsReady = false, playlistsError = null,
                playlistsLoading = false, playlistsLoadingMore = false, playlistsToken = null, playlistsClient = null,
                subscriptions = emptyMap(), subscriptionAvatars = emptyMap(), subscriptionsReady = false,
                subscriptionsError = null, history = null, historyError = null, playlists = emptyMap(),
                message = "Hesap bağlandı.").restoreLibrary(cachedLibrary)
        }
        if (libraryNeedsRefresh(mutable.value.librarySyncedAt, System.currentTimeMillis())) syncAccountLibrary()
    }

    fun finishConnection(reopen: Boolean) {
        mutable.update { it.copy(restartOffered = false) }
        if (!reopen) sync()
    }

    fun begin(): String? {
        if (!configured || mutable.value.busy) return null
        val verifier = randomToken()
        val state = randomToken()
        store.edit().putString("state", state).putString("verifier", verifier)
            .putLong("started", System.currentTimeMillis()).apply()
        mutable.update { it.copy(awaitingConsent = true, message = null) }
        return Uri.parse("https://accounts.google.com/o/oauth2/v2/auth").buildUpon()
            .appendQueryParameter("client_id", BuildConfig.ACCOUNT_CLIENT_ID)
            .appendQueryParameter("redirect_uri", callback)
            .appendQueryParameter("response_type", "code")
            .appendQueryParameter("access_type", "offline")
            .appendQueryParameter("prompt", "select_account consent")
            .appendQueryParameter("scope", "https://www.googleapis.com/auth/youtube.force-ssl")
            .appendQueryParameter("state", state)
            .appendQueryParameter("code_challenge", accountPkceChallenge(verifier))
            .appendQueryParameter("code_challenge_method", "S256")
            .build().toString()
    }

    fun receive(uri: Uri): Boolean {
        if (uri.scheme != BuildConfig.ACCOUNT_CALLBACK_SCHEME) return false
        if (!configured || !uri.isHierarchical || uri.authority != null ||
            uri.encodedPath != "/oauth2redirect" || uri.fragment != null
        ) return false
        val expected = store.getString("state", null) ?: return false
        val actual = uri.getQueryParameters("state").singleOrNull() ?: return false
        if (!MessageDigest.isEqual(expected.toByteArray(), actual.toByteArray())) return false
        if (!pendingIsFresh()) {
            cancelConsent("Bağlantı süresi doldu. Hesabını yeniden seç.")
            return true
        }
        val verifier = store.getString("verifier", null) ?: return false
        clearPending()
        mutable.update { it.copy(awaitingConsent = false) }
        val code = uri.getQueryParameters("code").singleOrNull()
        if (code.isNullOrBlank() || code.length > 4096 || uri.getQueryParameter("error") != null) {
            mutable.update { it.copy(message = "Hesap bağlantısı iptal edildi.") }
            return true
        }
        viewModelScope.launch {
            // A recreated activity may receive the callback while the stored profile is loading.
            state.first { !it.busy }
            runOperation {
                val credentials = token(
                    "grant_type" to "authorization_code",
                    "code" to code,
                    "code_verifier" to verifier,
                    "redirect_uri" to callback,
                )
                val refresh = credentials.optString("refresh_token").takeIf { it.isNotBlank() }
                    ?: throw AccountFailure("Kalıcı oturum izni alınamadı. Yeniden bağlan.")
                val access = credentials.getString("access_token")
                val channel = api("channels", access).optJSONArray("items")?.optJSONObject(0)
                    ?: throw AccountFailure("Bu hesapta etkin bir kanal bulunamadı.")
                val title = channel.getJSONObject("snippet").getString("title")
                saveSession(title, refresh)
                mutable.update { it.copy(title = title, message = "Hesap bağlandı.") }
                try {
                    syncSubscriptions(access)
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    mutable.update {
                        it.copy(message = "Hesap bağlandı. Abonelikler yenilenemedi, yeniden deneyebilirsin.")
                    }
                }
            }
        }
        return true
    }

    fun cancelConsent(message: String? = null) {
        clearPending()
        mutable.update { it.copy(awaitingConsent = false, message = message) }
    }

    private fun pendingIsFresh(): Boolean =
        System.currentTimeMillis() - store.getLong("started", 0) in 0..600_000

    fun refreshIfStale() {
        if (mutable.value.canUseAccount && libraryNeedsRefresh(mutable.value.librarySyncedAt, System.currentTimeMillis()) &&
            android.os.SystemClock.elapsedRealtime() - lastSyncAt > 20_000) sync()
    }

    fun refreshSubscriptions() {
        if (!mutable.value.canUseAccount || subscriptionsSyncJob?.isActive == true || syncJob?.isActive == true) return
        val version = mutable.value.sessionVersion
        subscriptionsSyncJob = viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { syncSubscriptions(refreshAccess()) }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) {
                mutable.update { if (it.sessionVersion != version) it else it.copy(subscriptionsError = "Abonelikler yenilenemedi. Mevcut kanallar korundu.") }
            }
        }
    }

    fun sync() {
        if (!mutable.value.canUseAccount || syncJob?.isActive == true) return
        // Home starts alongside library sync and keeps an already running request.
        loadHome()
        val version = mutable.value.sessionVersion
        syncJob = viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { syncAccountLibrary() }
                if (mutable.value.sessionVersion != version) return@launch
                mutable.update { it.copy(ratings = emptyMap()) }
                mutable.value.collections.keys.toList().forEach { loadCollection(it, refresh = true) }
                loadPlaylists()
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) {
                mutable.update { if (it.sessionVersion != version) it else it.copy(
                    message = (error as? AccountFailure)?.message ?: "Hesap verileri yenilenemedi. Mevcut veriler korundu.") }
            }
        }
    }

    private val musicPlaylistLock = Mutex()
    private val musicCoverCache = linkedMapOf<String, Pair<Long, List<VideoItem>>>()
    internal suspend fun musicPlaylistVideos(id: String, limit: Int): List<VideoItem> = musicPlaylistLock.withLock {
        val version = mutable.value.sessionVersion
        check(mutable.value.canUseAccount && mutable.value.nativeSession) { "Liste için hesabını bağla." }
        val key = "$version:$id"
        if (limit <= 4) mutable.value.musicPlaylistCovers[id]?.let { return@withLock it.take(limit) }
        if (limit <= 4) musicCoverCache[key]?.takeIf {
            android.os.SystemClock.elapsedRealtime() - it.first in 0 until 300_000
        }?.let { return@withLock it.second.take(limit) }
        val tracks = kotlinx.coroutines.withTimeout(90_000) {
            readMusicPlaylist(allPages = limit > 4, maxItems = limit) { more ->
                check(mutable.value.sessionVersion == version) { "Hesap değişti. İşlemi yeniden başlat." }
                loadCollection(id, refresh = !more && mutable.value.collections[id]?.error != null, more = more)
                collectionJobs[id]?.join()
                check(mutable.value.sessionVersion == version) { "Hesap değişti. İşlemi yeniden başlat." }
                mutable.value.collections[id] ?: error("Liste yüklenemedi. Yeniden dene.")
            }
        }
        mutable.update { state -> if (state.sessionVersion != version) state else state.copy(
            musicPlaylistCovers = (state.musicPlaylistCovers + (id to tracks.take(4))).entries.toList().takeLast(24).associate { it.toPair() }) }
        musicCoverCache[key] = android.os.SystemClock.elapsedRealtime() to tracks.take(4)
        while (musicCoverCache.size > 24) musicCoverCache.remove(musicCoverCache.keys.first())
        tracks
    }

    fun loadCollection(id: String, refresh: Boolean = false, more: Boolean = false) {
        require(isAccountPlaylistId(id))
        val session = mutable.value
        val old = session.collections[id] ?: AccountCollection()
        if (!session.canUseAccount || !session.nativeSession || id in collectionWrites || (id == "LL" && likeJobs.values.any { it.isActive }) || collectionJobs[id]?.isActive == true ||
            (!refresh && !more && (old.loaded || old.error != null)) || (more && old.token == null)) return
        // Keep only special lists and the currently opened playlist in memory.
        if (id !in setOf("LL", "WL")) {
            collectionJobs.keys.filter { it !in setOf("LL", "WL", id) }.forEach { collectionJobs.remove(it)?.cancel() }
        }
        val retained = if (id in setOf("LL", "WL")) session.collections
            else session.collections.filterKeys { it in setOf("LL", "WL", id) }
        mutable.update { it.copy(collections = retained + (id to old.copy(loading = true, loadingMore = more, error = null))) }
        collectionJobs[id] = viewModelScope.launch {
            var responseEndpoint = if (more) old.endpoint else "browse"
            try {
                val result = withContext(Dispatchers.IO) {
                    val body = JSONObject()
                    if (more) body.put("continuation", old.token) else body.put("browseId", "VL$id")
                    val access = refreshAccess()
                    if (more) libraryRead { nativeRead(old.endpoint, access, body, old.client) }
                    else {
                        var result: Pair<JSONObject, String>? = null
                        var failure: AccountFailure? = null
                        for (client in listOf("WEB", "ANDROID", "TVHTML5")) {
                            try {
                                val page = libraryRead { nativeRead("browse", access, body, client) }
                                result = page
                                val data = Json.parseToJsonElement(page.first.toString())
                                if (nativePlaylistVideos(data).isNotEmpty() || nativePlaylistContinuation(data) != null) break
                            } catch (error: AccountFailure) {
                                if (error.rejectedGmsToken || error.httpStatus?.let { it != 400 } == true) throw error
                                failure = error
                            }
                        }
                        if (id == "LL" && result?.let { nativePlaylistVideos(Json.parseToJsonElement(it.first.toString())).isEmpty() } != false) {
                            try {
                            val library = libraryRead { nativeRead("browse", access, JSONObject().put("browseId", "FElibrary")) }
                            val linked = nativeLikedPlaylistId(Json.parseToJsonElement(library.first.toString()))
                            if (linked != null && linked != "LL") result = libraryRead { nativeRead("browse", access, JSONObject().put("browseId", "VL$linked")) }
                            } catch (error: AccountFailure) {
                                if (error.rejectedGmsToken || error.httpStatus?.let { it != 400 } == true) throw error
                            }
                        }
                        if (id == "LL" && result?.let { nativePlaylistVideos(Json.parseToJsonElement(it.first.toString())).isEmpty() } != false) {
                            for (client in listOf("TVHTML5", "ANDROID", "WEB")) {
                                try {
                                    val page = libraryRead { nativeRead("next", access, JSONObject().put("playlistId", "LL"), client) }
                                    val panel = nativeLikedPlaylistPanel(Json.parseToJsonElement(page.first.toString())) ?: continue
                                    if (nativePlaylistVideos(panel).isNotEmpty() || nativePlaylistContinuation(panel) != null) {
                                        result = JSONObject(panel.toString()) to page.second
                                        responseEndpoint = "next"
                                        break
                                    }
                                } catch (error: AccountFailure) {
                                    if (error.rejectedGmsToken || error.httpStatus?.let { it != 400 } == true) throw error
                                }
                            }
                        }
                        result ?: throw (failure ?: AccountFailure("Hesap listesi alınamadı."))
                    }
                }
                if (mutable.value.sessionVersion != session.sessionVersion) return@launch
                val decoded = withContext(Dispatchers.Default) {
                    val parsed = Json.parseToJsonElement(result.first.toString())
                    Triple(nativePlaylistVideos(parsed), nativePlaylistContinuation(parsed), nativePlaylistSetIds(parsed))
                }
                val videos = decoded.first
                val collection = AccountCollection(
                    videos = ((if (more) old.videos else emptyList()) + videos).distinctBy(VideoItem::id),
                    token = libraryContinuation(old.token, decoded.second, more, old.videos.map { it.id }.toSet(), videos.map { it.id }.toSet()), client = result.second, endpoint = responseEndpoint,
                    loaded = true, setIds = (if (more) old.setIds else emptyMap()) + decoded.third,
                )
                mutable.update { state ->
                    if (state.sessionVersion != session.sessionVersion) state else {
                        val merged = if (id == "LL") mergeConfirmedLikes(collection, state.collections[id], decoded.first, more) else collection
                        state.copy(collections = state.collections + (id to merged),
                            musicPlaylistCovers = (state.musicPlaylistCovers + (id to merged.videos.take(4))).entries.toList().takeLast(24).associate { entry -> entry.toPair() })
                    }
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) {
                mutable.update { if (it.sessionVersion != session.sessionVersion) it else it.copy(
                    collections = it.collections + (id to old.copy(loading = false, error = "Hesabındaki liste yüklenemedi. Yeniden dene."))) }
            } finally {
                if (mutable.value.sessionVersion == session.sessionVersion) mutable.update { state ->
                    val current = state.collections[id]
                    if (current == null) state else state.copy(collections = state.collections + (id to current.copy(loading = false, loadingMore = false)))
                }
            }
        }
    }

    fun createAccountPlaylist(title: String, privacy: String, video: VideoItem?, done: () -> Unit) = runOperation(collectionWrite = "PLAYLISTS") {
        playlistsJob?.cancel()
        val name = title.trim()
        check(isGmsSession())
        val payload = playlistCreationBody(name, privacy, video?.id)
        val access = refreshAccess()
        val clients = listOf("ANDROID", "WEB", "WEB_REMIX")
        var created: JSONObject? = null
        for ((index, client) in clients.withIndex()) {
            try {
                created = nativeAccount("playlist/create", access, JSONObject(payload.toString()), client)
                break
            } catch (failure: AccountFailure) {
                // Only an explicit rejection is safe to retry: a timeout may already have created the list.
                if (!retryPlaylistCreation(failure.httpStatus, index < clients.lastIndex)) throw failure
            }
        }
        val response = created ?: throw AccountFailure("Liste oluşturma işlemi tamamlanamadı.")
        val id = response.optString("playlistId").takeIf { it.startsWith("PL") && isAccountPlaylistId(it) }
            ?: throw AccountFailure("YouTube liste oluşturmayı doğrulamadı. Hesabını yenileyerek kontrol et.")
        mutable.update { it.copy(playlists = linkedMapOf(id to name).apply { putAll(it.playlists) }, playlistsError = null, message = "Liste hesabında oluşturuldu.") }
        mutable.value.libraryAccountId?.let { scope ->
            try { localLibrary.promotePlaylist(scope, id, mutable.value.playlists.keys.toList()) }
            catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { mutable.update { it.copy(message = "Liste oluşturuldu; sırası kaydedilemedi.") } }
        }
        withContext(Dispatchers.Main) { done() }
    }

    fun deleteAccountPlaylist(playlistId: String) = runOperation(collectionWrite = "PLAYLISTS") {
        require(playlistId.startsWith("PL") && isAccountPlaylistId(playlistId))
        check(isGmsSession())
        playlistsJob?.cancel()
        cancelCollectionLoads(playlistId)
        val access = refreshAccess()
        var response: JSONObject? = null
        for ((index, client) in listOf("ANDROID", "WEB", "WEB_REMIX").withIndex()) {
            try {
                response = nativeAccount("playlist/delete", access, JSONObject().put("playlistId", playlistId), client)
                break
            } catch (failure: AccountFailure) {
                if (!retryPlaylistCreation(failure.httpStatus, index < 2)) throw failure
            }
        }
        if (response == null || !playlistDeletionConfirmed(Json.parseToJsonElement(response.toString()))) {
            throw AccountFailure("Silme işlemi doğrulanamadı. Listeyi yenileyerek kontrol et; yalnızca kendi listelerini silebilirsin.")
        }
        mutable.update { it.copy(playlists = it.playlists - playlistId, collections = it.collections - playlistId,
            musicPlaylistCovers = it.musicPlaylistCovers - playlistId, message = "Liste YouTube hesabından silindi.") }
    }

    fun removeFromAccountPlaylist(playlistId: String, videoId: String) = runOperation(collectionWrite = playlistId) {
        require(isAccountPlaylistId(playlistId) && playlistId != "LL" && videoId.matches(Regex("[A-Za-z0-9_-]{11}")))
        check(isGmsSession()) { "Bu bağlantı liste düzenlemeyi desteklemiyor." }
        cancelCollectionLoads(playlistId)
        val access = refreshAccess()
        var setId = mutable.value.collections[playlistId]?.setIds?.get(videoId)
        if (setId == null) nativePages(access, "VL$playlistId") { page ->
            if (setId == null) setId = nativePlaylistSetIds(page)[videoId]
        }
        val itemId = setId ?: throw AccountFailure("Video listede bulunamadı. Listeyi yenileyip tekrar dene.")
        val action = JSONObject().put("action", "ACTION_REMOVE_VIDEO").put("setVideoId", itemId)
        val result = editAccountPlaylist(access, JSONObject().put("playlistId", playlistId).put("actions", JSONArray().put(action)))
        if (!playlistEditConfirmed(Json.parseToJsonElement(result.toString()))) {
            throw AccountFailure("Liste güncellenemedi. Listeyi düzenleme iznin olduğundan emin ol.")
        }
        mutable.update { state ->
            val old = state.collections[playlistId]
            state.copy(collections = if (old == null) state.collections else state.collections + (playlistId to old.withoutVideo(videoId)),
                message = "Video hesabındaki listeden kaldırıldı.")
        }
    }

    private fun removeWatchedFromWatchLater(video: VideoItem) {
        val version = mutable.value.sessionVersion
        runOperation(collectionWrite = "WL") {
            if (version != mutable.value.sessionVersion || historyRecording.incognito.value || !mutable.value.canUseAccount) return@runOperation
            val old = mutable.value.collections["WL"]
            if (old?.loaded == true && old.token == null && old.videos.none { it.id == video.id }) return@runOperation
            cancelCollectionLoads("WL")
            val access = refreshAccess()
            var setId = old?.setIds?.get(video.id)
            if (setId == null) nativePages(access, "VLWL", stopWhen = { setId != null }) { page ->
                setId = nativePlaylistSetIds(page)[video.id]
            }
            val entry = setId ?: return@runOperation
            val action = JSONObject().put("action", "ACTION_REMOVE_VIDEO").put("setVideoId", entry)
            val result = editAccountPlaylist(access, JSONObject().put("playlistId", "WL").put("actions", JSONArray().put(action)))
            if (!playlistEditConfirmed(Json.parseToJsonElement(result.toString()))) throw AccountFailure("İzlenen video Daha Sonra İzle’den kaldırılamadı. Daha sonra yeniden deneyebilirsin.")
            mutable.update { state ->
                val current = state.collections["WL"]
                if (state.sessionVersion != version || current == null) state else state.copy(collections = state.collections + ("WL" to current.withoutVideo(video.id)))
            }
        }
    }

    private val watchLaterScheduled = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()
    fun toggleWatchLater(video: VideoItem) {
        val clicked = mutable.value
        if (!clicked.canUseAccount || !video.id.matches(Regex("[A-Za-z0-9_-]{11}"))) return
        val desired = nextSaveChoice(clicked.collections["WL"]?.videos?.any { it.id == video.id } == true, clicked.pendingSaves[video.id])
        mutable.update { it.copy(pendingSaves = it.pendingSaves + (video.id to desired), message = null) }
        flushWatchLater(video, clicked.sessionVersion)
    }
    private fun flushWatchLater(video: VideoItem, version: Int) {
        if (!watchLaterScheduled.add(video.id)) return
        if (mutable.value.busy && pendingCollectionOperations.size >= 20) {
            watchLaterScheduled.remove(video.id)
            mutable.update { it.copy(pendingSaves = it.pendingSaves - video.id, message = "İşlem sırası dolu. Biraz sonra yeniden dene.") }
            return
        }
        runOperation(collectionWrite = "WL") {
            try {
                while (mutable.value.sessionVersion == version && video.id in mutable.value.pendingSaves) {
                    delay(180)
                    if (mutable.value.sessionVersion != version) break
                cancelCollectionLoads("WL")
                val access = refreshAccess()
                if (!isGmsSession()) throw AccountFailure("Bu bağlantıda Daha Sonra İzle eşitlemesi desteklenmiyor.")
                if (mutable.value.sessionVersion != version) break
                val desired = mutable.value.pendingSaves[video.id] ?: break
                val old = mutable.value.collections["WL"]
                val videos = linkedMapOf<String, VideoItem>()
                val setIds = linkedMapOf<String, String>()
                old?.videos?.forEach { videos[it.id] = it }
                setIds.putAll(old?.setIds.orEmpty())
                if (!desired && video.id !in setIds) {
                    nativePages(access, "VLWL", stopWhen = { video.id in setIds }) { page ->
                        nativePlaylistVideos(page).forEach { videos.putIfAbsent(it.id, it) }
                        setIds.putAll(nativePlaylistSetIds(page))
                    }
                }
                val action = if (desired) JSONObject().put("action", "ACTION_ADD_VIDEO").put("addedVideoId", video.id)
                    else setIds[video.id]?.let { JSONObject().put("action", "ACTION_REMOVE_VIDEO").put("setVideoId", it) }
                if (action != null) {
                    val result = editAccountPlaylist(access, JSONObject().put("playlistId", "WL").put("actions", JSONArray().put(action)))
                    setIds.putAll(nativePlaylistSetIds(Json.parseToJsonElement(result.toString())))
                    if (!playlistEditConfirmed(Json.parseToJsonElement(result.toString()))) throw AccountFailure("YouTube kaydetme işlemini doğrulamadı.")
                }
                if (desired) videos[video.id] = video else videos.remove(video.id)
                mutable.update { if (it.sessionVersion != version) it else it.copy(
                    collections = it.collections + ("WL" to (old ?: AccountCollection()).copy(videos = videos.values.toList(),
                        loaded = old?.loaded == true, loading = false, token = old?.token, error = null, setIds = if (desired) setIds else setIds - video.id)),
                    pendingSaves = settledSaveChoices(it.pendingSaves, video.id, desired),
                    message = if (it.pendingSaves[video.id] != desired) null else if (desired) "Hesabındaki Daha Sonra İzle’ye eklendi." else "Hesabındaki Daha Sonra İzle’den kaldırıldı.") }
                }
            } catch (error: Exception) {
                mutable.update { if (it.sessionVersion != version) it else it.copy(pendingSaves = it.pendingSaves - video.id) }
                throw error
            } finally {
                withContext(kotlinx.coroutines.NonCancellable + Dispatchers.Main.immediate) {
                    watchLaterScheduled.remove(video.id)
                    val current = mutable.value
                    if (current.canUseAccount && video.id in current.pendingSaves) flushWatchLater(video, current.sessionVersion)
                }
            }
        }
    }

    fun loadMusicHome(more: Boolean = false, refresh: Boolean = false) {
        val current = mutable.value
        val now = android.os.SystemClock.elapsedRealtime()
        if (current.restoring || musicHomeJob?.isActive == true ||
            (more && current.musicHomeToken == null) ||
            (!more && !refresh && current.musicHome != null && current.musicHomePersonalized == (current.canUseAccount && current.nativeSession) && now - current.musicHomeLoadedAt in 0 until 300_000)) return
        val version = current.sessionVersion
        mutable.update { it.copy(musicHomeLoading = true, musicHomeError = null) }
        musicHomeJob = viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val personalized = if (more) current.musicHomePersonalized else current.canUseAccount && current.nativeSession
                    val access = if (personalized) refreshAccess() else null
                    var token = if (more) current.musicHomeToken else null
                    var visitor = if (more) current.musicHomeVisitor else null
                    val visited = hashSetOf<String>()
                    var page = NativeHomePage(emptyList(), null, null)
                    for (attempt in 0 until 3) {
                        val body = JSONObject().apply {
                            if (token == null) put("browseId", "FEmusic_home") else put("continuation", token)
                        }
                        val response = nativeAccount("browse", access, body, "WEB_REMIX", visitor)
                        page = nativeMusicHomePage(Json.parseToJsonElement(response.toString()))
                        visitor = page.visitor ?: visitor
                        val next = page.token?.takeIf { it != token && visited.add(it) }
                        page = page.copy(token = next, visitor = visitor)
                        if (page.videos.isNotEmpty() || next == null) break
                        token = next
                    }
                    check(page.videos.isNotEmpty()) { "Müzik önerileri alınamadı." }
                    page.copy(videos = recommendationEngine.rank(page.videos, maxPerCreator = 3)) to personalized
                }
                mutable.update { if (it.sessionVersion != version) it else it.copy(
                    musicHome = ((if (more) current.musicHome.orEmpty() else emptyList()) + result.first.videos).distinctBy(VideoItem::id).take(200),
                    musicHomeToken = result.first.token.takeUnless { (if (more) current.musicHome.orEmpty().size else 0) + result.first.videos.size >= 200 },
                    musicHomeVisitor = result.first.visitor, musicHomePersonalized = result.second,
                    musicHomeLoadedAt = android.os.SystemClock.elapsedRealtime()) }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { mutable.update { if (it.sessionVersion != version) it else it.copy(musicHomeError = "Müzik önerileri şu anda alınamıyor.") } }
            finally { mutable.update { if (it.sessionVersion != version) it else it.copy(musicHomeLoading = false) } }
        }
    }

    fun loadHome(more: Boolean = false, refresh: Boolean = false) {
        val current = mutable.value
        if (!current.canUseAccount || !current.nativeSession ||
            (!more && !refresh && current.home != null) || (more && current.homeExhausted)) return
        if (homeJob?.isActive == true) {
            if (!refresh || more) return
            homeJob?.cancel()
        }
        if (!more) { homePageTokens.clear(); homeEmptyPages = 0 }
        else if (current.homeToken != null && !acceptHomePageToken(homePageTokens, current.homeToken)) {
            mutable.update { it.copy(homeToken = null, homeExhausted = true) }
            return
        }
        val generation = ++homeGeneration
        val identity = current.sessionVersion
        val initial = !more && !refresh && current.home == null
        val seen = homeExcludedIds(current.home.orEmpty(), current.recentHomeIds, refreshing = refresh && !more)
        mutable.update { it.copy(homeLoading = true, homeRefreshing = refresh && !more, homeError = null,
            homeExhausted = if (refresh) false else it.homeExhausted) }
        homeJob = viewModelScope.launch {
            try {
                val result = withContext(Dispatchers.IO) {
                    val access = refreshAccess()
                    val resume = usableHomeCursor(current.homeCursor, System.currentTimeMillis())
                    var token = initialHomeToken(more, refresh || initial, current.homeNeedsRefresh, current.homeToken, resume)
                    var client = if (token != null) resume?.client else null
                    var visitor = if (token != null) resume?.visitor else null
                    val visited = hashSetOf<String>()
                    var fallback = emptyList<VideoItem>()
                    var page = NativeHomePage(emptyList(), null, null)
                    var fresh = emptyList<VideoItem>()
                    for (attempt in 0 until 3) {
                        val body = JSONObject()
                        if (token == null) body.put("browseId", "FEwhat_to_watch") else body.put("continuation", token)
                        val response = try { playback.awaitVideoNetworkPriority(); nativeRead("browse", access, body, client, visitor) }
                        catch (error: AccountFailure) {
                            if (token == null || error.httpStatus != 400) throw error
                            token = null; client = null; visitor = null
                            continue
                        }
                        client = response.second
                        page = nativeHomePage(Json.parseToJsonElement(response.first.toString()))
                        visitor = page.visitor ?: visitor
                        val allowed = recommendationEngine.generalFeed(page.videos)
                        if (fallback.isEmpty()) fallback = allowed
                        fresh = freshAccountHome(allowed, seen)
                        val next = page.token?.takeIf { visited.add(it) && it != token }
                        page = page.copy(token = next)
                        if (fresh.isNotEmpty() || next == null) break
                        token = next
                    }
                    val items = recommendationEngine.generalFeed(homeResultItems(fresh, fallback, more || refresh))
                    Triple(items, page.copy(visitor = visitor), client)
                }
                if (mutable.value.sessionVersion != identity || homeGeneration != generation) return@launch
                val items = result.first
                val cursor = result.second.token?.let { token -> result.third?.let { client ->
                    HomeCursor(token, client, result.second.visitor, System.currentTimeMillis())
                } }
                if (items.isEmpty()) {
                    homeEmptyPages++
                    if (current.home == null) throw AccountFailure("Hesabın önerileri alınamadı.")
                    mutable.update { if (it.sessionVersion != identity || homeGeneration != generation) it else it.copy(homeToken = result.second.token, homeCursor = cursor, homeNeedsRefresh = false, homeError = null,
                        homeExhausted = result.second.token == null || !homeRetryAllowed(homeEmptyPages)) }
                    return@launch
                }
                homeEmptyPages = 0
                val previous = dev.PLACEHOLDER.app.data.repository.generalFeedVideos(current.home.orEmpty(), recommendationEngine.currentProfile())
                val loaded = if (more) appendHomeVideos(previous, items) else items.take(HOME_WINDOW_SIZE)
                mutable.update { if (it.sessionVersion != identity || homeGeneration != generation) it else it.copy(home = loaded, homeCursor = cursor, homeNeedsRefresh = false,
                    homeExhausted = homePageExhausted(items.isNotEmpty(), result.second.token, true),
                    recentHomeIds = (items.map { video -> video.id } + it.recentHomeIds).distinct().take(400),
                    homeToken = result.second.token) }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) {
                if (homeGeneration == generation) current.homeToken?.let(homePageTokens::remove)
                mutable.update { if (it.sessionVersion != identity || homeGeneration != generation) it else it.copy(homeError = (error as? AccountFailure)?.message ?: "Bağlantı şu anda tamamlanamadı.") } }
            finally { mutable.update { if (it.sessionVersion != identity || homeGeneration != generation) it else it.copy(homeLoading = false, homeRefreshing = false) } }
        }
    }

    private suspend fun reportWatch(video: VideoItem, position: Long, sessionVersion: Int) {
        fun active() = mutable.value.sessionVersion == sessionVersion && mutable.value.canUseAccount &&
            HistoryKind.WATCH !in historyRecording.paused.value && !historyRecording.incognito.value
        if (!active()) return
        val access = refreshAccess()
        var tracking: JSONObject? = null
        var selectedClient = "TVHTML5"
        for (client in listOf("TVHTML5", "WEB", "ANDROID")) {
            try {
                val response = libraryRead { nativeAccount("player", access, JSONObject().put("videoId", video.id)
                    .put("racyCheckOk", true).put("contentCheckOk", true)
                    .put("playbackContext", JSONObject().put("contentPlaybackContext", JSONObject()
                        .put("vis", 0).put("splay", false).put("lactMilliseconds", "-1"))), client) }
                currentCoroutineContext().ensureActive()
                val playerResponse = response.optJSONObject("playerResponse") ?: response
                if (playerResponse.optJSONObject("videoDetails")?.optString("videoId") != video.id) continue
                tracking = playerResponse.optJSONObject("playbackTracking")?.takeIf {
                    !it.optJSONObject("videostatsPlaybackUrl")?.optString("baseUrl").isNullOrBlank()
                }
                if (tracking != null) { selectedClient = client; break }
            } catch (failure: AccountFailure) {
                if (failure.rejectedGmsToken || failure.httpStatus?.let { it != 400 } == true) throw failure
            }
        }
        val urls = tracking ?: throw AccountFailure("YouTube izleme kayıt adresi vermedi.")
        if (!active()) return
        val nonce = randomToken().take(16)
        val trackingHeaders = mapOf("User-Agent" to accountUserAgent(selectedClient), "Origin" to "https://www.youtube.com")
        val watch = urls.optJSONObject("videostatsPlaybackUrl")?.optString("baseUrl")
            ?.takeIf(String::isNotBlank) ?: throw AccountFailure("YouTube izleme kayıt adresi vermedi.")
        request(accountWatchUrl(watch, nonce, clientKind = selectedClient), access, headers = trackingHeaders,
            jsonResponse = false, invalidateGmsToken = false)
        currentCoroutineContext().ensureActive()
        if (!active()) return
        urls.optJSONObject("videostatsWatchtimeUrl")?.optString("baseUrl")?.takeIf(String::isNotBlank)?.let {
            request(accountWatchUrl(it, nonce, position, selectedClient), access, headers = trackingHeaders,
                jsonResponse = false, invalidateGmsToken = false)
        }
        val recent = linkedMapOf<String, VideoItem>()
        for (attempt in 0 until 3) {
            if (!active()) return
            if (attempt > 0) delay(2_000L * attempt)
            recent.clear()
            nativePages(access, "FEhistory", limit = 1) { page -> nativeHistoryEntries(page).forEach { recent.putIfAbsent(it.id, it) } }
            if (video.id in recent) {
                reportedWatches.add("$sessionVersion:${video.id}")
                if (reportedWatches.size > 100) reportedWatches.firstOrNull()?.let(reportedWatches::remove)
                break
            }
        }
        currentCoroutineContext().ensureActive()
        mutable.update { if (it.sessionVersion != sessionVersion) it else it.copy(history = recent.values.toList(), homeNeedsRefresh = it.homeNeedsRefresh || video.id in recent, watchSyncError =
            if (video.id in recent) null else "İzleme bildirildi; YouTube geçmişinde görünmesi henüz doğrulanmadı.") }
    }

    private suspend fun preloadLibrary() = withContext(Dispatchers.Main) {
        if (!mutable.value.nativeSession || !mutable.value.canUseAccount) return@withContext
        loadCollection("WL")
        loadCollection("LL")
        if (!mutable.value.playlistsReady && !mutable.value.playlistsLoading && mutable.value.playlistsError == null) loadPlaylists()
    }

    private suspend fun syncAccountLibrary() {
        lastSyncAt = android.os.SystemClock.elapsedRealtime()
        val access = try {
            refreshAccess()
        } catch (error: AccountFailure) {
            mutable.update { it.copy(subscriptionsError = error.message, historyError = error.message) }
            throw error
        } catch (error: IOException) {
            mutable.update { it.copy(subscriptionsError = "Hesap bağlantısı kurulamadı.", historyError = "Hesap bağlantısı kurulamadı.") }
            throw error
        }
        mutable.update { it.copy(subscriptionsError = null, historyError = null) }
        preloadLibrary()
        kotlinx.coroutines.coroutineScope {
            if (mutable.value.nativeSession) launch {
                val version = mutable.value.sessionVersion
                try {
                    val response = libraryRead { nativeAccount("account/accounts_list", access) }
                    val profile = nativeAccountProfile(Json.parseToJsonElement(response.toString()))
                    if (profile != null && mutable.value.sessionVersion == version) {
                        readSession()?.let { saveSession(it.put("title", profile.title).put("avatar", profile.photo).put("handle", profile.handle)) }
                        mutable.update { if (it.sessionVersion != version) it else it.copy(title = profile.title, avatarUrl = profile.photo, handle = profile.handle) }
                    }
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { /* Cached profile remains available when offline. */ }
            }
            launch {
                try {
                    syncSubscriptions(access)
                } catch (error: CancellationException) {
                    throw error
                } catch (error: AccountFailure) {
                    mutable.update { it.copy(subscriptionsError = error.message) }
                } catch (_: Exception) {
                    mutable.update { it.copy(subscriptionsError = "YouTube abonelikleri yüklenemedi.") }
                }
            }
            if (mutable.value.nativeSession) launch {
                mutable.update { it.copy(historyLoading = true) }
                try {
                    val recent = linkedMapOf<String, VideoItem>()
                    nativePages(access, "FEhistory", limit = 3) { page ->
                        nativeHistoryEntries(page).forEach { recent.putIfAbsent(it.id, it) }
                        if (recent.isNotEmpty()) mutable.update { state ->
                            if (state.history == null) state.copy(history = recent.values.toList()) else state
                        }
                    }
                    if (recent.isEmpty()) throw AccountFailure("YouTube izleme geçmişi boş veya bu oturumda erişilemiyor.")
                    mutable.update { it.copy(history = recent.values.toList()) }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: AccountFailure) {
                    mutable.update { it.copy(historyError = error.message) }
                } catch (_: Exception) {
                    mutable.update { it.copy(historyError = "YouTube izleme geçmişi yüklenemedi.") }
                } finally {
                    mutable.update { it.copy(historyLoading = false) }
                }
            }
        }
        if (mutable.value.subscriptionsError == null && mutable.value.historyError == null) {
            mutable.update { it.copy(librarySyncedAt = System.currentTimeMillis()) }
        }
    }

    fun setSubscribed(channelId: String, title: String, subscribed: Boolean) = runOperation(collectionWrite = "SUB:$channelId") {
        require(channelId.matches(Regex("UC[A-Za-z0-9_-]{22}")))
        val access = refreshAccess()
        if (isGmsSession()) {
            nativeAccount(if (subscribed) "subscription/subscribe" else "subscription/unsubscribe", access,
                JSONObject().put("channelIds", JSONArray().put(channelId))
                    .put("params", if (subscribed) "EgIIAhgA" else "CgIIAhgA"))
            mutable.update { it.copy(
                homeNeedsRefresh = true, subscriptions = if (subscribed) it.subscriptions + (channelId to title) else it.subscriptions - channelId,
                message = if (subscribed) "Hesabınla abone oldun." else "Abonelik hesabından kaldırıldı.",
            ) }
            return@runOperation
        }
        val existing = request(
            "https://www.googleapis.com/youtube/v3/subscriptions?part=id&mine=true&forChannelId=$channelId",
            access,
        ).optJSONArray("items")?.optJSONObject(0)?.optString("id")?.takeIf(String::isNotBlank)
        if (subscribed && existing == null) {
            val resource = JSONObject().put("kind", "youtube#channel").put("channelId", channelId)
            request("https://www.googleapis.com/youtube/v3/subscriptions?part=snippet", access,
                json = JSONObject().put("snippet", JSONObject().put("resourceId", resource)))
        } else if (!subscribed && existing != null) {
            request(
                "https://www.googleapis.com/youtube/v3/subscriptions?id=${URLEncoder.encode(existing, "UTF-8")}",
                access, method = "DELETE",
            )
        }
        mutable.update {
            it.copy(
                homeNeedsRefresh = true, subscriptions = if (subscribed) it.subscriptions + (channelId to title)
                else it.subscriptions - channelId,
                message = if (subscribed) "Hesabınla abone oldun." else "Abonelik hesabından kaldırıldı.",
            )
        }
    }

    fun toggleLike(videoId: String, selectedVideo: VideoItem? = null) {
        val old = mutable.value
        if (!old.canUseAccount || !videoId.matches(Regex("[A-Za-z0-9_-]{11}")) || likeJobs[videoId]?.isActive == true) return
        val wasLiked = old.ratings[videoId] ?: (old.collections["LL"]?.videos?.any { it.id == videoId } == true)
        val desired = !wasLiked
        val video = selectedVideo?.takeIf { it.id == videoId } ?: playback.status.value.video?.takeIf { it.id == videoId }
        mutable.update { it.copy(ratings = it.ratings + (videoId to desired), message = null) }
        likeJobs[videoId] = viewModelScope.launch {
            try {
                cancelCollectionLoads("LL")
                withContext(Dispatchers.IO) {
                    val access = refreshAccess()
                    if (mutable.value.sessionVersion != old.sessionVersion) return@withContext
                    if (old.nativeSession) nativeAccount(if (desired) "like/like" else "like/removelike", access,
                        JSONObject().put("target", JSONObject().put("videoId", videoId)))
                    else request("https://www.googleapis.com/youtube/v3/videos/rate?id=$videoId&rating=${if (desired) "like" else "none"}",
                        access, method = "POST")
                }
                mutable.update { state ->
                    if (state.sessionVersion != old.sessionVersion) state else {
                        val collection = state.collections["LL"] ?: AccountCollection()
                        state.copy(homeNeedsRefresh = true, collections = state.collections + ("LL" to collection.copy(
                            videos = if (desired) (listOfNotNull(video) + collection.videos).distinctBy(VideoItem::id)
                                else collection.videos.filterNot { it.id == videoId }, loading = false, loadingMore = false,
                            localRatings = collection.localRatings + (videoId to desired))))
                    }
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (error: Exception) {
                mutable.update { if (it.sessionVersion != old.sessionVersion) it else it.copy(
                    ratings = it.ratings + (videoId to wasLiked),
                    message = (error as? AccountFailure)?.message ?: "Beğeni hesabına kaydedilemedi. Yeniden dene.") }
            } finally {
                likeJobs.remove(videoId)
                if (mutable.value.sessionVersion == old.sessionVersion && mutable.value.collections["LL"]?.loaded != true) loadCollection("LL")
            }
        }
    }

    fun loadPlaylists() = loadPlaylistPage(false)
    fun morePlaylists() = loadPlaylistPage(true)

    private suspend fun readPlaylistCatalog(access: String): Pair<JSONObject, String> {
        var empty: Pair<JSONObject, String>? = null
        var rejected: AccountFailure? = null
        for (browse in listOf("FEplaylist_aggregation", "FElibrary")) {
            for (client in listOf("WEB", "ANDROID", "TVHTML5")) {
                try {
                    val page = libraryRead { nativeRead("browse", access, JSONObject().put("browseId", browse), client) }
                    val parsed = Json.parseToJsonElement(page.first.toString())
                    if (nativeAccountEntries(parsed, playlists = true).isNotEmpty() || nativeContinuation(parsed) != null) return page
                    if (page.first.has("contents")) empty = page
                } catch (error: AccountFailure) {
                    if (error.rejectedGmsToken || error.httpStatus?.let { it != 400 } == true) throw error
                    rejected = error
                }
            }
        }
        return empty ?: throw (rejected ?: AccountFailure("Hesap listeleri okunamadı."))
    }

    private fun loadPlaylistPage(more: Boolean) {
        val old = mutable.value
        if (!old.canUseAccount || "PLAYLISTS" in collectionWrites || playlistsJob?.isActive == true || (more && old.playlistsToken == null)) return
        mutable.update { it.copy(playlistsLoading = true, playlistsLoadingMore = more, playlistsError = null) }
        playlistsJob = viewModelScope.launch {
            try {
                val page = withContext(Dispatchers.IO) {
                    val access = refreshAccess()
                    if (old.nativeSession) {
                        if (more) libraryRead { nativeRead("browse", access, JSONObject().put("continuation", old.playlistsToken), old.playlistsClient) }
                        else readPlaylistCatalog(access)
                    } else api("playlists", access, if (more) old.playlistsToken else null) to "DATA"
                }
                if (mutable.value.sessionVersion != old.sessionVersion) return@launch
                val parsed = withContext(Dispatchers.Default) { Json.parseToJsonElement(page.first.toString()) }
                val names = if (old.nativeSession) nativeAccountEntries(parsed, playlists = true) else buildMap {
                    val items = page.first.optJSONArray("items") ?: JSONArray()
                    for (index in 0 until items.length()) items.getJSONObject(index).let {
                        put(it.getString("id"), it.getJSONObject("snippet").getString("title"))
                    }
                }
                val token = if (old.nativeSession) nativeContinuation(parsed) else page.first.optString("nextPageToken").takeIf(String::isNotBlank)
                mutable.update { it.copy(playlists = (if (more) old.playlists else emptyMap()) + names,
                    playlistsReady = true, playlistsToken = libraryContinuation(old.playlistsToken, token, more, old.playlists.keys, names.keys), playlistsLoadingMore = false,
                    playlistsClient = page.second, playlistsError = null) }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { mutable.update { if (it.sessionVersion != old.sessionVersion) it else it.copy(playlistsError = "Hesap listeleri yüklenemedi. Yeniden dene.") } }
            finally { mutable.update { if (it.sessionVersion != old.sessionVersion) it else it.copy(playlistsLoading = false, playlistsLoadingMore = false) } }
        }
    }

    fun addToPlaylist(playlistId: String, videoId: String, onSaved: () -> Unit) = runOperation(collectionWrite = playlistId) {
        cancelCollectionLoads(playlistId)
        require(playlistId in mutable.value.playlists && videoId.matches(Regex("[A-Za-z0-9_-]{11}")))
        if (isGmsSession()) {
            val result = editAccountPlaylist(refreshAccess(), JSONObject().put("playlistId", playlistId)
                .put("actions", JSONArray().put(JSONObject().put("action", "ACTION_ADD_VIDEO").put("addedVideoId", videoId))))
            if (!playlistEditConfirmed(Json.parseToJsonElement(result.toString()))) {
                throw AccountFailure("YouTube listeye eklemeyi doğrulamadı. Hesabındaki listeyi kontrol et.")
            }
            mutable.update { it.copy(collections = it.collections - playlistId, message = "Video hesabındaki listeye eklendi.") }
            withContext(Dispatchers.Main) { onSaved() }
            return@runOperation
        }
        val resource = JSONObject().put("kind", "youtube#video").put("videoId", videoId)
        val snippet = JSONObject().put("playlistId", playlistId).put("resourceId", resource)
        request("https://www.googleapis.com/youtube/v3/playlistItems?part=snippet", refreshAccess(),
            json = JSONObject().put("snippet", snippet))
        mutable.update { it.copy(message = "Video hesabındaki listeye eklendi.") }
        withContext(Dispatchers.Main) { onSaved() }
    }

    fun communityInteraction(post: dev.PLACEHOLDER.app.model.CommunityPost, choice: Int? = null,
        unlike: Boolean = false, comment: String? = null,
        done: (dev.PLACEHOLDER.app.model.CommunityPost) -> Unit) = runOperation {
        if (!mutable.value.nativeSession || !mutable.value.canUseAccount)
            throw AccountFailure("Topluluk etkileşimleri için çevrim içi hesabını bağla.")
        val sessionVersion = mutable.value.sessionVersion
        val access = refreshAccess()
        if (comment != null) require(comment.isNotBlank() && comment.length <= 10_000)
        val failures = mutableListOf<String>()
        fun failed(stage: String, client: String, status: Int? = null) {
            failures += "$client:$stage:${status ?: "no-command"}"
            accountDiagnostics.edit()
                .putString("community", failures.joinToString("; ")).apply()
        }
        for (client in listOf("WEB", "ANDROID", "TVHTML5")) {
            val fresh: dev.PLACEHOLDER.app.model.CommunityPost
            var stage = "channel-posts"
            try {
                var response: JSONObject
                if (post.channelId != null || post.detailParams != null) {
                    stage = "post-details"
                    val request = post.channelId?.let { JSONObject(communityPostRequest(post.id, it).toString()) }
                        ?: JSONObject().put("browseId", post.detailBrowseId).put("params", post.detailParams)
                    response = nativeRead("browse", access, request, pinnedClient = client).first
                } else {
                    val channelId = post.channelId ?: throw AccountFailure("Gönderinin kanal bilgisi eksik. Topluluk sekmesini yeniden aç.")
                    val channel = nativeRead("browse", access, JSONObject().put("browseId", channelId), pinnedClient = client).first
                    val request = communityPostsRequest(Json.parseToJsonElement(channel.toString()), channelId)
                        ?: throw AccountFailure("Gönderi bağlantısı alınamadı. Topluluk sekmesini yeniden aç.")
                    response = nativeRead("browse", access, JSONObject(request.toString()), pinnedClient = client).first
                }
                var page = browse.parseCommunity(response.toString())
                var candidate = page.items.firstOrNull { it.id == post.id }
                val seen = mutableSetOf<String>()
                while (candidate == null && post.detailParams == null && page.nextPageToken != null && seen.size < 8) {
                    val token = page.nextPageToken ?: break
                    if (!seen.add(token)) break
                    response = nativeRead("browse", access, JSONObject().put("continuation", token), pinnedClient = client,
                        visitor = response.optJSONObject("responseContext")?.optString("visitorData")?.takeIf(String::isNotBlank)).first
                    page = browse.parseCommunity(response.toString())
                    candidate = page.items.firstOrNull { it.id == post.id }
                }
                fresh = candidate?.let { it.copy(channelId = it.channelId ?: post.channelId,
                    detailParams = it.detailParams ?: post.detailParams,
                    channelPostsParams = it.channelPostsParams ?: post.channelPostsParams) } ?: run {
                    failed("post-empty", client)
                    android.util.Log.w("WeTubeCommunity", "client=$client missing=post")
                    continue
                }
                val action = if (comment != null) {
                    if (post.channelId == null && post.detailParams == null) {
                        val params = fresh.detailParams ?: continue
                        response = nativeRead("browse", access, JSONObject().put("browseId", fresh.detailBrowseId)
                            .put("params", params), pinnedClient = client).first
                    }
                    var discussion = browse.parseCommunityDiscussion(response.toString())
                    if (discussion.createAction == null) {
                        val cursor = communityCommentsCursor(Json.parseToJsonElement(response.toString()))
                            ?: fresh.channelId?.let { CommunityCommentsCursor(communityPostCommentsToken(post.id, it), "browse") } ?: run {
                            failed("comments-missing", client)
                            android.util.Log.w("WeTubeCommunity", "client=$client missing=comments-cursor")
                            continue
                        }
                        stage = "comment-section"
                        response = nativeRead(cursor.endpoint, access, JSONObject().put("continuation", cursor.token), pinnedClient = client,
                            visitor = response.optJSONObject("responseContext")?.optString("visitorData")?.takeIf(String::isNotBlank)).first
                        discussion = browse.parseCommunityDiscussion(response.toString())
                    }
                    discussion.createAction
                } else if (choice != null) fresh.choices.getOrNull(choice)?.action
                else if (unlike) fresh.unlikeAction else fresh.likeAction
                val command = action ?: run {
                    failed("command-missing", client)
                    android.util.Log.w("WeTubeCommunity", "client=$client missing=command kind=${if (comment != null) "comment" else if (choice != null) "poll" else "like"}")
                    null
                } ?: continue
                require(command.endpoint in setOf("comment/perform_comment_action", "comment/create_comment", "like/like", "like/removelike", "like/dislike"))
                val body = JSONObject(command.payload)
                if (comment != null) body.put("commentText", comment)
                if (mutable.value.sessionVersion != sessionVersion) throw CancellationException("Account changed")
                stage = command.endpoint
                nativeAccount(command.endpoint, access, body, client, response.optJSONObject("responseContext")?.optString("visitorData")?.takeIf(String::isNotBlank))
            } catch (failure: AccountFailure) {
                failed(if (failure.unsupportedClient) "session-rejected" else stage, client, failure.httpStatus)
                android.util.Log.w("WeTubeCommunity", "$stage client=$client status=${failure.httpStatus}")
                // Only an explicit rejection is safe to retry; rebuild all commands for the next client.
                if (failure.httpStatus == 400 || failure.unsupportedClient) continue
                throw failure
            }
            val updated = fresh.copy(liked = if (choice == null && comment == null) !unlike else fresh.liked,
                choices = fresh.choices.mapIndexed { index, item -> if (choice == null) item else item.copy(selected = index == choice) })
            withContext(Dispatchers.Main) {
                if (mutable.value.sessionVersion == sessionVersion) {
                    mutable.update { it.copy(message = dev.PLACEHOLDER.app.common.UiText.text("community_action_done")) }
                    done(updated)
                }
            }
            return@runOperation
        }
        val reason = when {
            failures.any { it.startsWith("WEB:session-rejected:") } -> "YouTube, topluluk için hesap oturumunu kabul etmedi. Video hesabı bağlantısı tek başına topluluk izni sağlamıyor."
            failures.any { it.startsWith("WEB:post-details:") } -> "Gönderi hesap oturumunda açılamadı. Topluluk ekranını yenileyip tekrar dene."
            failures.any { it.startsWith("WEB:comment-section:") } -> "Gönderinin yorum izni alınamadı. Yorumlar bu oturumda kullanılamıyor."
            failures.any { it.startsWith("WEB:command-missing:") } -> "YouTube bu oturum için beğeni veya yorum izni göndermedi. İşlem uygulanmadı."
            else -> "YouTube topluluk işlemini reddetti. İşlem uygulanmadı; hesabının topluluk erişimini kontrol et."
        }
        throw AccountFailure(reason)
    }

    fun postComment(videoId: String, text: String, onPosted: (dev.PLACEHOLDER.app.model.CommentItem) -> Unit) = runOperation {
        require(videoId.matches(Regex("[A-Za-z0-9_-]{11}")) && text.length in 1..10_000)
        val access = refreshAccess()
        val author = mutable.value
        fun posted(response: JSONObject): dev.PLACEHOLDER.app.model.CommentItem {
            val id = nativeNodes(Json.parseToJsonElement(response.toString())).firstNotNullOfOrNull { node ->
                (node["commentId"] as? kotlinx.serialization.json.JsonPrimitive)?.content?.takeIf(::isReplyParentId)
            } ?: response.optJSONObject("snippet")?.optJSONObject("topLevelComment")?.optString("id")?.takeIf(::isReplyParentId)
              ?: "local-posted:${java.util.UUID.randomUUID()}"
            return dev.PLACEHOLDER.app.model.CommentItem(id, author.title ?: author.handle.orEmpty(), text,
                authorUrl = author.commentAuthorChannelId?.let { "https://www.youtube.com/channel/$it" },
                avatarUrl = author.avatarUrl, likeCount = 0, postedByViewer = true)
        }
        if (isGmsSession()) {
            val response = nativeAccount("comment/create_comment", access, JSONObject().put("commentText", text)
                .put("createCommentParams", nativeCommentParams(videoId)))
            withContext(Dispatchers.Main) { onPosted(posted(response)) }
            return@runOperation
        }
        val video = request("https://www.googleapis.com/youtube/v3/videos?part=snippet&id=$videoId", access)
            .optJSONArray("items")?.optJSONObject(0)
            ?: throw AccountFailure("Video bulunamadı.")
        val channelId = video.getJSONObject("snippet").getString("channelId")
        val snippet = JSONObject().put("videoId", videoId).put("channelId", channelId)
            .put("topLevelComment", JSONObject().put("snippet", JSONObject().put("textOriginal", text)))
        val response = request("https://www.googleapis.com/youtube/v3/commentThreads?part=snippet", access,
            json = JSONObject().put("snippet", snippet))
        withContext(Dispatchers.Main) { onPosted(posted(response)) }
    }

    internal fun resolveCommentAuthor() {
        val current = mutable.value
        if (!current.canUseAccount || current.commentAuthorChannelId != null) return
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val handle = current.handle?.takeIf { it.startsWith('@') && it.length <= 100 && it.none { char -> char == '/' || char == '\\' || char.isISOControl() } }
                val id = if (handle != null) {
                    val url = java.net.URI("https", "www.youtube.com", "/$handle", null).toASCIIString()
                    browse.channel(url).id
                } else if (!current.nativeSession) request("https://www.googleapis.com/youtube/v3/channels?part=id&mine=true", refreshAccess())
                    .optJSONArray("items")?.optJSONObject(0)?.optString("id") else null
                if (id?.matches(Regex("UC[A-Za-z0-9_-]{22}")) == true) mutable.update {
                    if (it.sessionVersion == current.sessionVersion && it.canUseAccount) it.copy(commentAuthorChannelId = id) else it
                }
            } catch (cancelled: CancellationException) { throw cancelled }
            catch (_: Exception) { /* The comment list remains usable without ownership metadata. */ }
        }
    }

    internal fun communityCommentInteraction(post: dev.PLACEHOLDER.app.model.CommunityPost,
        comment: dev.PLACEHOLDER.app.model.CommentItem, operation: CommentOperation, text: String?, done: () -> Unit) = runOperation {
        if (!mutable.value.canUseAccount || !isGmsSession()) throw AccountFailure("Bu işlem için çevrim içi hesabını bağla.")
        require(isReplyParentId(comment.id))
        val version = mutable.value.sessionVersion
        val access = refreshAccess()
        for (client in listOf("WEB", "ANDROID")) {
            try {
                val request = post.channelId?.let { JSONObject(communityPostRequest(post.id, it).toString()) }
                    ?: JSONObject().put("browseId", post.detailBrowseId).put("params", post.detailParams ?: throw AccountFailure("Gönderiyi yeniden açıp tekrar deneyebilirsin."))
                var response = nativeRead("browse", access, request, pinnedClient = client).first
                val cursor = communityCommentsCursor(Json.parseToJsonElement(response.toString()))
                    ?: post.channelId?.let { CommunityCommentsCursor(communityPostCommentsToken(post.id, it), "browse") } ?: continue
                var token: String? = cursor.token
                val seen = mutableSetOf<String>()
                var action: CommentCommand? = null
                var visitor = response.optJSONObject("responseContext")?.optString("visitorData")?.takeIf(String::isNotBlank)
                repeat(5) {
                    val next = token
                    if (action == null && next != null && seen.add(next)) {
                        response = nativeRead(cursor.endpoint, access, JSONObject().put("continuation", next), pinnedClient = client, visitor = visitor).first
                        visitor = response.optJSONObject("responseContext")?.optString("visitorData")?.takeIf(String::isNotBlank) ?: visitor
                        action = commentCommand(Json.parseToJsonElement(response.toString()), comment.id, operation)
                        token = browse.parseCommunityDiscussion(response.toString()).page.nextPageToken
                    }
                }
                val command = action ?: continue
                if (mutable.value.sessionVersion != version) throw CancellationException("Account changed")
                val body = JSONObject(command.payload.toString())
                if (text != null) { require(text.isNotBlank() && text.length <= 10_000); body.put("commentText", text) }
                nativeAccount(command.endpoint, access, body, client, visitor)
                withContext(Dispatchers.Main) { done() }
                return@runOperation
            } catch (failure: AccountFailure) {
                android.util.Log.w("WeTubeCommunity", "comment-operation client=$client status=${failure.httpStatus}")
                if (failure.httpStatus != 400 && !failure.unsupportedClient) throw failure
            }
        }
        throw AccountFailure("Bu yorumun işlem izni alınamadı. Gönderiyi yeniden açıp tekrar deneyebilirsin.")
    }

    internal fun translateComment(text: String, done: (String) -> Unit) = runOperation {
        val plain = androidx.core.text.HtmlCompat.fromHtml(text, androidx.core.text.HtmlCompat.FROM_HTML_MODE_LEGACY).toString()
        val language = dev.PLACEHOLDER.app.common.UiText.preferredLanguage ?: java.util.Locale.getDefault().toLanguageTag()
        val response = nativeAccount("comment/perform_comment_action", null,
            JSONObject().put("actions", org.json.JSONArray().put(commentTranslationParams(plain, language))), "WEB")
        val translated = nativeNodes(Json.parseToJsonElement(response.toString())).firstNotNullOfOrNull { node ->
            (node["commentEntityPayload"] as? kotlinx.serialization.json.JsonObject)?.get("translatedContent")?.let(::nativeText)?.takeIf(String::isNotBlank)
        } ?: throw AccountFailure("Bu yorum için çeviri alınamadı.")
        withContext(Dispatchers.Main) { done(translated) }
    }

    internal fun commentInteraction(videoId: String, comment: dev.PLACEHOLDER.app.model.CommentItem,
        operation: CommentOperation, text: String? = null, done: () -> Unit) = runOperation {
        require(videoId.matches(Regex("[A-Za-z0-9_-]{11}")) && isReplyParentId(comment.id))
        if (!mutable.value.canUseAccount) throw AccountFailure("Yorum işlemleri için hesabını bağla.")
        if (operation in setOf(CommentOperation.EDIT, CommentOperation.REPLY)) require(!text.isNullOrBlank() && text.length <= 10_000)
        val access = refreshAccess()
        if (!isGmsSession()) {
            val id = URLEncoder.encode(comment.id, "UTF-8")
            when (operation) {
                CommentOperation.DELETE -> request("https://www.googleapis.com/youtube/v3/comments?id=$id", access, method = "DELETE", jsonResponse = false)
                CommentOperation.EDIT -> request("https://www.googleapis.com/youtube/v3/comments?part=snippet", access, method = "PUT",
                    json = JSONObject().put("id", comment.id).put("snippet", JSONObject().put("textOriginal", text)))
                CommentOperation.REPLY -> request("https://www.googleapis.com/youtube/v3/comments?part=snippet", access,
                    json = JSONObject().put("snippet", JSONObject().put("parentId", comment.id).put("textOriginal", text)))
                else -> throw AccountFailure("Bu hesap bağlantısı yorum beğenmeyi desteklemiyor.")
            }
        } else {
            val version = mutable.value.sessionVersion
            var command: CommentCommand? = null
            var selectedClient = "WEB"
            var selectedVisitor: String? = null
            for (client in listOf("WEB", "ANDROID")) {
                try {
                    val (page, _) = nativeRead("next", access, JSONObject().put("continuation", focusedCommentToken(videoId, comment.id)), pinnedClient = client)
                    command = commentCommand(Json.parseToJsonElement(page.toString()), comment.id, operation)
                    if (command != null) { selectedClient = client; selectedVisitor = page.optJSONObject("responseContext")?.optString("visitorData")?.takeIf(String::isNotBlank); break }
                } catch (failure: AccountFailure) {
                    if (failure.httpStatus != 400 && !failure.unsupportedClient) throw failure
                }
            }
            val action = command ?: throw AccountFailure("Bu yorum için işlem izni alınamadı. Yorumu yenileyip tekrar deneyebilirsin.")
            if (mutable.value.sessionVersion != version) throw CancellationException("Account changed")
            val body = JSONObject(action.payload.toString())
            if (text != null) body.put("commentText", text)
            nativeAccount(action.endpoint, access, body, selectedClient, selectedVisitor)
        }
        withContext(Dispatchers.Main) { done() }
    }

    fun postReply(parentId: String, text: String, onPosted: () -> Unit) = runOperation {
        require(isReplyParentId(parentId) && text.isNotBlank() && text.length <= 10_000)
        if (isGmsSession()) throw AccountFailure("Bu bağlantıda yorum yanıtı için gerekli izin parametresi henüz desteklenmiyor.")
        val snippet = JSONObject().put("parentId", parentId).put("textOriginal", text)
        request(
            "https://www.googleapis.com/youtube/v3/comments?part=snippet",
            refreshAccess(),
            json = JSONObject().put("snippet", snippet),
        )
        withContext(Dispatchers.Main) { onPosted() }
    }

    internal suspend fun readLiveChat(videoId: String, previous: LiveChatCursor?): LiveChatPage = withContext(Dispatchers.IO) {
        val access = if (previous?.authenticated != false && mutable.value.canUseAccount && mutable.value.nativeSession) refreshAccess() else null
        fun poll(cursor: LiveChatCursor, auth: String?): LiveChatPage {
            val response = nativeAccount("live_chat/get_live_chat", auth,
                JSONObject().put("continuation", cursor.token), "WEB", cursor.visitor)
            val parsed = Json.parseToJsonElement(response.toString())
            val page = liveChatPage(parsed)
            val visitor = liveChatVisitor(parsed) ?: cursor.visitor
            val next = page.token?.let { cursor.copy(token = it, visitor = visitor) }
            val params = cursor.channelId?.let { liveChatSendParams(videoId, it) } ?: page.sendParams
            return page.copy(cursor = next, sendParams = params)
        }
        fun start(auth: String?): LiveChatPage {
            val initial = nativeAccount("next", auth, JSONObject().put("videoId", videoId), "WEB")
            val parsed = Json.parseToJsonElement(initial.toString())
            val renderer = nativeNodes(parsed).firstNotNullOfOrNull { it["liveChatRenderer"] as? kotlinx.serialization.json.JsonObject }
                ?: throw AccountFailure("Bu yayında canlı sohbet kapalı veya erişim sınırlandırılmış.")
            if (nativeText(renderer["isReplay"]) == "true") throw AccountFailure("Yayın sona ermiş. Canlı sohbet yerine video yorumlarını kullanabilirsin.")
            val token = liveChatPage(renderer).token ?: throw AccountFailure("Sohbet oturumu başlatılamadı. Yeniden deneyebilirsin.")
            val channelUrl = playback.currentPlan?.takeIf { it.video.id == videoId }?.video?.channelUrl
            return poll(LiveChatCursor(videoId, token, liveChatVisitor(parsed), liveChatOwner(parsed, channelUrl), auth != null), auth)
        }
        if (previous?.videoId == videoId) {
            try { return@withContext poll(previous, if (previous.authenticated) access else null) }
            catch (failure: AccountFailure) { if (failure.httpStatus !in setOf(400, 410)) throw failure }
        }
        try { start(access) }
        catch (failure: AccountFailure) {
            if (failure.httpStatus != 400) throw failure
            // Public chat can still be read when the service rejects this account context.
            if (access != null) {
                try { return@withContext start(null) }
                catch (publicFailure: AccountFailure) { if (publicFailure.httpStatus != 400) throw publicFailure }
            }
            throw AccountFailure("Canlı sohbet bağlantısı kabul edilmedi. Yeniden deneyebilir veya yayını resmi sayfada açabilirsin.", httpStatus = 400)
        }
    }

    internal suspend fun sendLiveChat(cursor: LiveChatCursor, params: String, text: String): LiveChatPage = withContext(Dispatchers.IO) {
        check(mutable.value.canUseAccount && mutable.value.nativeSession) { "Mesaj göndermek için çevrimiçi hesabını bağla." }
        require(text.isNotBlank() && text.length <= 200)
        val payload = cursor.channelId?.let { liveChatSendParams(cursor.videoId, it) } ?: params
        // Never repeat a message automatically, even if the response is lost.
        val response = try {
            nativeAccount("live_chat/send_message", refreshAccess(), JSONObject()
                .put("params", payload).put("clientMessageId", java.util.UUID.randomUUID().toString())
                .put("richMessage", JSONObject().put("textSegments", org.json.JSONArray().put(JSONObject().put("text", text)))), "WEB", cursor.visitor)
        } catch (failure: AccountFailure) {
            if (failure.httpStatus !in setOf(400, 403)) throw failure
            throw AccountFailure("Mesaj kabul edilmedi. Yayın abone/üye kısıtlaması uyguluyor veya hesap doğrulaması istiyor olabilir. Mesajın taslakta korundu.", httpStatus = failure.httpStatus)
        }
        val parsed = Json.parseToJsonElement(response.toString())
        val page = liveChatPage(parsed)
        if (nativeNodes(parsed).any { it.containsKey("runAttestationCommand") } || page.messages.isEmpty())
            throw AccountFailure("Mesajın gönderildiği doğrulanamadı. Tekrar göndermeden sohbeti kontrol et.")
        page
    }

    private suspend fun refreshAccess(): String {
        val session = readSession() ?: throw AccountFailure("Hesabını yeniden bağla.")
        session.optString("gmsAccount").takeIf(String::isNotBlank)?.let { name ->
            return accessMutex.withLock {
            accessCache?.forAccount(name, android.os.SystemClock.elapsedRealtime())?.let { return@withLock it }
            val token = try {
                val result = withTimeoutOrNull(10_000) { Result.success(gms.token(name)) }
                    ?: throw AccountFailure("GmsCore zamanında yanıt vermedi. Yeniden dene.")
                result.getOrThrow()
            } catch (_: AuthenticatorException) {
                null
            } catch (_: OperationCanceledException) {
                null
            } catch (_: SecurityException) {
                null
            }
            if (token == null) {
                mutable.update { it.copy(gmsConsentRequired = true) }
                throw AccountFailure("Hesap menüsünden izni yeniden ver.")
            }
            mutable.update { it.copy(gmsConsentRequired = false) }
            lastGmsToken = token
            accessCache = AccountAccessCache(name, token, android.os.SystemClock.elapsedRealtime() + 60_000)
            token
            }
        }
        val oldRefresh = session.getString("refresh")
        val credential = try {
            token("grant_type" to "refresh_token", "refresh_token" to oldRefresh)
        } catch (rejected: AccountFailure) {
            if (rejected.expired) {
                clearSession()
                mutable.update { it.copy(title = null, subscriptions = emptyMap(), subscriptionAvatars = emptyMap(), playlists = emptyMap()) }
            }
            throw rejected
        }
        credential.optString("refresh_token").takeIf { it.isNotBlank() && it != oldRefresh }?.let {
            saveSession(session.put("refresh", it))
        }
        return credential.getString("access_token")
    }

    private fun isGmsSession(): Boolean = !readSession()?.optString("gmsAccount").isNullOrBlank()

    private fun accountUserAgent(clientKind: String): String = when (clientKind) {
        "ANDROID" -> "com.google.android.youtube/21.03.36 (Linux; U; Android ${android.os.Build.VERSION.RELEASE}) gzip"
        "WEB", "WEB_REMIX" -> "Mozilla/5.0"
        else -> "Mozilla/5.0 (ChromiumStylePlatform) Cobalt/Version"
    }

    private fun nativeAccount(endpoint: String, access: String?, body: JSONObject = JSONObject(), clientKind: String = "TVHTML5", visitor: String? = null): JSONObject {
        // Client versions verified in YouTube.js Constants.ts; headers and context must agree.
        val version = accountClientVersion(clientKind)
        val clientId = when (clientKind) { "ANDROID" -> "3"; "WEB" -> "1"; "WEB_REMIX" -> "67"; else -> "7" }
        val agent = accountUserAgent(clientKind)
        val client = JSONObject().put("clientName", clientKind).put("clientVersion", version).put("userAgent", agent)
            .put("hl", java.util.Locale.getDefault().language)
        if (visitor != null) client.put("visitorData", visitor)
        if (clientKind == "ANDROID") client.put("androidSdkVersion", android.os.Build.VERSION.SDK_INT)
            .put("osName", "Android").put("osVersion", android.os.Build.VERSION.RELEASE).put("platform", "MOBILE")
        body.put("context", JSONObject().put("client", client)
            .put("user", JSONObject().put("lockedSafetyMode", false)))
        val origin = if (clientKind == "WEB_REMIX") "https://music.youtube.com" else "https://www.youtube.com"
        val response = request("$origin/youtubei/v1/$endpoint?prettyPrint=false", access,
            json = body, provisionalGmsToken = access != null,
            timeoutMs = if (endpoint == "browse" && body.optString("browseId") == "FEwhat_to_watch") 8_000 else 15_000,
            invalidateGmsToken = clientKind != "WEB_REMIX",
            headers = mapOf("X-Youtube-Client-Name" to clientId, "X-Youtube-Client-Version" to version,
                "User-Agent" to agent, "X-Goog-Api-Format-Version" to "1",
                "Origin" to origin) + (visitor?.let { mapOf("X-Goog-Visitor-Id" to it) } ?: emptyMap()))
        if (response.has("error")) throw AccountFailure("Hesap işlemi sunucu tarafından reddedildi.")
        val parsed = Json.parseToJsonElement(response.toString())
        if (nativeNodes(parsed).any { node ->
                (node["alertRenderer"] as? kotlinx.serialization.json.JsonObject)?.get("type")?.let(::nativeText) == "ERROR"
            }) throw AccountFailure("YouTube bu hesap işlemini kabul etmedi.")
        if (access != null && nativeNodes(parsed).any { it["loggedOut"]?.toString() == "true" }) {
            throw AccountFailure("Hesap hizmeti oturumu kabul etmedi. Hesabını yeniden bağla.", unsupportedClient = true)
        }
        return response
    }

    private fun editAccountPlaylist(access: String, body: JSONObject): JSONObject {
        try { return nativeAccount("browse/edit_playlist", access, JSONObject(body.toString()), "WEB") }
        catch (failure: AccountFailure) {
            // A rejected request is safe to retry; never replay a write after a timeout.
            if (failure.httpStatus != 400) throw failure
            return nativeAccount("browse/edit_playlist", access, JSONObject(body.toString()), "ANDROID")
        }
    }

    private suspend fun nativeRead(endpoint: String, access: String, body: JSONObject = JSONObject(), pinnedClient: String? = null, visitor: String? = null): Pair<JSONObject, String> {
        val clients = pinnedClient?.let(::listOf) ?: if (endpoint == "browse" && body.optString("browseId") in setOf("FEplaylist_aggregation", "FEwhat_to_watch"))
            listOf("WEB", "ANDROID", "TVHTML5") else listOf("ANDROID", "WEB", "TVHTML5")
        for ((index, client) in clients.withIndex()) {
            try {
                var current = JSONObject(body.toString())
                val visited = hashSetOf<String>()
                repeat(3) {
                    val response = if (endpoint == "browse" && body.optString("browseId") == "FEwhat_to_watch")
                        nativeAccount(endpoint, access, current, client, visitor)
                    else retryAccountRead { nativeAccount(endpoint, access, current, client, visitor) }
                    val redirect = if (endpoint == "browse") nativeBrowseRedirect(Json.parseToJsonElement(response.toString())) else null
                    if (redirect == null) return response to client
                    if (!visited.add(redirect.toString())) throw AccountFailure("Hesap sayfası yönlendirmesi tamamlanamadı.")
                    current = JSONObject(redirect.toString())
                }
                throw AccountFailure("Hesap sayfası yönlendirmesi tamamlanamadı.")
            } catch (failure: AccountFailure) {
                if (!retryNativeAccountRead(failure.httpStatus, index < clients.lastIndex)) throw failure
            }
        }
        error("No account client")
    }

    private suspend fun nativeLibrary(access: String, browseId: String, playlists: Boolean, onPage: (JsonElement) -> Unit = {}): Map<String, String> {
        for (client in listOf("ANDROID", "WEB", "TVHTML5")) {
            val collected = linkedMapOf<String, String>()
            try {
                nativePages(access, browseId, initialClient = client) { page ->
                    collected.putAll(nativeAccountEntries(page, playlists)); onPage(page)
                }
                if (collected.isNotEmpty()) return collected
            } catch (failure: AccountFailure) {
                if (failure.rejectedGmsToken || failure.httpStatus?.let { it != 400 } == true) throw failure
            }
        }
        return emptyMap()
    }

    private suspend fun nativePages(
        access: String,
        browseId: String,
        limit: Int = 100,
        initialClient: String? = null,
        stopWhen: (() -> Boolean)? = null,
        collect: (JsonElement) -> Unit,
    ) {
        val visited = hashSetOf<String>()
        var pages = 0
        var continuation: String? = null
        var pinnedClient: String? = initialClient
        do {
            currentCoroutineContext().ensureActive()
            val body = JSONObject()
            if (continuation == null) body.put("browseId", browseId) else body.put("continuation", continuation)
            val (response, client) = libraryRead { nativeRead("browse", access, body, pinnedClient) }
            currentCoroutineContext().ensureActive()
            pinnedClient = client
            if (!response.has("contents") && !response.has("continuationContents") &&
                !response.has("onResponseReceivedActions") && !response.has("onResponseReceivedEndpoints")) {
                throw AccountFailure("Hesap listesi okunamadı; mevcut liste korunuyor.")
            }
            val parsed = Json.parseToJsonElement(response.toString())
            collect(parsed)
            if (stopWhen?.invoke() == true) return
            pages++
            continuation = nativeContinuation(parsed)
            if (continuation != null && (!visited.add(continuation) || pages >= 100)) {
                throw AccountFailure("Hesap listesi tamamlanamadı. Yeniden dene.")
            }
        } while (continuation != null && pages < limit)
    }

    private suspend fun syncSubscriptions(access: String) {
        val version = mutable.value.sessionVersion
        fun collectAvatars(page: JsonElement) {
            val found = nativeChannelAvatars(page)
            if (found.isNotEmpty()) mutable.update { if (it.sessionVersion != version) it else it.copy(
                subscriptionAvatars = (it.subscriptionAvatars + found).entries.toList().takeLast(1000).associate { entry -> entry.toPair() }) }
        }
        if (isGmsSession()) {
            val fromBrowse = try {
                nativeLibrary(access, "FEchannels", playlists = false, onPage = ::collectAvatars)
            } catch (error: AccountFailure) {
                if (error.rejectedGmsToken) throw error
                emptyMap()
            }
            val usedGuide = fromBrowse.isEmpty()
            val channels = if (!usedGuide) fromBrowse else {
                var found: Map<String, String>? = null
                for (client in listOf("ANDROID", "WEB", "TVHTML5")) {
                    try {
                        val guide = Json.parseToJsonElement(libraryRead { nativeRead("guide", access, pinnedClient = client) }.first.toString())
                        collectAvatars(guide)
                        found = nativeGuideSubscriptions(guide)
                        if (!found.isNullOrEmpty()) break
                    } catch (failure: AccountFailure) {
                        if (failure.rejectedGmsToken || failure.httpStatus?.let { it != 400 } == true) throw failure
                    }
                }
                found ?: throw AccountFailure("YouTube abonelikleri boş veya bu oturumda erişilemiyor.")
            }
            currentCoroutineContext().ensureActive()
            mutable.update { if (it.sessionVersion != version) it else it.copy(
                subscriptions = channels,
                subscriptionsReady = !usedGuide,
                subscriptionsError = null,
            ) }
            return
        }
        val channels = linkedMapOf<String, String>()
        forEachAccountItem("subscriptions", access) { item ->
            val snippet = item.getJSONObject("snippet")
            val id = snippet.getJSONObject("resourceId").getString("channelId")
            if (id.matches(Regex("UC[A-Za-z0-9_-]{22}"))) channels[id] = snippet.getString("title")
        }

        currentCoroutineContext().ensureActive()
        mutable.update { if (it.sessionVersion != version) it else it.copy(subscriptions = channels, subscriptionsReady = true, subscriptionsError = null) }
    }

    private suspend fun forEachAccountItem(resource: String, access: String, collect: (JSONObject) -> Unit) {
        val visited = hashSetOf<String>()
        var page: String? = null
        do {
            currentCoroutineContext().ensureActive()
            val data = api(resource, access, page)
            currentCoroutineContext().ensureActive()
            val items = data.getJSONArray("items")
            for (index in 0 until items.length()) {
                collect(items.getJSONObject(index))
            }
            page = data.optString("nextPageToken").takeIf(String::isNotBlank)
            if (page != null && (!visited.add(page) || visited.size >= 100)) {
                throw AccountFailure("Hesap listesi tamamlanamadı. Yeniden dene.")
            }
        } while (page != null)
    }

    fun disconnect() = runOperation {
        syncJob?.cancel()
        lastSyncAt = 0
        accessCache = null
        playlistsJob?.cancel()
        cancelCollectionLoads()
        homeJob?.cancel()
        musicHomeJob?.cancel()
        reportedWatches.clear()
        val refresh = readSession()?.optString("refresh")
        clearSession()
        clearPending()
        lastGmsToken?.let { runCatching { gms.invalidate(it) } }
        lastGmsToken = null
        mutable.update {
            LinkedAccountState(busy = true, sessionVersion = it.sessionVersion + 1, gmsAvailable = it.gmsAvailable, gmsInstalled = it.gmsInstalled, gmsSetupIssue = it.gmsSetupIssue, gmsAccounts = it.gmsAccounts, message = "Hesap bağlantısı kaldırıldı.")
        }
        if (!refresh.isNullOrBlank()) {
            try {
                request("https://oauth2.googleapis.com/revoke", form = arrayOf("token" to refresh))
            } catch (_: IOException) {
                mutable.update { it.copy(message = "Oturum cihazdan silindi. Uzaktaki izin kaldırılamadı.") }
            } catch (_: AccountFailure) {
                mutable.update { it.copy(message = "Oturum cihazdan silindi. Uzaktaki izin doğrulanamadı.") }
            }
        }
    }

    private val pendingCollectionOperations = ArrayDeque<Triple<Int, String, suspend () -> Unit>>()

    private fun runOperation(connectingGmsCore: Boolean = false, collectionWrite: String? = null, action: suspend () -> Unit) {
        if (mutable.value.busy) {
            if (collectionWrite != null && pendingCollectionOperations.size < 20)
                pendingCollectionOperations.addLast(Triple(mutable.value.sessionVersion, collectionWrite, action))
            return
        }
        collectionWrite?.let(collectionWrites::add)
        mutable.update {
            it.copy(busy = true, message = null, connectingGmsCore = connectingGmsCore,
                gmsNotificationsBlocked = false)
        }
        operation = viewModelScope.launch {
            try {
                withContext(Dispatchers.IO) { action() }
            } catch (cancelled: CancellationException) {
                if (mutable.value.connectingGmsCore) {
                    mutable.update { it.copy(message = "Hesap bağlantısı iptal edildi.") }
                }
                throw cancelled
            } catch (error: AccountFailure) {
                android.util.Log.w("WeTubeAccount", "operation-failed http=${error.httpStatus} expired=${error.expired} permission=${error.rejectedGmsToken} client=${error.unsupportedClient}")
                mutable.update { it.copy(message = error.message) }
            } catch (_: Exception) {
                mutable.update { it.copy(message = "Hesap işlemi tamamlanamadı. Yeniden dene.") }
            } finally {
                collectionWrite?.let(collectionWrites::remove)
                mutable.update { it.copy(busy = false, connectingGmsCore = false) }
                while (pendingCollectionOperations.isNotEmpty()) {
                    val next = pendingCollectionOperations.removeFirst()
                    if (next.first == mutable.value.sessionVersion) {
                        runOperation(collectionWrite = next.second, action = next.third)
                        break
                    }
                }
            }
        }
    }

    private fun libraryIdentity(session: JSONObject): String {
        val identity = session.optString("gmsAccount").takeIf(String::isNotBlank)?.let { "gms:$it" }
            ?: session.optString("cacheId").takeIf(String::isNotBlank) ?: session.optString("refresh")
        return MessageDigest.getInstance("SHA-256").digest(identity.encodeToByteArray()).joinToString("") { "%02x".format(it) }
    }

    private fun clearPending() {
        store.edit().remove("state").remove("verifier").remove("started").apply()
    }

    private fun clearSession() {
        check(store.edit().remove("session").commit())
    }

    private fun readSession(): JSONObject? {
        val entry = store.getString("session", null) ?: return null
        return runCatching {
            val bytes = Base64.getDecoder().decode(entry)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, accountKey(), GCMParameterSpec(128, bytes.copyOfRange(0, 12)))
            cipher.updateAAD(BuildConfig.ACCOUNT_CLIENT_ID.toByteArray())
            JSONObject(cipher.doFinal(bytes, 12, bytes.size - 12).decodeToString())
        }.getOrNull() ?: run { clearSession(); null }
    }

    private fun saveSession(title: String, refresh: String) {
        saveSession(JSONObject().put("title", title).put("refresh", refresh).put("cacheId", randomToken()))
    }

    private fun saveSession(session: JSONObject) {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, accountKey())
        cipher.updateAAD(BuildConfig.ACCOUNT_CLIENT_ID.toByteArray())
        val bytes = cipher.iv + cipher.doFinal(session.toString().encodeToByteArray())
        check(store.edit().putString("session", Base64.getEncoder().encodeToString(bytes)).commit())
    }

    private fun accountKey(): SecretKey {
        val alias = "wetube-account"
        val keystore = KeyStore.getInstance("AndroidKeyStore").apply { load(null) }
        return keystore.getKey(alias, null) as? SecretKey ?: KeyGenerator
            .getInstance(KeyProperties.KEY_ALGORITHM_AES, "AndroidKeyStore").run {
                init(KeyGenParameterSpec.Builder(
                    alias, KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                    .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE).build())
                generateKey()
            }
    }

    private fun token(vararg values: Pair<String, String>): JSONObject = request(
        "https://oauth2.googleapis.com/token",
        form = arrayOf("client_id" to BuildConfig.ACCOUNT_CLIENT_ID, *values),
    )

    private fun api(resource: String, access: String, page: String? = null, provisionalGmsToken: Boolean = false): JSONObject {
        val url = Uri.parse("https://www.googleapis.com/youtube/v3/$resource").buildUpon()
            .appendQueryParameter("part", "snippet")
            .appendQueryParameter("mine", "true")
            .appendQueryParameter("maxResults", "50")
        if (page != null) url.appendQueryParameter("pageToken", page)
        return request(url.build().toString(), access, provisionalGmsToken = provisionalGmsToken)
    }

    private fun request(
        url: String,
        access: String? = null,
        form: Array<out Pair<String, String>>? = null,
        json: JSONObject? = null,
        method: String = "GET",
        provisionalGmsToken: Boolean = false,
        headers: Map<String, String> = emptyMap(),
        jsonResponse: Boolean = true,
        timeoutMs: Int = 15_000,
        invalidateGmsToken: Boolean = true,
    ): JSONObject {
        @Suppress("DEPRECATION")
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.instanceFollowRedirects = false
            connection.connectTimeout = timeoutMs
            connection.readTimeout = timeoutMs
            connection.requestMethod = method
            if (access != null) connection.setRequestProperty("Authorization", "Bearer $access")
            headers.forEach(connection::setRequestProperty)
            if (json != null) {
                connection.requestMethod = if (method == "GET") "POST" else method
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/json; charset=UTF-8")
                connection.outputStream.use { it.write(json.toString().encodeToByteArray()) }
            }
            if (form != null) {
                connection.requestMethod = "POST"
                connection.doOutput = true
                connection.setRequestProperty("Content-Type", "application/x-www-form-urlencoded")
                val body = form.joinToString("&") { (key, value) ->
                    "$key=${URLEncoder.encode(value, "UTF-8")}"
                }
                connection.outputStream.use { it.write(body.encodeToByteArray()) }
            }
            val status = connection.responseCode
            if (status !in 200..299) {
                val response = connection.errorStream?.bufferedReader()?.use { it.readText() }.orEmpty()
                val body = runCatching { JSONObject(response) }.getOrNull()
                val serviceStatus = body?.optJSONObject("error")?.optString("status")
                    ?.takeIf { it.matches(Regex("[A-Z_]{1,60}")) }
                val diagnosticReason = body?.optJSONObject("error")?.optJSONArray("errors")
                    ?.optJSONObject(0)?.optString("reason")?.takeIf { it.matches(Regex("[A-Za-z_]{1,80}")) }
                android.util.Log.w("WeTubeAccount", "endpoint=${java.net.URI(url).path} http=$status status=$serviceStatus reason=$diagnosticReason")
                val reason = body?.optJSONObject("error")?.optJSONArray("errors")
                    ?.optJSONObject(0)?.optString("reason")
                if (status == 401 && access != null && invalidateGmsToken && (provisionalGmsToken || access == lastGmsToken)) {
                    if (accessCache?.token == access) accessCache = null
                    runCatching { gms.invalidate(access) }
                    if (access == lastGmsToken) {
                        lastGmsToken = null
                        mutable.update { it.copy(gmsConsentRequired = true) }
                    }
                    throw AccountFailure("Hesap izni geçersiz. Hesap menüsünden izni yeniden ver.", rejectedGmsToken = true)
                }
                if (provisionalGmsToken && reason == "accessNotConfigured") {
                    throw AccountFailure("GmsCore izin verdi, ancak hesap API’si WeTube için etkin değil. Yeniden giriş yapmak bu uygulama kaydı sorununu çözmez.")
                }
                accountApiMessage(reason)?.let { throw AccountFailure(it) }
                val error = body?.optString("error")
                if (error == "invalid_grant") {
                    throw AccountFailure("Yetkilendirme süresi doldu. Hesabını yeniden bağla.", true)
                }
                throw AccountFailure("Hesap hizmeti işlemi kabul etmedi ($status).", httpStatus = status)
            }
            if (!jsonResponse) {
                connection.inputStream.close()
                return JSONObject()
            }
            val response = connection.inputStream.bufferedReader().use { it.readText() }
            return if (response.isBlank()) JSONObject() else JSONObject(response)
        } finally {
            connection.disconnect()
        }
    }
}

internal fun accountApiMessage(reason: String?): String? = when (reason) {
    "youtubeSignupRequired", "authenticatedUserNotChannel" -> "Bu hesapta etkin bir kanal bulunamadı."
    "accessNotConfigured" -> "Hesap hizmeti bu uygulama için etkin değil."
    "insufficientPermissions" -> "Verilen hesap izni bu işlem için yetersiz."
    "quotaExceeded" -> "Hesap hizmetinin kullanım sınırı doldu. Daha sonra yeniden dene."
    else -> null
}

internal class AccountFailure(
    message: String,
    val expired: Boolean = false,
    val rejectedGmsToken: Boolean = false,
    val httpStatus: Int? = null,
    val unsupportedClient: Boolean = false,
) : Exception(message)

private fun randomToken(): String = base64Url(ByteArray(32).also(SecureRandom()::nextBytes))
private fun base64Url(bytes: ByteArray): String = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes)
private val replyParentIdPattern = Regex("[A-Za-z0-9_.-]{1,256}")
internal fun isReplyParentId(value: String): Boolean = replyParentIdPattern.matches(value)

internal fun accountPkceChallenge(verifier: String): String =
    base64Url(MessageDigest.getInstance("SHA-256").digest(verifier.encodeToByteArray()))
