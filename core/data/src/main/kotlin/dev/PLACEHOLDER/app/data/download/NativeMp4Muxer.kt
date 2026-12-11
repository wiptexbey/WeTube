package dev.PLACEHOLDER.app.data.download

import android.media.MediaExtractor
import android.media.MediaFormat
import android.os.Build
import androidx.media3.common.C
import androidx.media3.common.util.MediaFormatUtil.createFormatFromMediaFormat
import androidx.media3.container.Mp4OrientationData
import androidx.media3.muxer.BufferInfo
import androidx.media3.muxer.Mp4Muxer
import androidx.media3.muxer.SeekableMuxerOutput
import java.io.File
import java.io.RandomAccessFile
import java.nio.ByteBuffer
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/** Container passthrough only: AVC and AAC samples are copied without decoding or encoding. */
internal object NativeMp4Muxer {
    suspend fun mux(video: File, audio: File?, output: File) {
        val videoSource = MediaExtractor()
        val audioSource = MediaExtractor()
        var finished = false
        try {
            videoSource.setDataSource(video.path)
            if (audio != null) audioSource.setDataSource(audio.path)
            if (videoSource.drmInitData != null ||
                (audio != null && audioSource.drmInitData != null)
            ) {
                throw DownloadFailure("Korumalı içerik indirilemiyor.")
            }
            val videoIndex = track(videoSource, "video/avc")
            val audioIndex = if (audio != null) track(audioSource, "audio/mp4a-latm") else -1
            if (videoIndex < 0 ||
                (audio != null && audioIndex < 0)
            ) {
                throw DownloadFailure(
                    "Bu video/ses biçimi MP4 birleştirme için desteklenmiyor.",
                )
            }
            val videoFormat = videoSource.getTrackFormat(videoIndex)
            val audioFormat = if (audio != null) audioSource.getTrackFormat(audioIndex) else null
            if (!videoFormat.containsKey(MediaFormat.KEY_HEIGHT) ||
                !videoFormat.containsKey(MediaFormat.KEY_WIDTH) ||
                minOf(videoFormat.getInteger(MediaFormat.KEY_WIDTH),
                    videoFormat.getInteger(MediaFormat.KEY_HEIGHT)) !in 1..1080
            ) {
                throw DownloadFailure("MP4 video boyutu desteklenmiyor.")
            }
            videoSource.selectTrack(videoIndex)
            if (audio != null) audioSource.selectTrack(audioIndex)
            RandomAccessFile(output, "rw").use { it.setLength(0) }
            val writer = Mp4Muxer.Builder(SeekableMuxerOutput.of(output.path))
                .setSampleBatchingEnabled(false)
                .setSampleCopyingEnabled(false)
                .build()
            writer.use {
                val videoTarget = writer.addTrack(createFormatFromMediaFormat(videoFormat))
                val audioTarget = audioFormat?.let { writer.addTrack(createFormatFromMediaFormat(it)) }
                if (videoFormat.containsKey(MediaFormat.KEY_ROTATION)) {
                    writer.addMetadataEntry(
                        Mp4OrientationData(videoFormat.getInteger(MediaFormat.KEY_ROTATION)),
                    )
                }
                val maxSampleBytes = 16 * 1024 * 1024
                var buffer = ByteBuffer.allocateDirect(
                    if (Build.VERSION.SDK_INT >= 28) 256 * 1024 else maxSampleBytes,
                )
                val counts = longArrayOf(0, 0)
                val previousTimes = longArrayOf(-1, -1)
                while (videoSource.sampleTime >= 0 || (audio != null && audioSource.sampleTime >= 0)) {
                    currentCoroutineContext().ensureActive()
                    val useVideo =
                        videoSource.sampleTime >= 0 &&
                            (
                                audio == null || audioSource.sampleTime < 0 ||
                                    videoSource.sampleTime <= audioSource.sampleTime
                                )
                    val source = if (useVideo) videoSource else audioSource
                    val index = if (useVideo) 0 else 1
                    if (source.sampleFlags and MediaExtractor.SAMPLE_FLAG_ENCRYPTED !=
                        0
                    ) {
                        throw DownloadFailure("Şifreli medya örnekleri desteklenmiyor.")
                    }
                    if (Build.VERSION.SDK_INT >= 28 && source.sampleSize > buffer.capacity()) {
                        val needed = source.sampleSize
                        if (needed > maxSampleBytes) throw DownloadFailure("Medya örneği çok büyük.")
                        buffer = ByteBuffer.allocateDirect(
                            maxOf(needed.toInt(), buffer.capacity() * 2).coerceAtMost(maxSampleBytes),
                        )
                    }
                    buffer.clear()
                    val size = source.readSampleData(buffer, 0)
                    if (size < 0) throw DownloadFailure("Medya dosyası tamamlanmadı.")
                    val time = source.sampleTime
                    if (!useVideo && time <
                        previousTimes[index]
                    ) {
                        throw DownloadFailure("Medya zamanlaması desteklenmiyor.")
                    }
                    buffer.position(0)
                    buffer.limit(size)
                    val info = BufferInfo(
                        time,
                        size,
                        if (source.sampleFlags and MediaExtractor.SAMPLE_FLAG_SYNC !=
                            0
                        ) {
                            C.BUFFER_FLAG_KEY_FRAME
                        } else {
                            0
                        },
                    )
                    writer.writeSampleData(if (useVideo) videoTarget else requireNotNull(audioTarget), buffer, info)
                    previousTimes[index] = time
                    counts[index]++
                    source.advance()
                }
                if (counts[0] == 0L || (audio != null && counts[1] == 0L)) throw DownloadFailure("Video veya ses verisi eksik.")
            }
            RandomAccessFile(output, "rw").use { it.fd.sync() }
            validate(output, requireAudio = audio != null)
            finished = true
        } finally {
            videoSource.release()
            audioSource.release()
            if (!finished) output.delete()
        }
    }

    fun validate(file: File, requireAudio: Boolean = true) {
        val source = MediaExtractor()
        try {
            source.setDataSource(file.path)
            val video = (0 until source.trackCount).firstOrNull {
                source.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("video/") ==
                    true
            }
            val audio = (0 until source.trackCount).firstOrNull {
                source.getTrackFormat(it).getString(MediaFormat.KEY_MIME)?.startsWith("audio/") ==
                    true
            }
            if (video == null || (requireAudio && audio == null) ||
                source.drmInitData != null
            ) {
                throw DownloadFailure("Tam video ve ses dosyası doğrulanamadı.")
            }
            listOfNotNull(video, audio).forEach {
                source.selectTrack(it)
                source.seekTo(0, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
                if (source.sampleTime < 0) throw DownloadFailure("Medya dosyasında veri eksik.")
                source.unselectTrack(it)
            }
        } finally {
            source.release()
        }
    }

    private fun track(source: MediaExtractor, mime: String): Int =
        (0 until source.trackCount).firstOrNull {
            source.getTrackFormat(it).getString(MediaFormat.KEY_MIME) ==
                mime
        }
            ?: -1
}
