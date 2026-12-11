package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.data.repository.*
import dev.PLACEHOLDER.app.database.FollowRecord
import org.junit.Assert.*
import org.junit.Test

class WatchAnalysisTest {
    @Test fun lifetimeSummaryIncludesEarlierLocalEstimatesWithoutLosingMeasuredTime() {
        val actual = addWatchSample(WatchAnalytics(), VideoItem("a", "A", "One", "https://example.test/a"), 2000)
            .copy(earlierChannels = listOf(WatchChannelStats("one", "One", millis=3000)), earlierCategories=mapOf(10 to 3000L), recordedVideoCount=2)
        val result = lifetimeWatchAnalytics(actual)
        assertEquals(5000L, result.channels.single().millis)
        assertEquals(2L, result.recordedVideoCount)
        assertEquals(2000L, actual.channels.single().millis)
    }
    @Test fun subscriptionSearchMatchesEveryWordAsYouType() {
        val channels = listOf(FollowRecord("one", "Mr Beast"), FollowRecord("two", "Other"))
        assertEquals(listOf(channels.first()), filterSubscriptionChannels(channels, "mr"))
        assertEquals(listOf(channels.first()), filterSubscriptionChannels(channels, "mrbeast"))
        assertEquals(listOf(channels.first()), filterSubscriptionChannels(channels, "beast MR"))
        assertTrue(filterSubscriptionChannels(channels, "missing").isEmpty())
        assertEquals(channels, filterSubscriptionChannels(channels, ""))
    }
}
