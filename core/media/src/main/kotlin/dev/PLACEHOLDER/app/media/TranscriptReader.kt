package dev.PLACEHOLDER.app.media

import androidx.media3.common.Format
import androidx.media3.common.util.UnstableApi
import androidx.media3.extractor.text.SubtitleParser
import dev.PLACEHOLDER.app.model.SubtitleTrack
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.net.URI
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.util.concurrent.TimeUnit

data class TranscriptLine(val positionMs: Long, val text: String)

private val transcriptClient by lazy {
    OkHttpClient.Builder().callTimeout(12, TimeUnit.SECONDS).followRedirects(false).build()
}
private const val MAX_SUBTITLE_BYTES = 2 * 1024 * 1024
private const val MAX_TRANSCRIPT_LINES = 10_000
internal val transcriptMimeTypes = setOf(dev.PLACEHOLDER.app.model.WORD_TIMED_CAPTION_MIME, "text/vtt", "application/ttml+xml", "application/x-subrip")

@UnstableApi
internal suspend fun readTranscriptTrack(
    track: SubtitleTrack,
    offline: Boolean,
    downloadDirectory: File,
): List<TranscriptLine> {
    val mimeType = track.mimeType.substringBefore(';')
    require(mimeType in transcriptMimeTypes)
    val uri = URI(track.url)
    val bytes = if (offline) {
        require(uri.scheme == "file")
        val file = File(uri).canonicalFile
        val root = downloadDirectory.canonicalFile
        require(file.parentFile?.parentFile == root && file.parentFile?.name?.endsWith(".captions") == true)
        require(file.isFile && file.length() in 1..MAX_SUBTITLE_BYTES.toLong())
        file.inputStream().use { readSubtitleBytes(it) }
    } else {
        require(uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.userInfo == null)
        val request = Request.Builder().url(track.url).build()
        transcriptClient.newCall(request).awaitResponse().use { response ->
            if (!response.isSuccessful) throw IOException("Subtitle unavailable")
            readSubtitleBytes(response.body.byteStream())
        }
    }
    if (mimeType == dev.PLACEHOLDER.app.model.WORD_TIMED_CAPTION_MIME) {
        return json3Captions(bytes.toString(Charsets.UTF_8), wordUpdates = false)
            .take(MAX_TRANSCRIPT_LINES).map { TranscriptLine(it.startMs, it.text) }
    }
    val format = Format.Builder().setSampleMimeType(mimeType).build()
    val lines = ArrayList<TranscriptLine>()
    val job = currentCoroutineContext()
    CaptionParserFactory().create(format).parse(bytes, SubtitleParser.OutputOptions.allCues()) { timing ->
        job.ensureActive()
        if (timing.startTimeUs < 0 || lines.size >= MAX_TRANSCRIPT_LINES) return@parse
        val text = timing.cues.mapNotNull { it.text?.toString()?.trim()?.takeIf(String::isNotEmpty) }
            .distinct().joinToString("\n")
        if (text.isNotEmpty()) lines += TranscriptLine(timing.startTimeUs / 1_000, text)
    }
    return normalizeTranscript(lines)
}

private suspend fun Call.awaitResponse(): Response = suspendCancellableCoroutine { continuation ->
    continuation.invokeOnCancellation { cancel() }
    enqueue(object : Callback {
        override fun onFailure(call: Call, e: IOException) {
            continuation.resumeWithException(e)
        }

        override fun onResponse(call: Call, response: Response) {
            continuation.resume(response) { _, pending, _ -> pending.close() }
        }
    })
}

private suspend fun readSubtitleBytes(input: InputStream): ByteArray {
    val output = ByteArrayOutputStream()
    val buffer = ByteArray(8_192)
    while (true) {
        currentCoroutineContext().ensureActive()
        val count = input.read(buffer)
        if (count < 0) return output.toByteArray()
        if (output.size() + count > MAX_SUBTITLE_BYTES) throw IOException("Subtitle too large")
        output.write(buffer, 0, count)
    }
}

internal fun normalizeTranscript(lines: List<TranscriptLine>): List<TranscriptLine> = buildList {
    for (line in lines.sortedBy { it.positionMs }) {
        val last = lastOrNull()
        if (last == null || last.text != line.text || line.positionMs - last.positionMs > 1_500) {
            add(line)
        }
    }
}
