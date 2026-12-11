package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.VideoItem
import kotlinx.serialization.encodeToString
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.json.Json
import org.junit.Assert.*
import org.junit.Test

class ConfirmedLikesTest {
    private val video = VideoItem("abcdefghijk", "Liked", "Channel", "https://example.org/video")
    @Test fun freshLikeSurvivesAStaleServerResponseAndCacheRoundTrip() {
        val local = AccountCollection(videos = listOf(video), localRatings = mapOf(video.id to true))
        val restored = Json.decodeFromString<AccountCollection>(Json.encodeToString(local))
        val merged = mergeConfirmedLikes(AccountCollection(loaded = true), restored)
        assertEquals(listOf(video), merged.videos)
        assertEquals(true, merged.localRatings[video.id])
    }
    @Test fun acknowledgedLikeReleasesOverrideForFutureRemoteChanges() {
        val local = AccountCollection(videos = listOf(video), localRatings = mapOf(video.id to true))
        val merged = mergeConfirmedLikes(AccountCollection(videos = listOf(video), loaded = true), local)
        assertEquals(listOf(video), merged.videos)
        assertTrue(merged.localRatings.isEmpty())
        assertTrue(mergeConfirmedLikes(AccountCollection(loaded = true), merged).videos.isEmpty())
    }
    @Test fun appendingPagesDoesNotMistakeTheLocalCopyForAServerAcknowledgement() {
        val local = AccountCollection(videos = listOf(video), localRatings = mapOf(video.id to true))
        val combined = AccountCollection(videos = listOf(video), loaded = true)
        assertEquals(true, mergeConfirmedLikes(combined, local, emptyList(), more = true).localRatings[video.id])
        val removed = AccountCollection(localRatings = mapOf(video.id to false))
        assertEquals(false, mergeConfirmedLikes(AccountCollection(loaded = true), removed, emptyList(), more = true).localRatings[video.id])
    }
    @Test fun unlikeDoesNotReappearFromStalePagesAndWaitsForCompleteAcknowledgement() {
        val local = AccountCollection(localRatings = mapOf(video.id to false))
        val stale = mergeConfirmedLikes(AccountCollection(videos = listOf(video), token = "next"), local)
        assertTrue(stale.videos.isEmpty())
        assertEquals(false, stale.localRatings[video.id])
        assertTrue(mergeConfirmedLikes(AccountCollection(loaded = true), stale).localRatings.isEmpty())
    }
}
