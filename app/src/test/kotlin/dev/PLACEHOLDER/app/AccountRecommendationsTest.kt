package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.VideoItem
import org.junit.Assert.*
import org.junit.Test

class AccountRecommendationsTest {
    @Test fun onlineHistoryLikesSavesAndSubscriptionsReachTheSharedEngine() {
        val video = VideoItem("a", "A", "Creator", "https://example.test/a")
        val state = LinkedAccountState(title = "User", nativeSession = true, history = listOf(video),
            subscriptions = mapOf("UCtest" to "Creator"),
            collections = mapOf("LL" to AccountCollection(videos = listOf(video)), "WL" to AccountCollection(videos = listOf(video))))
        val profile = state.recommendationProfile()
        assertEquals(video, profile.history.single())
        assertEquals(video, profile.liked.single())
        assertEquals(video, profile.saved.single())
        assertEquals("Creator", profile.followedChannels["https://www.youtube.com/channel/UCtest"])
        assertTrue(state.copy(title = null).recommendationProfile().followed.isEmpty())
        assertTrue(state.copy(gmsConsentRequired = true).recommendationProfile().history.isEmpty())
    }
}
