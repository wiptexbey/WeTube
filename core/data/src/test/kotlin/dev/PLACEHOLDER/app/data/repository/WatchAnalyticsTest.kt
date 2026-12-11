package dev.PLACEHOLDER.app.data.repository

import dev.PLACEHOLDER.app.model.VideoItem
import org.junit.Assert.*
import org.junit.Test

class WatchAnalyticsTest {
    @Test fun savedAnalysisCanBeReadBackWithoutLosingTotals() {
        val video = VideoItem("a", "A", "Channel", "https://example.test/a", contentCategoryId = 20)
        val stats = addWatchSample(WatchAnalytics(), video, 123_000)
        val saved = kotlinx.serialization.json.Json.encodeToString(WatchAnalytics.serializer(), stats)
        assertEquals(stats, kotlinx.serialization.json.Json.decodeFromString(WatchAnalytics.serializer(), saved))
    }
    @Test fun repeatsAccumulateActualTimeInsteadOfVideoPositions() {
        val video = VideoItem("a", "A", "Channel", "https://example.test/a", contentCategoryId = 20)
        val first = addWatchSample(WatchAnalytics(), video, 5_000)
        val repeated = addWatchSample(first, video, 5_000)
        assertEquals(10_000L, repeated.channels.single().millis)
        assertEquals(10_000L, repeated.categories[20])
        assertEquals(listOf("a"), repeated.sampledVideos)
        assertEquals(repeated, addWatchSample(repeated, video, 0))
    }
    @Test fun lifetimeCountDoesNotUseTheBoundedRecentWindow() {
        var result = WatchAnalytics()
        for (i in 0..1001) result = addWatchSample(result, VideoItem("$i", "A", "Channel", "https://example.test/$i"), 1000)
        assertEquals(1000, result.sampledVideos.size)
        assertEquals(1002L, result.recordedVideoCount)
        result = addWatchSample(result, VideoItem("0", "A", "Channel", "https://example.test/0"), 1000, firstVisit=false)
        assertEquals(1002L, result.recordedVideoCount)
        assertEquals(1_003_000L, result.channels.single().millis)
    }
    @Test fun legacyJsonRestoresCountsAndRealMeasuredTime() {
        val source = """{"channels":[{"key":"one","name":"One","millis":5000}],"sampledVideos":["a","b"]}"""
        val restored = kotlinx.serialization.json.Json.decodeFromString<WatchAnalytics>(source)
        assertEquals(5000L, restored.channels.single().millis)
        assertEquals(2L, restored.recordedVideoCount)
        assertTrue(restored.earlierChannels.isEmpty())
    }
    @Test fun earlierHistoryNeedsLocalProgressAndCannotDuplicateMeasuredVideos() {
        val a = VideoItem("a", "A", "One", "https://example.test/a", durationSeconds=10)
        val b = a.copy(id="b")
        val samples = earlierWatchSamples(listOf(a,a,b,a.copy(id="no-local-playback")), mapOf("a" to 99000L,"b" to 4000L), setOf("b"))
        assertEquals(listOf(a to 10000L), samples)
    }

}
