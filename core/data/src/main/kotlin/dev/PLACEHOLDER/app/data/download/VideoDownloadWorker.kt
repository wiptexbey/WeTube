package dev.PLACEHOLDER.app.data.download

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.os.SystemClock
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import dev.PLACEHOLDER.app.data.library.LocalLibrary
import dev.PLACEHOLDER.app.data.repository.BrowseRepository
import dev.PLACEHOLDER.app.data.repository.VideoRepository
import dev.PLACEHOLDER.app.model.MP3_DOWNLOAD
import dev.PLACEHOLDER.app.model.PlaybackPlan
import java.io.File
import java.io.RandomAccessFile
import java.io.IOException
import java.io.EOFException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@EntryPoint
@InstallIn(SingletonComponent::class)
interface LibraryWorkerEntryPoint {
    fun library(): LocalLibrary
    fun videos(): VideoRepository
    fun downloads(): DownloadCoordinator
    fun browse(): BrowseRepository
    fun avatarCache(): DownloadAvatarCache
}

class VideoDownloadWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {
    private val transfer = DownloadTransfer()
    private val pauseAction by lazy {
        val pause = Intent(applicationContext, PauseDownloadReceiver::class.java)
            .setData(Uri.fromParts("wetube-download", id.toString(), null))
            .putExtra("videoId", inputData.getString("videoId"))
        Notification.Action.Builder(
            null, "Duraklat",
            PendingIntent.getBroadcast(applicationContext, 0, pause, PendingIntent.FLAG_IMMUTABLE),
        ).build()
    }

    private companion object { val slots = kotlinx.coroutines.sync.Semaphore(2) }
    override suspend fun doWork(): Result {
        if (!slots.tryAcquire()) return Result.retry()
        return try { transferVideo() } finally { slots.release() }
    }
    private suspend fun transferVideo(): Result = withContext(Dispatchers.IO) {
        val entry = EntryPointAccessors.fromApplication(
            applicationContext,
            LibraryWorkerEntryPoint::class.java,
        )
        val library = entry.library()
        val videoId = inputData.getString("videoId") ?: return@withContext Result.failure()
        val workId = id.toString()
        var row = library.dao.download(videoId) ?: return@withContext Result.success()
        if (row.workId != workId || row.state !in listOf("QUEUED", "RUNNING", "FINALIZING")) {
            return@withContext Result.success()
        }
        suspend fun update(state: String, error: String? = null) {
            row = row.copy(state = state, error = error, validator = null)
            library.dao.updateDownload(
                videoId,
                workId,
                row.state,
                row.downloadedBytes,
                row.totalBytes,
                row.path,
                null,
                row.error,
            )
        }
        try {
            val manager = applicationContext.getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(
                NotificationChannel("downloads", "İndirmeler", NotificationManager.IMPORTANCE_LOW),
            )
            setForeground(foreground("İndirme hazırlanıyor"))
            update("RUNNING")
            val video = library.downloadVideo(videoId) ?: throw DownloadFailure("Video bulunamadı.")
            val mp3 = row.qualityHeight == MP3_DOWNLOAD
            val preferences = applicationContext.getSharedPreferences("download-options", android.content.Context.MODE_PRIVATE)
            val includeAudio = preferences.getBoolean("$videoId:audio", true)
            val includeSubtitles = preferences.getBoolean("$videoId:subtitles", true)
            val directory = File(applicationContext.filesDir, "downloads").apply { mkdirs() }
            val key = downloadKey(videoId)
            val complete = File(directory, "$key.${if (mp3) "mp3" else "mp4"}")
            RandomAccessFile(File(directory, "$key.lock"), "rw").use { lock ->
                lock.channel.lockDownload().use {
                    currentCoroutineContext().ensureActive()
                    val active = library.dao.download(videoId)
                    if (active?.workId != workId || active.state != "RUNNING") {
                        return@withContext Result.success()
                    }
                    val receipt = DownloadReceipt(directory, key, if (!mp3 && !includeAudio) -row.qualityHeight else row.qualityHeight)
                    suspend fun publish(ready: File): Boolean = withContext(NonCancellable) {
                        library.finishDownload(videoId, workId) {
                            if (ready != complete) {
                                try {
                                    moveDownloadFile(ready, complete)
                                } catch (_: IOException) {
                                    throw DownloadFailure("Dosya kaydedilemedi.")
                                }
                            }
                            complete
                        }.also { saved ->
                            if (saved) downloadTemporarySuffixes.forEach { File(directory, key + it).delete() }
                        }
                    }
                    val recovered = receipt.recover(complete)
                    if (recovered != null) {
                        update("FINALIZING")
                        publish(recovered)
                        return@withContext Result.success()
                    }
                    receipt.discard()
                    val progressLock = Mutex()
                    val transferred = LongArray(2)
                    val sizes = LongArray(2) { -1 }
                    var lastProgressUpdate = 0L
                    var lastNotification = 0L
                    var lastNotificationText = ""
                    suspend fun fetch(
                        url: String, track: String, fingerprint: String, index: Int, parts: Int,
                    ): File = transfer.fetch(
                        url, File(directory, "$key.$track.part"),
                        File(directory, "$key.$track.json"), downloadKey(fingerprint + track),
                    ) { bytes, total ->
                        progressLock.withLock {
                            transferred[index] = stableTransferredBytes(transferred[index], bytes, sizes[index], total)
                            sizes[index] = total
                            val knownTotal = sizes.take(parts).takeIf { it.all { size -> size > 0 } }
                                ?.sum() ?: -1
                            row = row.copy(downloadedBytes = stableTransferredBytes(row.downloadedBytes, transferred.sum(), row.totalBytes, knownTotal),
                                totalBytes = knownTotal.takeIf { it > 0 } ?: row.totalBytes)
                            val now = SystemClock.elapsedRealtime()
                            if (now - lastProgressUpdate >= 1_000) {
                                lastProgressUpdate = now
                                update("RUNNING")
                            }
                            if (now - lastNotification >= 3_000) {
                                lastNotification = now
                                val progress = if (knownTotal > 0) {
                                    "${(row.downloadedBytes * 100 / knownTotal).coerceAtMost(99)}%"
                                } else {
                                    "İndiriliyor"
                                }
                                if (progress != lastNotificationText) {
                                    lastNotificationText = progress
                                    val info = foreground(progress)
                                    runCatching { manager.notify(info.notificationId, info.notification) }
                                }
                            }
                        }
                    }
                    suspend fun prepare(plan: PlaybackPlan): File {
                        if (mp3) {
                            val source = audioDownloadSource(plan)
                                ?: throw DownloadFailure("MP3 için uygun ses akışı bulunamadı.")
                            val fingerprint = "${source.mimeType}|${source.bitrate}|${source.id}"
                            val audio = timed("Audio transfer") {
                                fetch(source.url, "audio", fingerprint, 0, 1)
                            }
                            update("FINALIZING")
                            setForeground(foreground("Ses MP3 olarak dönüştürülüyor"))
                            val target = File(directory, "$key.mp3.part")
                            timed("MP3 encoding") { transcodeMp3(audio, target) }
                            return target
                        }
                        val selection = selectDownload(plan, row.qualityHeight, includeAudio)
                        val audio = selection.audio
                        if (audio == null) {
                            val videoPart = timed("Video transfer") {
                                fetch(selection.video.url, "video", selection.key, 0, 1)
                            }
                            update("FINALIZING")
                            if (!includeAudio && !selection.video.videoOnly) {
                                return File(directory, "$key.mux.part").also { NativeMp4Muxer.mux(videoPart, null, it) }
                            }
                            NativeMp4Muxer.validate(videoPart, requireAudio = includeAudio)
                            return videoPart
                        }
                        val (videoPart, audioPart) = timed("Video and audio transfer") {
                            coroutineScope {
                                val videoTrack = async {
                                    fetch(selection.video.url, "video", selection.key, 0, 2)
                                }
                                val audioTrack = async { fetch(audio.url, "audio", selection.key, 1, 2) }
                                videoTrack.await() to audioTrack.await()
                            }
                        }
                        update("FINALIZING")
                        setForeground(foreground("Video ve ses birleştiriliyor"))
                        return File(directory, "$key.mux.part").also {
                            timed("MP4 muxing") { NativeMp4Muxer.mux(videoPart, audioPart, it) }
                        }
                    }
                    var plan = entry.downloads().takePlan(video.id)
                        ?: timed("Media source resolution") { entry.videos().resolveBackground(video.url) }
                    library.rememberDownloadMetadata(plan.video)
                    val avatarWarm = async {
                        plan.video.channelAvatarUrl?.let { avatar ->
                            try { kotlinx.coroutines.withTimeoutOrNull(3_000) { entry.avatarCache().warm(avatar) } }
                            catch (cancelled: CancellationException) { throw cancelled }
                            catch (_: Exception) { /* Avatar availability must not fail a media download. */ }
                        }
                    }
                    suspend fun prepareWithRetry(): File = try {
                        prepare(plan)
                    } catch (transient: IOException) {
                        currentCoroutineContext().ensureActive()
                        if (row.state != "FINALIZING") throw transient
                        prepare(plan)
                    }
                    val ready = try {
                        prepareWithRetry()
                    } catch (expired: DownloadHttpFailure) {
                        if (expired.status !in setOf(403, 404, 410)) throw expired
                        plan = entry.videos().resolveBackground(video.url, refresh = true)
                        prepareWithRetry()
                    }
                    currentCoroutineContext().ensureActive()
                    receipt.record(ready)
                    val saved = publish(ready)
                    if (!saved) return@withContext Result.success()
                    if (!mp3 && includeSubtitles && plan.subtitles.isNotEmpty()) {
                        try {
                            timed("Optional captions") { OfflineCaptions.save(complete, plan.subtitles) }
                        } catch (cancelled: CancellationException) {
                            throw cancelled
                        } catch (_: Exception) {
                            // Caption failures are independent of the already saved video.
                        }
                    }
                }
            }
            Result.success()
        } catch (cancelled: CancellationException) {
            // WorkManager starts it again when constraints return. An explicit pause is saved separately.
            withContext(NonCancellable) { update("QUEUED") }
            throw cancelled
        } catch (error: Exception) {
            if (runAttemptCount < 2 && isTransientDownloadError(error)) {
                update("QUEUED")
                return@withContext Result.retry()
            }
            // Only messages created by our closed DownloadFailure type may enter persistent state.
            // Network exceptions can contain signed URLs.
            val message = (error as? DownloadFailure)?.message
                ?: "İndirme kesildi veya medya biçimi desteklenmiyor. Yeniden devam ettir."
            update(
                "FAILED",
                message,
            )
            Result.failure()
        }
    }

    private suspend fun <T> timed(stage: String, operation: suspend () -> T): T {
        val started = SystemClock.elapsedRealtime()
        try {
            return operation()
        } finally {
            Log.d("WiTubeDownload", "$stage in ${SystemClock.elapsedRealtime() - started}ms")
        }
    }

    private fun foreground(text: String): ForegroundInfo {
        val notification = Notification.Builder(applicationContext, "downloads")
            .setSmallIcon(android.R.drawable.stat_sys_download)
            .setContentTitle("WeTube indirmesi")
            .setContentText(text)
            .setOngoing(true)
            .addAction(pauseAction)
            .build()
        return if (Build.VERSION.SDK_INT >=
            29
        ) {
            ForegroundInfo(
                9000 + (id.hashCode() and 1023),
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            ForegroundInfo(9000 + (id.hashCode() and 1023), notification)
        }
    }
}

internal fun isTransientDownloadError(error: Exception): Boolean =
    error is EOFException || error is SocketTimeoutException || error is SocketException ||
        error is UnknownHostException ||
        error is DownloadHttpFailure && error.status in setOf(408, 429, 500, 502, 503, 504)

internal fun stableTransferredBytes(previous: Long, received: Long, previousTotal: Long, total: Long): Long =
    if (previousTotal > 0 && total > 0 && previousTotal != total) received.coerceAtLeast(0)
    else maxOf(previous, received).coerceAtLeast(0)
