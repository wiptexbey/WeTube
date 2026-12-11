package dev.PLACEHOLDER.app

import android.content.Context
import android.net.Uri
import android.graphics.BitmapFactory
import android.util.Base64
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.PLACEHOLDER.app.data.download.DownloadCoordinator
import dev.PLACEHOLDER.app.data.library.FollowRefreshCoordinator
import dev.PLACEHOLDER.app.data.library.LocalLibrary
import dev.PLACEHOLDER.app.data.repository.VideoRepository
import dev.PLACEHOLDER.app.data.repository.HistoryRecording
import dev.PLACEHOLDER.app.innertube.VideoAddress
import dev.PLACEHOLDER.app.model.PlaybackPlan
import dev.PLACEHOLDER.app.model.VideoItem
import java.io.File
import java.io.InputStream
import java.time.Instant
import java.util.zip.ZipFile
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

@HiltViewModel
class LibraryViewModel @Inject constructor(
    val library: LocalLibrary,
    val downloadManager: DownloadCoordinator,
    val followRefresh: FollowRefreshCoordinator,
    val historyRecording: HistoryRecording,
    private val videos: VideoRepository,
    val watchAnalytics: dev.PLACEHOLDER.app.data.repository.WatchAnalyticsStore,
    @ApplicationContext private val context: Context,
) : ViewModel() {
    val playlistOrders = library.playlistOrders.map { rows ->
        rows.associate { it.key.removePrefix("playlist_order:") to it.value.lines().filter(String::isNotBlank) }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
    private val playlistOrderLock = Mutex()
    fun savePlaylistOrder(scope: String, ids: List<String>) = action { playlistOrderLock.withLock { library.savePlaylistOrder(scope, ids) } }
    fun movePlaylist(scope: String, available: List<String>, id: String, direction: Int) = action {
        library.movePlaylist(scope, available, id, direction)
    }
    val watchProgress = library.watchProgress.map { rows -> rows.associate { it.videoId to it.positionMs } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
    val likedVideoIds = library.likedVideoIds.map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())
    val likedVideos = library.likedVideos.map { records -> records.map { it.video() } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())
    val followSounds = library.followSounds.map { rows -> rows.associate { it.key to it.value } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
    val follows = library.follows.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )
    val playlists = library.playlists.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )
    val downloads = library.downloads.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )
    val notifications = library.notifications.stateIn(
        viewModelScope,
        SharingStarted.WhileSubscribed(5_000),
        emptyList(),
    )
    val downloadVideos = downloads.map { records -> records.map { it.videoId to it.state } }.distinctUntilChanged()
        .map { records -> records.mapNotNull { (id, _) -> library.downloadVideo(id)?.let { id to it } }.toMap() }
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
    val downloadTitles = downloadVideos.map { items -> items.mapValues { it.value.title } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyMap())
    private val mutableVideos = MutableStateFlow<List<VideoItem>>(emptyList())
    val playlistVideos = mutableVideos.asStateFlow()
    private val mutableMessage = MutableStateFlow<String?>(null)
    val message = mutableMessage.asStateFlow()

    init {
        action(downloadManager::reconcilePending)
    }
    fun clearMessage() {
        mutableMessage.value = null
    }
    fun action(block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
            } catch (
                cancelled: CancellationException,
            ) {
                throw cancelled
            } catch (error: Exception) {
                mutableMessage.value =
                    error.message?.take(180) ?: "İşlem tamamlanamadı."
            }
        }
    }
    fun follow(url: String, name: String) = action { library.follow(url, name) }
    fun unfollow(url: String) = action { library.unfollow(url) }
    fun toggleFavorite(video: VideoItem) = action {
        val added = library.toggleFavorite(video)
        mutableMessage.value = if (added) "Beğenildi" else "Beğeni kaldırıldı"
    }
    fun followNotifications(url: String, enabled: Boolean) = action {
        library.setFollowNotifications(url, enabled)
        if (enabled) followRefresh.enableScheduling()
    }
    fun configureFollowNotifications(url: String, name: String, enabled: Boolean, sound: String? = null) = action {
        library.follow(url, name)
        library.setFollowNotifications(url, enabled)
        if (sound != null) library.setFollowSound(url, sound)
        if (enabled) {
            dev.PLACEHOLDER.app.data.library.ensureFollowNotificationChannel(context, url, name, dev.PLACEHOLDER.app.data.library.normalizedFollowSound(
                sound ?: library.followSound(url)))
            followRefresh.enableScheduling()
        }
    }
    fun createPlaylist(name: String) = action { library.createPlaylist(name) }
    fun createAndAdd(name: String, video: VideoItem?) = action {
        val id = library.createPlaylist(name)
        if (video != null) library.addToPlaylist(id, video)
    }
    fun renamePlaylist(id: String, name: String) = action { library.renamePlaylist(id, name) }
    fun deletePlaylist(id: String) = action { library.deletePlaylist(id) }
    fun loadPlaylist(id: String) = action { mutableVideos.value = library.playlistVideos(id) }
    fun addToPlaylist(id: String, video: VideoItem) = action {
        library.addToPlaylist(id, video)
        mutableMessage.value =
            "Listeye eklendi"
    }
    fun removeFromPlaylist(id: String, video: VideoItem) = action {
        library.removeFromPlaylist(id, video.id)
        mutableVideos.value =
            library.playlistVideos(id)
    }
    fun movePlaylistVideo(id: String, index: Int, target: Int) = action {
        val videos = mutableVideos.value.toMutableList()
        if (index !in videos.indices || target !in videos.indices) return@action
        videos.add(target, videos.removeAt(index))
        library.reorderPlaylist(id, videos.map { it.id })
        mutableVideos.value = videos
    }
    suspend fun downloadQualities(video: VideoItem, current: PlaybackPlan?): List<Int> {
        val plan = current?.takeIf { it.video.id == video.id && it.videoTracks.isNotEmpty() }
            ?: videos.resolveBackground(video.url)
        return downloadManager.availableQualities(plan)
    }

    fun download(video: VideoItem, height: Int, includeAudio: Boolean = true, includeSubtitles: Boolean = true, onResult: (Boolean) -> Unit) = action {
        onResult(downloadManager.enqueue(video, height, includeAudio, includeSubtitles))
    }
    fun downloadMusicList(items: List<VideoItem>) = action {
        mutableMessage.value = "Liste indirme kuyruğuna ekleniyor…"
        val (added, skipped, failed) = withContext(Dispatchers.IO) {
            var added = 0; var skipped = 0; var failed = 0
            for (video in items.distinctBy { it.id }) {
                if (video.isLive) { skipped++; continue }
                try {
                    if (downloadManager.enqueue(video, dev.PLACEHOLDER.app.model.MP3_DOWNLOAD)) added++ else skipped++
                } catch (cancelled: CancellationException) { throw cancelled }
                catch (_: Exception) { failed++ }
            }
            Triple(added, skipped, failed)
        }
        mutableMessage.value = "$added şarkı kuyruğa eklendi · $skipped atlandı" + if (failed > 0) " · $failed eklenemedi" else ""
    }
    fun pauseDownload(id: String) = action { downloadManager.pause(id) }
    fun resumeDownload(id: String) = action { downloadManager.resume(id) }
    fun removeDownload(id: String) = action { downloadManager.remove(id) }
    fun openDownload(id: String, open: (VideoItem, String) -> Unit) = action {
        val video = library.downloadVideo(id) ?: error("Video kaydı bulunamadı.")
        val path = downloadManager.offlinePath(id) ?: error("İndirme henüz tamamlanmadı.")
        open(video, path)
    }

    fun exportDownload(id: String, uri: Uri) = action {
        val path = downloadManager.offlinePath(id) ?: error("İndirme henüz tamamlanmadı.")
        withContext(Dispatchers.IO) {
            java.io.File(path).inputStream().use { source ->
                context.contentResolver.openOutputStream(uri, "wt")?.use { destination ->
                    source.copyTo(destination)
                } ?: error("Dosya kaydedilemedi.")
            }
        }
        mutableMessage.value = "İndirme dosyaya kaydedildi."
    }
    fun readNotification(id: String) = action { library.markNotificationRead(id) }
    fun export(uri: Uri) = action {
        val json = library.exportBackup()
        withContext(Dispatchers.IO) {
            val profile = context.getSharedPreferences("local-profile", 0)
            val backup = JSONObject(json)
            profile.getString("name", null)?.takeIf { it.isNotBlank() }?.let { name ->
                val local = JSONObject().put("name", name)
                profile.getString("photo", null)?.takeIf {
                    it.startsWith("profile-") && !it.contains('/') && !it.contains('\\')
                }?.let { filename ->
                    val photo = File(context.filesDir, filename)
                    if (photo.isFile && photo.length() in 1..512_000) {
                        local.put("photo", Base64.encodeToString(photo.readBytes(), Base64.NO_WRAP))
                    }
                }
                backup.put("localProfile", local)
            }
            context.contentResolver.openOutputStream(uri, "wt")?.bufferedWriter()?.use {
                it.write(backup.toString())
            }
                ?: error("Dosya açılamadı.")
        }
        mutableMessage.value = "Yedek dışa aktarıldı"
    }
    fun import(uri: Uri) = action {
        val json = readImportFile(uri)
        val profile = JSONObject(json).optJSONObject("localProfile")
        val name = profile?.getString("name")?.trim()
        require(name == null || name.length in 1..50) { "Yedekteki profil adı geçersiz." }
        val photo = withContext(Dispatchers.IO) {
            profile?.optString("photo")?.takeIf { it.isNotBlank() }?.let { encoded ->
                require(encoded.length <= 700_000) { "Yedekteki fotoğraf çok büyük." }
                val bytes = Base64.decode(encoded, Base64.DEFAULT)
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
                require(bounds.outWidth in 1..512 && bounds.outHeight in 1..512) { "Yedekteki fotoğraf geçersiz." }
                val image = requireNotNull(BitmapFactory.decodeByteArray(bytes, 0, bytes.size))
                File(context.filesDir, "profile-${UUID.randomUUID()}.jpg").also { file ->
                    try {
                        file.outputStream().use { check(image.compress(android.graphics.Bitmap.CompressFormat.JPEG, 88, it)) }
                    } catch (failure: Exception) {
                        file.delete()
                        throw failure
                    } finally { image.recycle() }
                }
            }
        }
        try {
            library.importBackup(json)
            if (name != null) withContext(Dispatchers.IO) {
                val prefs = context.getSharedPreferences("local-profile", 0)
                val old = prefs.getString("photo", null)
                check(prefs.edit().putString("name", name).putString("photo", photo?.name).commit())
                old?.takeIf { it.startsWith("profile-") && !it.contains('/') && !it.contains('\\') }
                    ?.let { File(context.filesDir, it).delete() }
            }
        } catch (failure: Exception) {
            withContext(Dispatchers.IO) { photo?.delete() }
            throw failure
        }
        mutableMessage.value = "Yedek içe aktarıldı"
    }

    fun importSubscriptions(uri: Uri) = action {
        val csv = withContext(Dispatchers.IO) {
            context.contentResolver.openInputStream(uri)?.buffered()?.use { input ->
                input.mark(4)
                val signature = ByteArray(4)
                val read = input.read(signature)
                input.reset()
                if (read == 4 && signature.contentEquals(byteArrayOf(80, 75, 3, 4))) {
                    val archive = File.createTempFile("subscriptions-", ".zip", context.cacheDir)
                    try {
                        archive.outputStream().use { output ->
                            val buffer = ByteArray(8192)
                            var total = 0L
                            while (true) {
                                val count = input.read(buffer)
                                if (count < 0) break
                                total += count
                                require(total <= 128L * 1024 * 1024) {
                                    "Arşiv 128 MB sınırını aşıyor. İçindeki abonelik CSV dosyasını seç."
                                }
                                output.write(buffer, 0, count)
                            }
                        }
                        ZipFile(archive).use { zip ->
                            val entry = zip.entries().asSequence().firstOrNull {
                                !it.isDirectory && it.name.substringAfterLast('/').lowercase() in
                                    setOf("subscriptions.csv", "abonelikler.csv")
                            } ?: error("Arşivde abonelik CSV dosyası bulunamadı.")
                            zip.getInputStream(entry).use(::readImportText)
                        }
                    } finally {
                        archive.delete()
                    }
                } else {
                    readImportText(input)
                }
            } ?: error("Dosya açılamadı.")
        }
        showSubscriptionsImported(library.importSubscriptions(csv))
    }

    fun downloadCaptions(id: String) = action {
        val video = library.downloadVideo(id) ?: error("Video bilgisi bulunamadı.")
        val count = downloadManager.saveOfflineCaptions(id, videos.resolveBackground(video.url))
        mutableMessage.value = if (count == 0) "İndirilebilir altyazı bulunamadı."
        else "$count altyazı çevrimdışı kullanım için hazır."
    }

    fun importWatchHistory(uri: Uri) = action {
        val json = readImportFile(uri)
        val recent = withContext(Dispatchers.IO) {
            val rows = JSONArray(json)
            val byVideo = mutableMapOf<String, Pair<VideoItem, Long>>()
            for (index in 0 until rows.length()) {
                val row = rows.optJSONObject(index) ?: continue
                val id = VideoAddress.id(row.optString("titleUrl")) ?: continue
                val time = runCatching { Instant.parse(row.optString("time")).toEpochMilli() }.getOrNull()
                    ?: continue
                if (time <= (byVideo[id]?.second ?: 0)) continue
                val title = row.optString("title").substringAfter(' ', row.optString("title")).take(500)
                val channel = row.optJSONArray("subtitles")?.optJSONObject(0)?.optString("name").orEmpty()
                byVideo[id] = VideoItem(id, title, channel, VideoAddress.canonical(id)) to time
            }
            byVideo.values.sortedByDescending { it.second }.take(100)
        }
        require(recent.isNotEmpty()) { "Geçerli izleme kaydı bulunamadı. İzleme geçmişi JSON dosyasını seç." }
        library.importHistory(recent)
        mutableMessage.value = "${recent.size} izleme kaydı işlendi."
    }

    private fun showSubscriptionsImported(added: Int) {
        mutableMessage.value = if (added == 0) {
            "Dosyadaki kanallar zaten takip ediliyor."
        } else {
            "$added kanal yerel aboneliklere eklendi."
        }
    }

    private suspend fun readImportFile(uri: Uri): String = withContext(Dispatchers.IO) {
        context.contentResolver.openInputStream(uri)?.use(::readImportText) ?: error("Dosya açılamadı.")
    }
}

private fun readImportText(input: InputStream): String {
    val output = java.io.ByteArrayOutputStream()
    val buffer = ByteArray(8192)
    while (true) {
        val count = input.read(buffer)
        if (count < 0) break
        require(output.size() + count <= 4 * 1024 * 1024) { "Dosya 4 MB sınırını aşıyor." }
        output.write(buffer, 0, count)
    }
    return output.toString(Charsets.UTF_8.name())
}
