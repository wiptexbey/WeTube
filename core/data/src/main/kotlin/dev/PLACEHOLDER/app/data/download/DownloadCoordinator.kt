package dev.PLACEHOLDER.app.data.download

import android.content.Context
import android.os.SystemClock
import android.util.LruCache
import androidx.work.Constraints
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.OneTimeWorkRequest
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.WorkQuery
import androidx.work.await
import androidx.work.workDataOf
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.PLACEHOLDER.app.data.library.LocalLibrary
import dev.PLACEHOLDER.app.database.DownloadRecord
import dev.PLACEHOLDER.app.model.MP3_DOWNLOAD
import dev.PLACEHOLDER.app.model.PlaybackPlan
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.model.audioDownloadId
import java.io.File
import java.io.RandomAccessFile
import java.nio.channels.FileChannel
import java.nio.channels.FileLock
import java.nio.channels.OverlappingFileLockException
import java.security.MessageDigest
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

internal fun downloadKey(id: String): String =
    MessageDigest.getInstance("SHA-256").digest(id.toByteArray()).joinToString("") {
        "%02x".format(it)
    }

internal val downloadTemporarySuffixes =
    listOf(
        ".part",
        ".video.part",
        ".audio.part",
        ".mux.part",
        ".mp3.part",
        ".video.json",
        ".audio.json",
        ".video.json.tmp",
        ".audio.json.tmp",
        ".ready",
        ".ready.tmp",
    )

@Singleton
class DownloadCoordinator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val library: LocalLibrary,
) {
    private val work get() = WorkManager.getInstance(context)
    private val prepared = LruCache<String, Pair<Long, PlaybackPlan>>(4)
    private val changes = Mutex()
    private val preferences = context.getSharedPreferences("downloads", 0)
    private val mutableWifiOnly = kotlinx.coroutines.flow.MutableStateFlow(preferences.getBoolean("wifiOnly", false))
    val wifiOnly = mutableWifiOnly.asStateFlow()
    suspend fun setWifiOnly(value: Boolean) = changes.withLock {
        withContext(Dispatchers.IO) { check(preferences.edit().putBoolean("wifiOnly", value).commit()) }
        mutableWifiOnly.value = value
        val pending = library.dao.pendingDownloads().filter { it.state in setOf("RUNNING", "QUEUED") }
        pending.forEach { pauseWork(it.videoId, it.workId) }
        for (row in pending) {
            check(schedule(row.videoId, row, row.qualityHeight)) { "İndirme ağı güncellenemedi. Yeniden devam ettir." }
        }
    }

    fun availableQualities(plan: PlaybackPlan): List<Int> {
        prepared.put(plan.video.id, SystemClock.elapsedRealtime() to plan)
        return downloadableHeights(plan) +
            listOfNotNull(MP3_DOWNLOAD.takeIf { audioDownloadSource(plan) != null })
    }

    internal fun takePlan(id: String): PlaybackPlan? = prepared.remove(id)?.let { (time, plan) ->
        plan.takeIf { SystemClock.elapsedRealtime() - time < 45_000 }
    }

    suspend fun reconcilePending() = changes.withLock {
        for (batch in library.dao.pendingDownloads().chunked(100)) {
            val ids = batch.mapNotNull { row -> runCatching { UUID.fromString(row.workId) }.getOrNull() }
            val states = if (ids.isEmpty()) emptyMap() else work.getWorkInfosFlow(WorkQuery.fromIds(ids))
                .first().associate { it.id.toString() to it.state }
            for (row in batch) {
                when (downloadRecovery(states[row.workId])) {
                    DownloadRecovery.NONE -> Unit
                    DownloadRecovery.PAUSE -> library.dao.pauseDownload(row.videoId, row.workId)
                    DownloadRecovery.FAIL -> library.dao.failDownloadWork(row.videoId, row.workId,
                        "İndirme durdu. Kaldığı yerden devam ettirebilirsin.")
                    DownloadRecovery.RESCHEDULE -> {
                        val request = downloadRequest(row.videoId)
                        if (library.dao.replaceMissingDownloadWork(row.videoId, row.workId, request.id.toString()) == 1) {
                            submit(row.videoId, request)
                        }
                    }
                }
            }
        }
    }

    suspend fun enqueue(video: VideoItem, qualityHeight: Int, includeAudio: Boolean = true, includeSubtitles: Boolean = true): Boolean = changes.withLock {
        require(!video.isLive) { "Canlı yayınlar indirilemiyor." }
        require(qualityHeight in 1..1080 || qualityHeight == MP3_DOWNLOAD)
        library.storeVideo(video)
        if (video.channelAvatarUrl != null || video.channelUrl != null) library.rememberDownloadMetadata(video)
        val id = if (qualityHeight == MP3_DOWNLOAD) audioDownloadId(video.id) else video.id
        val old = library.dao.download(id)
        if (old?.state == "COMPLETE" && offlinePath(id) != null) return@withLock false
        if (old?.state in listOf("RUNNING", "QUEUED", "FINALIZING")) return@withLock false
        withContext(Dispatchers.IO) {
            check(context.getSharedPreferences("download-options", Context.MODE_PRIVATE).edit()
                .putBoolean("$id:audio", includeAudio).putBoolean("$id:subtitles", includeSubtitles).commit()) {
                "İndirme tercihleri kaydedilemedi."
            }
        }
        check(schedule(id, old, qualityHeight)) { "İndirme kuyruğa eklenemedi. Yeniden dene." }
        true
    }
    suspend fun pause(id: String) = changes.withLock {
        val old = library.dao.download(id) ?: return@withLock
        pauseWork(id, old.workId)
    }

    internal suspend fun pauseFromNotification(id: String, workId: UUID) = pauseWork(id, workId.toString())

    private suspend fun pauseWork(id: String, workId: String) {
        if (library.dao.pauseDownload(id, workId) == 1) {
            runCatching { UUID.fromString(workId) }.getOrNull()?.let(work::cancelWorkById)
        }
    }

    suspend fun resume(id: String) = changes.withLock {
        val old = library.dao.download(id) ?: return@withLock
        if (old.state in listOf("COMPLETE", "QUEUED", "RUNNING", "FINALIZING")) return@withLock
        check(schedule(id, old, old.qualityHeight)) { "İndirme başlatılamadı. Yeniden dene." }
    }
    suspend fun remove(id: String) {
        changes.withLock {
            withContext(Dispatchers.IO) {
                val old = library.dao.download(id) ?: return@withContext
                library.dao.removeDownload(id)
                runCatching { work.cancelWorkById(UUID.fromString(old.workId)).result.get() }
                val directory = File(context.filesDir, "downloads").apply { mkdirs() }
                val key = downloadKey(id)
                RandomAccessFile(File(directory, "$key.lock"), "rw").use { lock ->
                    lock.channel.lockDownload().use {
                        downloadTemporarySuffixes.forEach { File(directory, key + it).delete() }
                        val file = File(directory, "$key.${old.downloadExtension}")
                        file.delete()
                        if (old.downloadExtension == "mp4") OfflineCaptions.directory(file).deleteRecursively()
                    }
                }
            }
        }
    }
    suspend fun offlineCaptions(file: File) = withContext(Dispatchers.IO) {
        if (file.extension == "mp4") OfflineCaptions.read(file) else emptyList()
    }

    suspend fun saveOfflineCaptions(id: String, plan: PlaybackPlan): Int = withContext(Dispatchers.IO) {
        val directory = File(context.filesDir, "downloads").apply { mkdirs() }
        RandomAccessFile(directory.resolve("${downloadKey(id)}.lock"), "rw").use { lock ->
            lock.channel.lockDownload().use {
                val path = offlinePath(id) ?: error("Çevrimdışı video bulunamadı.")
                val video = File(path)
                require(video.extension == "mp4" && plan.video.id == id)
                OfflineCaptions.save(video, plan.subtitles)
                OfflineCaptions.read(video).size
            }
        }
    }
    suspend fun offlinePath(id: String, videoOnly: Boolean = false): String? = withContext(Dispatchers.IO) {
        val row = library.dao.download(id) ?: return@withContext null
        if (row.state != "COMPLETE") return@withContext null
        if (videoOnly && row.downloadExtension != "mp4") return@withContext null
        val directory = File(context.filesDir, "downloads").canonicalFile
        val file = File(directory, "${downloadKey(id)}.${row.downloadExtension}").canonicalFile
        file.path.takeIf {
            row.path == it && file.parentFile == directory && file.isFile &&
                file.length() == row.totalBytes &&
                file.canRead()
        }
    }
    private fun downloadRequest(id: String): OneTimeWorkRequest = OneTimeWorkRequestBuilder<VideoDownloadWorker>()
            .setInputData(workDataOf("videoId" to id))
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(if (mutableWifiOnly.value) NetworkType.UNMETERED else NetworkType.CONNECTED).build(),
            )
            .build()

    private suspend fun schedule(id: String, old: DownloadRecord?, qualityHeight: Int): Boolean {
        val request = downloadRequest(id)
        library.dao.putDownload(
            (
                old ?: DownloadRecord(
                    id,
                )
                ).copy(
                state = "QUEUED",
                workId = request.id.toString(),
                error = null,
                qualityHeight = qualityHeight,
                downloadedBytes = old?.downloadedBytes?.takeIf {
                    old.qualityHeight == qualityHeight
                } ?: 0,
                totalBytes = old?.totalBytes?.takeIf {
                    old.qualityHeight == qualityHeight
                } ?: -1,
            ),
        )
        return submit(id, request)
    }

    private suspend fun submit(id: String, request: OneTimeWorkRequest): Boolean {
        try {
            work.enqueueUniqueWork("download-${downloadKey(id)}", ExistingWorkPolicy.REPLACE, request).await()
            return true
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            library.dao.failDownloadWork(id, request.id.toString(), "İndirme başlatılamadı. Yeniden dene.")
            return false
        }
    }
}

internal enum class DownloadRecovery { NONE, PAUSE, FAIL, RESCHEDULE }

internal fun downloadRecovery(state: WorkInfo.State?): DownloadRecovery = when {
    state == null -> DownloadRecovery.RESCHEDULE
    state == WorkInfo.State.CANCELLED -> DownloadRecovery.PAUSE
    state.isFinished -> DownloadRecovery.FAIL
    else -> DownloadRecovery.NONE
}

private val DownloadRecord.downloadExtension: String
    get() = if (qualityHeight == MP3_DOWNLOAD) "mp3" else "mp4"

internal suspend fun FileChannel.lockDownload(): FileLock {
    while (true) {
        val lock = try {
            tryLock()
        } catch (_: OverlappingFileLockException) {
            null
        }
        if (lock != null) return lock
        delay(100)
    }
}

/** A server ignoring Range must replace the partial file, never append to it. */
internal fun resumeResponse(
    offset: Long,
    status: Int,
    contentRange: String?,
    previousValidator: String?,
    validator: String?,
): Long {
    if (status == 200) return 0
    require(status == 206) { "Sunucu indirmeyi desteklemiyor ($status)." }
    val match = Regex("bytes (\\d+)-(\\d+)/(\\d+)").matchEntire(contentRange.orEmpty())
        ?: throw IllegalArgumentException("Geçersiz kısmi yanıt.")
    val (start, end, total) = match.destructured
    require(
        start.toLong() == offset && end.toLong() >= start.toLong() && total.toLong() > end.toLong(),
    ) {
        "Dosya aralığı uyuşmuyor."
    }
    require(offset == 0L || (previousValidator != null && previousValidator == validator)) {
        "Dosya değişti; indirmeyi silip yeniden başlat."
    }
    return offset
}
