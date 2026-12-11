package dev.PLACEHOLDER.app.model

import java.net.URI
import kotlinx.serialization.Serializable

@Serializable
data class VideoItem(
    val id: String,
    val title: String,
    val channel: String,
    val url: String,
    val thumbnailUrl: String? = null,
    val durationSeconds: Long = 0,
    val viewCount: Long = -1,
    val channelUrl: String? = null,
    val isShort: Boolean = false,
    val isLive: Boolean = false,
    val publishedText: String? = null,
    val channelAvatarUrl: String? = null,
    val publishedAtMs: Long? = null,
    val publishedTimeKnown: Boolean = false,
    val isMusic: Boolean = false,
    val isSong: Boolean = false,
    val contentCategoryId: Int? = null,
    val topicKey: String? = null,
)

private val shortRecommendationTag = Regex("(?i)#(?:shorts|ytshorts|shortvideo)\\b")
fun VideoItem.isShortRecommendation(): Boolean = isShort ||
    (url.contains("/shorts/") && runCatching { URI(url).path.orEmpty().startsWith("/shorts/") }.getOrDefault(false)) ||
    shortRecommendationTag.containsMatchIn(title)

private val musicRecommendationTitle = Regex("(?i)\\b(official audio|official music video|lyric video|lyrics video|visualizer)\\b")

fun VideoItem.isMusicRecommendation(): Boolean = isMusic || isSong || contentCategoryId == 10 ||
    channel.trim().endsWith(" - Topic", true) || channel.trim().endsWith("VEVO", true) ||
    musicRecommendationTitle.containsMatchIn(title)

data class SearchPage(val videos: List<VideoItem>, val nextPageToken: String? = null)

const val MP3_DOWNLOAD = -1

fun audioDownloadId(videoId: String): String = "$videoId:mp3"
fun downloadSourceId(downloadId: String): String = downloadId.removeSuffix(":mp3")

data class VideoTrack(
    val url: String,
    val mimeType: String,
    val height: Int,
    val videoOnly: Boolean,
    val codecs: String? = null,
    val bitrate: Int = 0,
    val width: Int = 0,
    val frameRate: Int = 0,
    val ranges: Mp4Ranges? = null,
    val sourceQualityHeight: Int = 0,
) {
    val qualityHeight: Int get() = sourceQualityHeight.takeIf { it in 1..4320 }
        ?: if (width > 0 && height > 0) minOf(width, height) else maxOf(width, height).coerceAtLeast(0)
}

data class AudioTrack(
    val url: String,
    val mimeType: String,
    val bitrate: Int,
    val language: String? = null,
    val label: String? = null,
    val id: String? = null,
    val codecs: String? = null,
    val ranges: Mp4Ranges? = null,
    val original: Boolean = false,
)

data class Mp4Ranges(val initStart: Int, val initEnd: Int, val indexStart: Int, val indexEnd: Int)

enum class VideoQuality(val maxHeight: Int) {
    AUTO(720),
    P360(360),
    P480(480),
    P720(720),
    P1080(1080),
    P144(144),
    P240(240),
    P1440(1440),
    P2160(2160),
    P2880(2880),
    P4320(4320),
}

data class SelectedStream(
    val url: String,
    val mimeType: String,
    val audioUrl: String? = null,
    val height: Int = 0,
)

class NoPlayableStreamException : IllegalStateException("No playable video and audio combination")

data class PlaybackPlan(
    val video: VideoItem,
    val videoTracks: List<VideoTrack>,
    val audioTracks: List<AudioTrack>,
    val hlsUrl: String? = null,
    val description: String = "",
    val relatedVideos: List<VideoItem> = emptyList(),
    val subtitles: List<SubtitleTrack> = emptyList(),
    val chapters: List<Chapter> = emptyList(),
    val channelUrl: String? = null,
    val isLive: Boolean = false,
    val dashUrl: String? = null,
    val seekStoryboard: SeekStoryboard? = null,
    val creatorCards: List<CreatorVideoCard> = emptyList(),
) {
    fun adaptiveStream(): SelectedStream? = hlsUrl?.takeIf { it.isSecureMediaUrl() }
        ?.let { SelectedStream(it, "application/x-mpegURL") }
        ?: dashUrl?.takeIf { it.isSecureMediaUrl() }
            ?.let { SelectedStream(it, "application/dash+xml") }

    fun select(quality: VideoQuality, preferCombined: Boolean = false): SelectedStream {
        if (isLive) adaptiveStream()?.let { return it }
        val audio = preferredAudio()
        val candidates = videoTracks.filter {
            it.url.isSecureMediaUrl() &&
                (!it.videoOnly || audio != null)
        }
        val bounded = candidates.filter { it.qualityHeight <= quality.maxHeight }
        val combined = bounded.filter { !it.videoOnly && it.isAvc && it.qualityHeight >= 480 }
        val selected =
            (if (preferCombined && combined.isNotEmpty()) combined else bounded).maxWithOrNull(
                compareBy<VideoTrack> { it.qualityHeight }.thenBy { it.isAvc }.thenBy {
                    it.mimeType ==
                        "video/mp4"
                },
            )
                ?: candidates.minWithOrNull(
                    compareBy<VideoTrack> {
                        it.qualityHeight
                    }.thenByDescending { it.isAvc }.thenByDescending {
                        it.mimeType ==
                            "video/mp4"
                    },
                )
        if (selected != null) {
            return SelectedStream(
                selected.url,
                selected.mimeType,
                audio?.url.takeIf {
                    selected.videoOnly
                },
                selected.qualityHeight,
            )
        }
        return adaptiveStream() ?: throw NoPlayableStreamException()
    }

    fun preferredAudio(language: String? = null): AudioTrack? =
        audioTracks.filter { it.url.isSecureMediaUrl() }.maxWithOrNull(
            compareBy<AudioTrack> { language != null && it.language.equals(language, ignoreCase = true) }
                .thenBy {
                    language != null && it.language != null &&
                        it.language.substringBefore('-').equals(language.substringBefore('-'), ignoreCase = true)
                }
                .thenBy { it.original }
                .thenBy { it.mimeType == "audio/mp4" }.thenBy { it.bitrate },
        )

    fun deviceAudioLanguage(deviceLanguage: String): String? =
        if (audioTracks.mapNotNull { it.language }.distinct().size > 1) preferredAudio(deviceLanguage)?.language
        else null

    fun selectShort(language: String? = null): SelectedStream {
        val ceiling = VideoQuality.P480.maxHeight
        val secure = videoTracks.filter { it.url.isSecureMediaUrl() }
        if (language == null) {
            val combined = secure.filter { !it.videoOnly && it.isAvc && it.qualityHeight in 360..ceiling }
                .maxByOrNull { it.qualityHeight }
            if (combined != null) return SelectedStream(combined.url, combined.mimeType, height = combined.qualityHeight)
        } else {
            val audio = preferredAudio(language)
            if (audio != null) {
                val split = secure.filter { it.videoOnly }
                val selected = split.filter { it.qualityHeight <= ceiling }
                    .maxWithOrNull(compareBy<VideoTrack> { it.qualityHeight }.thenBy { it.isAvc })
                    ?: split.minByOrNull { it.qualityHeight }
                if (selected != null) {
                    return SelectedStream(selected.url, selected.mimeType, audio.url, selected.qualityHeight)
                }
            }
        }
        return select(VideoQuality.P480, preferCombined = true)
    }

    val availableHeights: List<Int>
        get() = videoTracks.filter {
            it.url.isSecureMediaUrl() &&
                (!it.videoOnly || audioTracks.any { audio -> audio.url.isSecureMediaUrl() })
        }
            .map { it.qualityHeight }.distinct().sorted()
}

private val VideoTrack.isAvc: Boolean
    get() = codecs?.let { it.startsWith("avc", true) || it.startsWith("h264", true) } == true

private fun String.isSecureMediaUrl(): Boolean = runCatching {
    val uri = URI(this)
    uri.scheme.equals("https", ignoreCase = true) && !uri.host.isNullOrBlank() &&
        uri.userInfo == null
}.getOrDefault(false)
