package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.PlaybackPlan
import dev.PLACEHOLDER.app.model.VideoItem
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

class RecentShortPlansTest {
    @Test fun reusesRecentlyVisitedSourcesClearsStaleSourcesAndCapsMemory() {
        var now = 10L
        val cache = RecentShortPlans { now }
        val first = plan("first")
        cache.put("first", first)
        cache.put("second", plan("second"))
        cache.put("third", plan("third"))
        assertSame(first, cache["first"])
        cache.put("fourth", plan("fourth"))
        cache.put("fifth", plan("fifth"))
        assertNull(cache["second"])
        assertSame(first, cache["first"])
        now += 10 * 60_000L
        assertNull(cache["first"])
    }

    private fun plan(id: String) = PlaybackPlan(
        VideoItem(id, id, "Channel", "https://example.test/$id"), emptyList(), emptyList(),
    )
}
