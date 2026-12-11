package dev.PLACEHOLDER.app.media

import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.model.visibleRecommendations
import java.io.File
import java.security.MessageDigest

enum class PlaybackRepeat { OFF, ONE, ALL }

data class QueueOrder(val ids: List<String>, val currentIndex: Int) {
    fun move(from: Int, to: Int): QueueOrder {
        if (from !in ids.indices || to !in ids.indices || from == to) return this
        val selected = ids.getOrNull(currentIndex)
        val moved = ids.toMutableList().apply { add(to, removeAt(from)) }
        return QueueOrder(moved, selected?.let(moved::indexOf) ?: -1)
    }

    fun remove(index: Int): QueueOrder {
        if (index !in ids.indices) return this
        val selected = ids.getOrNull(currentIndex)
        val remaining = ids.toMutableList().apply { removeAt(index) }
        val next = when {
            remaining.isEmpty() -> -1
            index == currentIndex -> index.coerceAtMost(remaining.lastIndex)
            else -> selected?.let(remaining::indexOf) ?: 0
        }
        return QueueOrder(remaining, next)
    }
}

internal fun nextQueueIndex(
    size: Int,
    current: Int,
    repeat: PlaybackRepeat,
    automatic: Boolean,
    autoplay: Boolean,
    playlist: Boolean = false,
): Int? = when {
    size <= 0 -> null
    automatic && repeat == PlaybackRepeat.ONE -> current.coerceIn(0, size - 1)
    automatic && !autoplay && !playlist && repeat == PlaybackRepeat.OFF -> null
    current + 1 < size -> current + 1
    repeat == PlaybackRepeat.ALL -> 0
    else -> null
}

internal fun nextRelatedVideo(
    related: List<VideoItem>,
    queued: List<VideoItem>,
    hidden: Set<String>,
): VideoItem? {
    val queuedIds = queued.mapTo(HashSet()) { it.id }
    return related.visibleRecommendations(hidden).firstOrNull { video ->
        video.id !in queuedIds && !video.isShort && !video.isLive
    }
}

data class SponsorSegment(val startMs: Long, val endMs: Long)

// Never seek back into the sponsor; use a nearby following keyframe when available.
internal val sponsorSeekParameters = androidx.media3.exoplayer.SeekParameters(0, 500_000)

internal class SponsorSkipPolicy {
    private val skipped = mutableSetOf<SponsorSegment>()
    private var last: Pair<SponsorSegment, Long>? = null
    private var source: List<SponsorSegment>? = null
    private var merged = emptyList<SponsorSegment>()

    fun skipAt(positionMs: Long, segments: List<SponsorSegment>): SponsorSegment? {
        if (segments !== source) {
            merged = mergeSegments(segments)
            source = segments
        }
        val segment = merged.firstOrNull {
            positionMs >= it.startMs && positionMs < it.endMs && it !in skipped
        } ?: return null
        skipped.add(segment)
        last = segment to positionMs
        return segment
    }

    private fun mergeSegments(segments: List<SponsorSegment>): List<SponsorSegment> {
        val merged = mutableListOf<SponsorSegment>()
        segments.filter {
            it.startMs >= 0 && it.endMs - it.startMs >= 250
        }.sortedBy { it.startMs }.forEach { segment ->
            val previous = merged.lastOrNull()
            if (previous != null && segment.startMs <= previous.endMs) {
                merged[merged.lastIndex] =
                    previous.copy(endMs = maxOf(previous.endMs, segment.endMs))
            } else {
                merged.add(segment)
            }
        }
        return merged
    }

    fun undo(): Long? = last?.second.also { last = null }
}

internal fun sponsorHashPrefix(videoId: String): String = MessageDigest.getInstance("SHA-256")
    .digest(videoId.toByteArray(Charsets.UTF_8)).take(2).joinToString("") {
        "%02x".format(it.toInt() and 0xff)
    }

internal object OfflineFiles {
    fun resolve(downloadDirectory: File, path: String): File? = runCatching {
        val root = downloadDirectory.canonicalFile
        File(path).canonicalFile.takeIf {
            it.isFile && it.canRead() && it.length() > 0 &&
                it.extension.lowercase() in setOf("mp4", "mp3") &&
                it.toPath().startsWith(root.toPath()) && it != root
        }
    }.getOrNull()
}

internal fun validSeekSeconds(value: Int): Int = if (value in listOf(5, 10, 15, 30)) value else 10
internal fun validPlaybackSpeed(value: Float): Float = if (value.isFinite()) value.coerceIn(0.5f, 3f) else 1f

internal val playerShortcutChoices = listOf("captions", "sleep", "quality", "speed", "queue")
internal fun validPlayerShortcuts(value: Set<String>): Set<String> = value.intersect(playerShortcutChoices.toSet())

internal enum class PlaybackEndAction { STOP, SHORT, NEXT }
internal fun playbackEndAction(sleep: Boolean, short: Boolean): PlaybackEndAction = when {
    sleep -> PlaybackEndAction.STOP
    short -> PlaybackEndAction.SHORT
    else -> PlaybackEndAction.NEXT
}

internal fun queueTrackPosition(requested: Long?, saved: Long, restored: Long?): Long =
    (requested ?: restored ?: saved).coerceAtLeast(0)

internal fun canContinueRelatedPlayback(automatic: Boolean, autoplay: Boolean, repeat: PlaybackRepeat,
    playWhenReady: Boolean, ended: Boolean): Boolean =
    !automatic || (autoplay && repeat == PlaybackRepeat.OFF && playWhenReady && ended)

internal fun queueAutoplay(autoplay: Boolean, music: Boolean): Boolean = autoplay || music
internal fun audioOnlyPlayback(music: Boolean, background: Boolean, backgroundEnabled: Boolean,
    hasAudio: Boolean, offlineAudio: Boolean): Boolean = offlineAudio || (hasAudio && (music || background && backgroundEnabled))

internal fun preferredCaption(tracks: List<dev.PLACEHOLDER.app.model.SubtitleTrack>, preferred: String?, device: String): String? {
    for (language in listOfNotNull(preferred, device)) {
        tracks.firstOrNull { it.language.equals(language, true) }?.let { return it.language }
        tracks.firstOrNull { it.language.substringBefore('-').equals(language.substringBefore('-'), true) }?.let { return it.language }
    }
    return tracks.firstOrNull { !it.autoGenerated }?.language ?: tracks.firstOrNull()?.language
}

internal fun shouldCleanCompletedWatchLater(live: Boolean, shorts: Boolean, incognito: Boolean): Boolean =
    !live && !shorts && !incognito

internal fun shouldWarmNextMedia(music: Boolean, playlist: Boolean, autoplay: Boolean, shuffle: Boolean,
    shorts: Boolean, live: Boolean, offline: Boolean): Boolean =
    !shuffle && !shorts && !live && !offline && (music || playlist || autoplay)

internal fun resolvedCaption(tracks: List<dev.PLACEHOLDER.app.model.SubtitleTrack>, choice: String?, device: String): String? =
    if (choice == "auto") preferredCaption(tracks, null, device) else choice
