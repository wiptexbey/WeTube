package dev.PLACEHOLDER.app.data.download

import dev.PLACEHOLDER.app.model.AudioTrack
import dev.PLACEHOLDER.app.model.PlaybackPlan
import dev.PLACEHOLDER.app.model.VideoTrack
import java.net.URI
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import kotlinx.serialization.json.put

internal open class DownloadFailure(message: String) : IllegalArgumentException(message)

internal class DownloadHttpFailure(val status: Int) :
    DownloadFailure("Medya sunucusu isteği reddetti ($status).")

internal data class DownloadSelection(val video: VideoTrack, val audio: AudioTrack? = null) {
    // Addresses expire. The fingerprint identifies format selection without storing any signed URL.
    val key: String get() = downloadKey(
        "${video.mimeType}|${video.height}|${video.codecs}|${video.videoOnly}|" +
            "${audio?.mimeType}|${audio?.bitrate}|${audio?.id}|${audio?.language}",
    )
}

internal fun selectDownload(plan: PlaybackPlan, qualityHeight: Int = 0, includeAudio: Boolean = true,
    language: String = java.util.Locale.getDefault().toLanguageTag()): DownloadSelection {
    if (plan.isLive || plan.video.isLive) throw DownloadFailure("Canlı yayınlar indirilemiyor.")
    val mp4 = plan.videoTracks.filter {
        it.mimeType.substringBefore(';') == "video/mp4" &&
            it.qualityHeight in 1..1080 && (qualityHeight == 0 || it.qualityHeight == qualityHeight) &&
            it.url.isSecureDownloadUrl()
    }
    if (!includeAudio) {
        val silent = mp4.filter { it.videoOnly }.maxByOrNull { it.qualityHeight }
            ?: mp4.maxByOrNull { it.qualityHeight }
            ?: throw DownloadFailure("Bu kalitede video bulunamadı.")
        return DownloadSelection(silent)
    }
    val preferred = plan.copy(audioTracks = plan.audioTracks.filter { it.isDownloadableAac() }).preferredAudio(language)
    val localized = preferred?.takeIf {
        !it.original && it.language?.substringBefore('-').equals(language.substringBefore('-'), true) &&
            plan.audioTracks.mapNotNull { track -> track.language }.distinct().size > 1
    }
    if (localized == null) mp4.filterNot { it.videoOnly }.maxByOrNull { it.qualityHeight }
        ?.let { return DownloadSelection(it) }
    val video =
        mp4.filter {
            (it.videoOnly || localized != null) &&
                (
                    it.codecs?.startsWith("avc", true) == true ||
                        it.codecs?.startsWith("h264", true) == true
                    )
        }.maxByOrNull { it.qualityHeight }
            ?: throw DownloadFailure(
                if (qualityHeight == 0) {
                    "İndirme için uygun MP4 video bulunamadı."
                } else {
                    "${qualityHeight}p indirme seçeneği artık kullanılamıyor."
                },
            )
    val audio =
        preferred ?: throw DownloadFailure("İndirme için MP4/AAC ses bulunamadı.")
    return DownloadSelection(video, audio)
}

internal fun downloadableHeights(plan: PlaybackPlan): List<Int> =
    plan.videoTracks.map { it.qualityHeight }.distinct().sortedDescending().filter { height ->
        height in 1..1080 && runCatching { selectDownload(plan, height) }.isSuccess
    }

internal fun audioDownloadSource(plan: PlaybackPlan, language: String = java.util.Locale.getDefault().toLanguageTag()): AudioTrack? {
    if (plan.isLive || plan.video.isLive) return null
    return plan.copy(audioTracks = plan.audioTracks.filter { it.isDownloadableAac() }).preferredAudio(language) ?: plan.videoTracks.filter {
        !it.videoOnly && it.mimeType.substringBefore(';') == "video/mp4" &&
            it.url.isSecureDownloadUrl()
    }.minByOrNull { it.qualityHeight }?.let { AudioTrack(it.url, "video/mp4", it.bitrate) }
}

private fun AudioTrack.isDownloadableAac(): Boolean =
    mimeType.substringBefore(';') == "audio/mp4" &&
        codecs?.let { it.isBlank() || it.startsWith("mp4a.", ignoreCase = true) } != false &&
        url.isSecureDownloadUrl()

private fun String.isSecureDownloadUrl(): Boolean = runCatching {
    val uri = URI(this)
    uri.scheme == "https" && uri.host != null && uri.userInfo == null
}.getOrDefault(false)

internal data class ResumeMetadata(
    val selectionKey: String,
    val validator: String?,
    val totalBytes: Long,
    val downloadedBytes: Long,
) {
    fun encode(): String = buildJsonObject {
        put("version", 1)
        put("selection", selectionKey)
        put("total", totalBytes)
        put("downloaded", downloadedBytes)
        safeValidator(validator)?.let { put("validator", it) }
    }.toString()

    companion object {
        fun safeValidator(value: String?): String? = value?.takeIf {
            it.length <= 512 &&
                it.none(Char::isISOControl) &&
                !it.contains("http", true) &&
                !it.contains('?')
        }
        fun decode(value: String, selectionKey: String): ResumeMetadata {
            require(value.length <= 4096)
            val root = Json.parseToJsonElement(value).jsonObject
            require(root["version"]?.jsonPrimitive?.intOrNull == 1)
            val key = root["selection"]?.jsonPrimitive?.contentOrNull
            require(key == selectionKey && key.matches(Regex("[a-f0-9]{64}")))
            val total = root["total"]?.jsonPrimitive?.longOrNull ?: -1
            val downloaded = root["downloaded"]?.jsonPrimitive?.longOrNull ?: -1
            require(total in 8..20_000_000_000L && downloaded in 0..total)
            val validator = root["validator"]?.jsonPrimitive?.contentOrNull
            require(validator == safeValidator(validator))
            return ResumeMetadata(selectionKey, validator, total, downloaded)
        }
    }
}
