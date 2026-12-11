package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.VideoItem
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class SubscriptionFeedTest {
    @Test fun avatarUsesRequestedChannelEvenWhenSourceReturnsADifferentAddress() {
        val requested = "https://www.youtube.com/channel/UCexample"
        val item = VideoItem("id", "title", "name", "https://example.test/video",
            channelUrl = "https://www.youtube.com/@alias", channelAvatarUrl = "https://example.test/avatar")
        val avatars = updateSubscriptionAvatars(emptyMap(), requested, listOf(item))
        assertEquals("https://example.test/avatar", avatars[requested])
        assertEquals(avatars, updateSubscriptionAvatars(avatars, requested, emptyList()))
    }

    private fun video(id: String, channel: String, date: Long) = VideoItem(id, id, channel, "https://example.test/$id", channelUrl = channel, publishedAtMs = date)
    @Test fun laterNewerVideosAppendWithoutMovingOrReplacingVisibleCards() {
        val shown = listOf(video("shown", "a", 1), video("second", "b", 2))
        val next = appendSubscriptionVideos(shown, listOf(video("newer", "c", 100), video("shown", "a", 200)))
        assertEquals(listOf("shown", "second", "newer"), next.map { it.id })
        assertEquals(shown, next.take(2))
        assertEquals(next, appendSubscriptionVideos(next, next.reversed()))
    }
    @Test fun cachedChannelsStayVisibleUntilReplacedAndRemovedChannelsDisappear() {
        val old = listOf(video("old", "a", 1), video("keep", "b", 2), video("removed", "c", 3))
        assertEquals(listOf("new", "keep"), subscriptionFeedVideos(listOf("a", "b"), mapOf("a" to listOf(video("new", "a", 4))), old).map { it.id })
        assertEquals(listOf("keep"), subscriptionFeedVideos(listOf("a", "b"), mapOf("a" to emptyList()), old).map { it.id })
    }
    @Test fun completedRefreshPromotesTheNewestVideoEvenWhenItsChannelFinishesLast() {
        val old = listOf(video("old-a", "a", 1), video("old-b", "b", 2))
        val pages = linkedMapOf("a" to listOf(video("new-a", "a", 20)), "b" to listOf(video("new-b", "b", 100)))
        assertEquals(listOf("new-b", "new-a"), subscriptionFeedVideos(listOf("a", "b"), pages, old).map { it.id })
    }
    @Test fun firstChannelAppearsWithoutWaitingForSlowChannelAndFailuresDoNotStopOthers() = runBlocking {
        val slow = CompletableDeferred<Unit>()
        val first = CompletableDeferred<Unit>()
        val published = mutableListOf<String>()
        val job = launch {
            loadSubscriptionPages(listOf("fast", "slow", "broken"), { channel ->
                if (channel == "slow") slow.await()
                if (channel == "broken") error("network")
                listOf(video(channel, channel, 1))
            }) { channel, _ -> published += channel; if (channel == "fast") first.complete(Unit) }
        }
        withTimeout(2_000) { first.await() }
        assertEquals(listOf("fast"), published)
        assertTrue(job.isActive)
        slow.complete(Unit); job.join()
        assertEquals(listOf("fast", "slow"), published)
    }
    @Test fun requestsAreBoundedAndCancellationStopsPublishing() = runBlocking {
        val release = CompletableDeferred<Unit>()
        var active = 0
        var maximum = 0
        val four = CompletableDeferred<Unit>()
        val job = launch {
            loadSubscriptionPages((1..20).map { "$it" }, {
                active++; maximum = maxOf(maximum, active)
                if (active == 4) four.complete(Unit)
                try { release.await(); emptyList() } finally { active-- }
            }) { _, _ -> fail("Cancelled requests must not publish") }
        }
        withTimeout(2_000) { four.await() }
        assertEquals(4, maximum)
        job.cancelAndJoin()
        assertEquals(0, active)
    }
    @Test fun freshUploadsAreInterleavedAcrossChannelsAndIdsAppearOnlyOnce() {
        val pages = mapOf("a" to (1..20).map { video("a$it", "a", (100-it).toLong()) },
            "b" to (1..20).map { video("b$it", "b", (50-it).toLong()) })
        val feed = subscriptionFeedVideos(listOf("a", "b"), pages, emptyList())
        assertEquals(40, feed.size)
        assertEquals(listOf("a1", "b1", "a2", "b2"), feed.take(4).map { it.id })
        assertTrue(feed.zipWithNext().all { (a, b) -> a.channelUrl != b.channelUrl })
        assertEquals(feed.size, feed.distinctBy { it.id }.size)
    }
    @Test fun unevenChannelPagesNeverProduceRepeatedCreatorTails() {
        val result = subscriptionFeedVideos(listOf("a","b"), mapOf("a" to (0..19).map { video("a$it", "a", 50L-it) },
            "b" to listOf(video("b", "b", 10))), emptyList())
        assertTrue(result.zipWithNext().all { (a,b) -> a.channelUrl != b.channelUrl })
        assertEquals(3, result.size)
    }
}
