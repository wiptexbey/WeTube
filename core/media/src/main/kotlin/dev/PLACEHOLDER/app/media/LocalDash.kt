package dev.PLACEHOLDER.app.media

import dev.PLACEHOLDER.app.model.Mp4Ranges
import dev.PLACEHOLDER.app.model.PlaybackPlan
import java.net.URI

internal data class LocalDash(val baseUrl: String, val manifest: String, val fixedHeight: Int?)

internal fun PlaybackPlan.localDash(audioLanguage: String?, requiredHeight: Int? = null): LocalDash? {
    if (isLive || video.durationSeconds <= 0) return null
    val audio = audioTracks.filter {
        it.mimeType == "audio/mp4" && it.bitrate in 1..512 &&
            it.codecs?.matches(AAC_CODEC) == true && it.ranges.isValid() && it.url.isHttps() &&
            (audioLanguage == null || it.language == audioLanguage)
    }.maxByOrNull { it.original } ?: return null
    val tracks = videoTracks.filter {
        it.videoOnly && it.mimeType in setOf("video/mp4", "video/webm") && it.qualityHeight in 144..4320 &&
            it.width > 0 && it.bitrate > 0 && it.codecs?.matches(VIDEO_CODEC) == true &&
            it.ranges.isValid() && it.url.isHttps()
    }.sortedWith(compareBy({ it.qualityHeight }, { it.frameRate > 30 }, { it.bitrate }))
        .distinctBy { Triple(it.qualityHeight, it.mimeType, it.codecs?.substringBefore('.')) }
    if (tracks.isEmpty() || (requiredHeight != null && tracks.none { it.qualityHeight == requiredHeight }) || (requiredHeight == null &&
            (tracks.size < 2 || tracks.first().qualityHeight > 720))
    ) return null

    val manifest = buildString {
        append("<MPD xmlns=\"urn:mpeg:dash:schema:mpd:2011\" type=\"static\" ")
        append("profiles=\"urn:mpeg:dash:profile:isoff-on-demand:2011\" ")
        append("minBufferTime=\"PT1.5S\" ")
        append("mediaPresentationDuration=\"PT${video.durationSeconds}S\">")
        append("<Period start=\"PT0S\">")
        val groups = tracks.groupBy { it.mimeType to it.codecs?.substringBefore('.') }
        var representation = 0
        groups.entries.forEachIndexed { groupIndex, (format, formats) ->
            append("<AdaptationSet id=\"$groupIndex\" mimeType=\"${format.first}\" contentType=\"video\">")
            formats.forEach { track ->
                append("<Representation id=\"v${representation++}\" bandwidth=\"${track.bitrate}\" ")
                append("width=\"${track.width}\" height=\"${track.height}\" ")
                if (track.frameRate > 0) append("frameRate=\"${track.frameRate}\" ")
                append("codecs=\"${track.codecs}\">")
                appendSegments(track.url, requireNotNull(track.ranges))
                append("</Representation>")
            }
            append("</AdaptationSet>")
        }
        append("<AdaptationSet id=\"${groups.size}\" mimeType=\"audio/mp4\" contentType=\"audio\">")
        append("<Representation id=\"a0\" bandwidth=\"${audio.bitrate * 1_000}\" ")
        append("codecs=\"${audio.codecs}\">")
        appendSegments(audio.url, requireNotNull(audio.ranges))
        append("</Representation></AdaptationSet></Period></MPD>")
    }
    return LocalDash(tracks.first().url, manifest, requiredHeight?.takeIf { tracks.size == 1 })
}

private val VIDEO_CODEC = Regex("(?:avc[13]\\.[0-9a-fA-F]{6}|(?:av01|hev1|hvc1|vp09)\\.[A-Za-z0-9.]{1,60}|vp9)")
private val AAC_CODEC = Regex("mp4a\\.40\\.[0-9]{1,2}")

private fun Mp4Ranges?.isValid(): Boolean =
    this != null && initStart >= 0 && initEnd > initStart && indexStart > initEnd &&
        indexEnd > indexStart

private fun String.isHttps(): Boolean = runCatching {
    val uri = URI(this)
    uri.scheme == "https" && !uri.host.isNullOrBlank() && uri.userInfo == null
}.getOrDefault(false)

private fun StringBuilder.appendSegments(url: String, ranges: Mp4Ranges) {
    val escaped = url.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    append("<BaseURL>$escaped</BaseURL>")
    append("<SegmentBase indexRange=\"${ranges.indexStart}-${ranges.indexEnd}\">")
    append("<Initialization range=\"${ranges.initStart}-${ranges.initEnd}\"/></SegmentBase>")
}
