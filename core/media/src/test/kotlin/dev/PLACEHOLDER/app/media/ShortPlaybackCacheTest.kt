package dev.PLACEHOLDER.app.media

import dev.PLACEHOLDER.app.media.cache.shortCacheKeyRetained
import dev.PLACEHOLDER.app.media.cache.shortStartupRanges
import dev.PLACEHOLDER.app.model.AudioTrack
import dev.PLACEHOLDER.app.model.PlaybackPlan
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.model.VideoTrack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ShortPlaybackCacheTest {
    @Test fun windowRetainsCurrentAndUpcomingVideoAndAudioButDeletesThePreviousClip() {
        val owners = mapOf("old" to setOf("old-video", "old-audio"), "now" to setOf("now-video"), "next" to setOf("next-video", "next-audio"))
        val kept = setOf("now", "next")
        assertTrue(shortCacheKeyRetained("now-video", kept, owners))
        assertTrue(shortCacheKeyRetained("next-audio", kept, owners))
        org.junit.Assert.assertFalse(shortCacheKeyRetained("old-audio", kept, owners))
        org.junit.Assert.assertFalse(shortCacheKeyRetained("unknown", kept, owners))
    }
    @Test fun fullPreparationUsesBoundedVideoAndAudioRangesInsteadOfJustTheOpening() {
        val video = VideoItem("id", "Title", "Channel", "https://example.test/watch")
        val plan = PlaybackPlan(video, listOf(VideoTrack("https://example.test/video", "video/mp4", 480, true)),
            listOf(AudioTrack("https://example.test/audio", "audio/mp4", 128)))
        assertEquals(listOf("https://example.test/video" to 12L * 1024 * 1024, "https://example.test/audio" to 2L * 1024 * 1024),
            shortStartupRanges(plan, full = true))
        val limited = shortStartupRanges(plan, full = true, budgetBytes = 512 * 1024)
        assertTrue(limited.sumOf { it.second } <= 512 * 1024)
        assertTrue(limited.all { it.second > 0 })
    }

    @Test fun cachesTheSameSmallProgressiveTrackUsedByShorts() {
        val video = VideoItem("id", "Title", "Channel", "https://example.test/watch")
        val low = VideoTrack("https://example.test/480", "video/mp4", 480, true)
        val high = low.copy(url = "https://example.test/1080", height = 1080)
        val audio = AudioTrack("https://example.test/audio", "audio/mp4", 128)
        val plan = PlaybackPlan(video, listOf(high, low), listOf(audio))
        assertEquals(listOf(low.url to 786_432L, audio.url to 131_072L), shortStartupRanges(plan))
        assertTrue(shortStartupRanges(plan.copy(isLive = true)).isEmpty())
        val manifestOnly = plan.copy(videoTracks = emptyList(), hlsUrl = "https://example.test/live")
        assertTrue(shortStartupRanges(manifestOnly).isEmpty())
    }

    @Test fun usesOneCombinedStreamUnlessASeparateAudioLanguageIsRequested() {
        val video = VideoItem("id", "Title", "Channel", "https://example.test/watch")
        val split = VideoTrack("https://example.test/split", "video/mp4", 480, true, "avc1")
        val combined = split.copy(url = "https://example.test/combined", videoOnly = false, height = 360)
        val english = AudioTrack("https://example.test/en", "audio/mp4", 192, "en")
        val turkish = AudioTrack("https://example.test/tr", "audio/mp4", 128, "tr")
        val plan = PlaybackPlan(video, listOf(split, combined), listOf(english, turkish))
        assertEquals(listOf(combined.url to 786_432L), shortStartupRanges(plan))
        assertEquals(listOf(split.url to 786_432L, turkish.url to 131_072L), shortStartupRanges(plan, "tr"))
    }
}
