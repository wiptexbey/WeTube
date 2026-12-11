package dev.PLACEHOLDER.app.media

import dev.PLACEHOLDER.app.model.VideoItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PlaybackPolicyTest {
    @Test fun sponsorSeekUsesOnlyNearbyFollowingKeyframes() {
        val target = 20_000_000L
        assertEquals(target + 300_000,
            sponsorSeekParameters.resolveSeekPositionUs(target, target - 200_000, target + 300_000))
        assertEquals(target,
            sponsorSeekParameters.resolveSeekPositionUs(target, target - 200_000, target + 600_000))
        assertEquals(target,
            sponsorSeekParameters.resolveSeekPositionUs(target, target - 400_000, target - 200_000))
        assertEquals(target + 500_000,
            sponsorSeekParameters.resolveSeekPositionUs(target, target - 200_000, target + 500_000))
    }
    @Test fun automaticCaptionsResolveForEachVideoWithoutChangingOffOrManualChoice() {
        fun track(language: String) = dev.PLACEHOLDER.app.model.SubtitleTrack("https://test/$language", "text/vtt", language, language)
        val tracks = listOf(track("en"), track("tr"))
        assertEquals("tr", resolvedCaption(tracks, "auto", "tr-TR"))
        assertEquals("en", resolvedCaption(listOf(track("en")), "auto", "tr-TR"))
        assertEquals("en", resolvedCaption(tracks, "en", "tr-TR"))
        assertNull(resolvedCaption(tracks, null, "tr-TR"))
        assertNull(resolvedCaption(emptyList(), "auto", "tr-TR"))
    }

    @Test fun completedWatchLaterCleanupRespectsPrivateAndNonVideoPlayback() {
        org.junit.Assert.assertTrue(shouldCleanCompletedWatchLater(false, false, false))
        org.junit.Assert.assertFalse(shouldCleanCompletedWatchLater(false, false, true))
        org.junit.Assert.assertFalse(shouldCleanCompletedWatchLater(true, false, false))
        org.junit.Assert.assertFalse(shouldCleanCompletedWatchLater(false, true, false))
    }

    @Test fun explicitPlaylistAdvancesInOrderWithoutRecommendationAutoplay() {
        assertEquals(1, nextQueueIndex(3, 0, PlaybackRepeat.OFF, true, false, playlist = true))
        assertEquals(2, nextQueueIndex(3, 1, PlaybackRepeat.OFF, true, false, playlist = true))
        assertNull(nextQueueIndex(3, 2, PlaybackRepeat.OFF, true, false, playlist = true))
        assertNull(nextQueueIndex(3, 0, PlaybackRepeat.OFF, true, false))
    }
    @Test fun captionToggleUsesSavedLanguageThenDeviceThenAvailableFallback() {
        fun track(language: String) = dev.PLACEHOLDER.app.model.SubtitleTrack("https://test/$language", "text/vtt", language, language)
        val tracks = listOf(track("en"), track("tr"))
        assertEquals("tr", preferredCaption(tracks, null, "tr-TR"))
        assertEquals("en", preferredCaption(tracks, "en", "tr-TR"))
        assertEquals("tr", preferredCaption(tracks, "de", "tr-TR"))
        assertNull(preferredCaption(emptyList(), "tr", "tr-TR"))
    }

    @Test fun musicContinuesWithoutChangingNormalVideoAutoplayAndUsesOnlyAudio() {
        org.junit.Assert.assertFalse(queueAutoplay(false, false))
        org.junit.Assert.assertTrue(queueAutoplay(false, true))
        org.junit.Assert.assertTrue(audioOnlyPlayback(true, false, false, true, false))
        org.junit.Assert.assertFalse(audioOnlyPlayback(false, false, true, true, false))
        org.junit.Assert.assertTrue(audioOnlyPlayback(false, true, true, true, false))
        org.junit.Assert.assertFalse(audioOnlyPlayback(true, false, true, false, false))
        org.junit.Assert.assertTrue(audioOnlyPlayback(true, false, true, false, true))
        org.junit.Assert.assertTrue(PlaybackQueueState(music = true).copy(currentIndex = 1).music)
    }
    @Test fun manualNextDoesNotDependOnAutoplayOrReachingTheEnd() {
        org.junit.Assert.assertTrue(canContinueRelatedPlayback(false, false, PlaybackRepeat.OFF, false, false))
        org.junit.Assert.assertFalse(canContinueRelatedPlayback(true, false, PlaybackRepeat.OFF, true, true))
        org.junit.Assert.assertFalse(canContinueRelatedPlayback(true, true, PlaybackRepeat.ONE, true, true))
        org.junit.Assert.assertFalse(canContinueRelatedPlayback(true, true, PlaybackRepeat.OFF, true, false))
        org.junit.Assert.assertTrue(canContinueRelatedPlayback(true, true, PlaybackRepeat.OFF, true, true))
    }
    @Test fun explicitTrackChangesStartAtZeroAndOnlyResumeUsesSavedPosition() {
        assertEquals(0L, queueTrackPosition(0, 90_000, 80_000))
        assertEquals(80_000L, queueTrackPosition(null, 90_000, 80_000))
        assertEquals(90_000L, queueTrackPosition(null, 90_000, null))
        assertEquals(0L, queueTrackPosition(-1, 90_000, null))
    }
    @Test fun sponsorSegmentsRefreshWhenTheSourceListChanges() {
        val policy = SponsorSkipPolicy()
        assertNull(policy.skipAt(2_000, emptyList()))
        val segment = SponsorSegment(1_000, 3_000)
        val updated = listOf(segment)
        assertEquals(segment, policy.skipAt(2_000, updated))
        assertNull(policy.skipAt(2_000, updated))
    }
    @Test fun `related autoplay skips queued hidden live and short videos`() {
        fun video(id: String, channel: String? = null) =
            VideoItem(id, id, "Creator", "https://example.test/$id", channelUrl = channel)
        val watched = video("previous")
        val hiddenVideo = video("hidden")
        val hiddenChannelVideo = video("another", "https://www.youtube.com/@hidden")
        val eligible = video("next")
        val related = listOf(watched, hiddenVideo, hiddenChannelVideo,
            video("short").copy(isShort = true), video("live").copy(isLive = true), eligible)
        val hidden = setOf("video:hidden", "channel:@hidden")

        assertEquals(eligible, nextRelatedVideo(related, listOf(watched), hidden))
        assertNull(nextRelatedVideo(related, listOf(watched, eligible), hidden))
    }
    @Test fun `moving entries keeps current video selected`() {
        val queue = QueueOrder(listOf("a", "b", "c"), 1).move(0, 2)
        assertEquals(listOf("b", "c", "a"), queue.ids)
        assertEquals(0, queue.currentIndex)
    }

    @Test fun `removing before current preserves identity and removing final selects previous`() {
        assertEquals(
            QueueOrder(listOf("b", "c"), 1),
            QueueOrder(listOf("a", "b", "c"), 2).remove(0),
        )
        assertEquals(QueueOrder(listOf("a"), 0), QueueOrder(listOf("a", "b"), 1).remove(1))
        assertEquals(QueueOrder(emptyList(), -1), QueueOrder(listOf("a"), 0).remove(0))
    }

    @Test fun `autoplay off stops at ended item but manual next remains available`() {
        assertEquals(
            null,
            nextQueueIndex(3, 0, PlaybackRepeat.OFF, automatic = true, autoplay = false),
        )
        assertEquals(
            1,
            nextQueueIndex(3, 0, PlaybackRepeat.OFF, automatic = false, autoplay = false),
        )
        assertEquals(
            0,
            nextQueueIndex(3, 2, PlaybackRepeat.ALL, automatic = true, autoplay = false),
        )
        assertEquals(
            1,
            nextQueueIndex(3, 1, PlaybackRepeat.ONE, automatic = true, autoplay = false),
        )
    }

    @Test fun `sponsor ranges merge and undo never enters seek loop`() {
        val policy = SponsorSkipPolicy()
        val segments = listOf(SponsorSegment(10_000, 20_000), SponsorSegment(19_000, 25_000))
        assertEquals(SponsorSegment(10_000, 25_000), policy.skipAt(12_000, segments))
        assertEquals(null, policy.skipAt(20_000, segments))
        assertEquals(12_000L, policy.undo())
        assertEquals(null, policy.skipAt(12_000, segments))
        assertEquals(null, policy.skipAt(23_000, segments))
    }

    @Test fun `invalid tiny and noncontaining sponsor segments never seek`() {
        val policy = SponsorSkipPolicy()
        assertNull(policy.skipAt(500, listOf(SponsorSegment(1_000, 0), SponsorSegment(400, 500))))
        assertNull(policy.skipAt(25_000, listOf(SponsorSegment(10_000, 20_000))))
    }

    @Test fun `hash prefix is exactly first four lowercase SHA256 characters`() {
        assertEquals("ba78", sponsorHashPrefix("abc"))
        assertEquals(4, sponsorHashPrefix("dQw4w9WgXcQ").length)
    }
}
