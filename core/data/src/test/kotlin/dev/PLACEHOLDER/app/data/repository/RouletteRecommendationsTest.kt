package dev.PLACEHOLDER.app.data.repository

import dev.PLACEHOLDER.app.model.*
import org.junit.Assert.*
import org.junit.Test

class RouletteRecommendationsTest {
    private fun video(id: String, channel: String, views: Long) = VideoItem(id, "Science discoveries $id", channel,
        "https://example.test/$id", viewCount = views, channelUrl = "https://www.youtube.com/channel/$channel")
    @Test fun onlySubscribedUnwatchedVideosEnterThePool() {
        val subscriptions = setOf("https://www.youtube.com/channel/one", "https://www.youtube.com/channel/two")
        val watched = video("watched", "one", 100000)
        val items = listOf(watched, video("popular", "one", 90000), video("other", "two", 100),
            video("foreign", "three", 999999), video("seen", "two", 600))
        val result = subscribedRouletteVideos(items, subscriptions, RecommendationProfile(history = listOf(watched)), setOf("seen"), 0)
        assertEquals(setOf("popular", "other"), result.map { it.id }.toSet())
        assertTrue(result.zipWithNext().all { (a,b) -> videoCreatorKey(a) != videoCreatorKey(b) })
        assertTrue(subscribedRouletteVideos(items, emptySet(), RecommendationProfile(), emptySet(), 0).isEmpty())
    }
    @Test fun channelBatchesRotateInsteadOfRequestingEverySubscriptionTogether() {
        val urls = (0..14).map { "https://www.youtube.com/channel/$it" }
        val first = rouletteSubscriptionChannels(urls, RecommendationProfile(), 0)
        val next = rouletteSubscriptionChannels(urls, RecommendationProfile(), 1)
        assertEquals(6, first.size)
        assertEquals(6, next.size)
        assertTrue(first.intersect(next.toSet()).isEmpty())
    }
    @Test fun oneSubscriptionStillHasEnoughDifferentVideosToSpin() {
        val url = "https://www.youtube.com/channel/one"
        val result = subscribedRouletteVideos((1..12).map { video("v$it", "one", it * 100L) }, setOf(url),
            RecommendationProfile(), emptySet(), 0)
        assertTrue(result.size >= 2)
        assertTrue(result.all { it.channelUrl == url })
        assertEquals(result.size, result.map { it.id }.distinct().size)
    }
    @Test fun musicSubscriptionsDoNotDisplaceVideoPreferences() {
        val music = "https://www.youtube.com/channel/music"
        val science = "https://www.youtube.com/channel/science"
        val profile = RecommendationProfile(liked = listOf(video("song", "music", 100).copy(isMusic = true)),
            followedChannels = mapOf(music to "music", science to "science"))
        assertEquals(listOf(science), rouletteSubscriptionChannels(listOf(music, science), profile, 0))
    }
}
