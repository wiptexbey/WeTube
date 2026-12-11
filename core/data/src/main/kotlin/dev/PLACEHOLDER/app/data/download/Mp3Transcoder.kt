package dev.PLACEHOLDER.app.data.download

import android.media.AudioFormat
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import java.io.File
import java.nio.ByteOrder
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

internal suspend fun transcodeMp3(input: File, output: File) {
    val extractor = MediaExtractor()
    var decoder: MediaCodec? = null
    try {
        extractor.setDataSource(input.path)
        if (extractor.drmInitData != null) throw DownloadFailure("Korumalı içerik indirilemiyor.")
        val track = (0 until extractor.trackCount).firstOrNull {
            extractor.getTrackFormat(it).getString(MediaFormat.KEY_MIME) == "audio/mp4a-latm"
        } ?: throw DownloadFailure("MP3 için uyumlu AAC ses bulunamadı.")
        extractor.selectTrack(track)
        val format = extractor.getTrackFormat(track)
        format.setInteger(MediaFormat.KEY_PCM_ENCODING, AudioFormat.ENCODING_PCM_16BIT)
        val codec = MediaCodec.createDecoderByType("audio/mp4a-latm").also { decoder = it }
        codec.configure(format, null, null, 0)
        codec.start()
        output.outputStream().buffered(64 * 1024).use { target -> coroutineScope {
            var encoder: Mp3EncodingPipeline? = null
            try {
                val info = MediaCodec.BufferInfo()
                var inputEnded = false
                var outputEnded = false
                var lastOutput = System.nanoTime()
                while (!outputEnded) {
                    currentCoroutineContext().ensureActive()
                    var fedInput = false
                    while (!inputEnded) {
                        currentCoroutineContext().ensureActive()
                        val index = codec.dequeueInputBuffer(0)
                        if (index < 0) break
                        fedInput = true
                        if (extractor.sampleTime >= 0 &&
                            extractor.sampleFlags and MediaExtractor.SAMPLE_FLAG_ENCRYPTED != 0
                        ) {
                            throw DownloadFailure("Şifreli ses örnekleri desteklenmiyor.")
                        }
                        val buffer = requireNotNull(codec.getInputBuffer(index))
                        buffer.clear()
                        val size = extractor.readSampleData(buffer, 0)
                        inputEnded = size < 0
                        val flags = if (inputEnded) MediaCodec.BUFFER_FLAG_END_OF_STREAM else 0
                        codec.queueInputBuffer(
                            index, 0, size.coerceAtLeast(0),
                            extractor.sampleTime.coerceAtLeast(0), flags,
                        )
                        if (!inputEnded) extractor.advance()
                    }
                    val index = codec.dequeueOutputBuffer(info, if (fedInput) 0 else 10_000)
                    if (index >= 0) {
                        lastOutput = System.nanoTime()
                        try {
                        if (info.size > 0 && info.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG == 0) {
                            val pcm = requireNotNull(codec.getOutputBuffer(index))
                            val pcmFormat = codec.outputFormat
                            if (encoder == null) {
                                if (pcmFormat.containsKey(MediaFormat.KEY_PCM_ENCODING) &&
                                    pcmFormat.getInteger(MediaFormat.KEY_PCM_ENCODING) !=
                                    AudioFormat.ENCODING_PCM_16BIT
                                ) throw DownloadFailure("Ses çözücüsü uyumlu PCM vermedi.")
                                encoder = Mp3EncodingPipeline(
                                    this,
                                    pcmFormat.getInteger(MediaFormat.KEY_SAMPLE_RATE),
                                    pcmFormat.getInteger(MediaFormat.KEY_CHANNEL_COUNT), target,
                                )
                            }
                            pcm.limit(info.offset + info.size)
                            pcm.position(info.offset)
                            encoder.submit(pcm.order(ByteOrder.nativeOrder()).asShortBuffer())
                        }
                        outputEnded = info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM != 0
                        } finally { codec.releaseOutputBuffer(index, false) }
                    } else if (System.nanoTime() - lastOutput > 10_000_000_000L) {
                        throw DownloadFailure("Ses çözümleme zaman aşımına uğradı.")
                    }
                }
                encoder?.finish() ?: throw DownloadFailure("Dosyada ses verisi bulunamadı.")
            } finally {
                encoder?.cancel()
            }
        } }
        output.inputStream().use {
            if (it.read() != 0xff || it.read() and 0xe6 != 0xe2) {
                throw DownloadFailure("MP3 çıktısı doğrulanamadı.")
            }
        }
    } finally {
        runCatching { decoder?.release() }
        extractor.release()
    }
}
