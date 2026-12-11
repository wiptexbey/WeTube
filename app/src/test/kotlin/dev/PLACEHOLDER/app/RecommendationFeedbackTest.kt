package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.model.recommendationChannelKey
import dev.PLACEHOLDER.app.model.recommendationVideoKey
import dev.PLACEHOLDER.app.model.visibleRecommendations
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RecommendationFeedbackTest {
    @Test fun hidingOneVideoPreservesOtherVideosFromItsChannel() {
        val first = item("1", "https://www.youtube.com/channel/UCa")
        val second = first.copy(id = "2")
        val hidden = setOf(first.recommendationVideoKey)

        assertEquals(listOf(second), listOf(first, second).visibleRecommendations(hidden))
        assertEquals(listOf(first, second), listOf(first, second).visibleRecommendations(hidden - first.recommendationVideoKey))
    }

    @Test fun channelFiltersUrlVariantsWithoutHidingChannelsWithTheSameName() {
        val first = item("1", "https://www.youtube.com/@Creator")
        val sameChannel = item("2", "https://m.youtube.com/@creator/shorts?view=0")
        val otherChannel = item("3", "https://www.youtube.com/@other")
        val unknown = item("4", null)
        val external = item("5", "https://www.youtube.com.example.org/@creator")
        val hidden = setOf(requireNotNull(first.recommendationChannelKey))

        assertEquals(listOf(otherChannel, unknown, external),
            listOf(first, sameChannel, otherChannel, unknown, external).visibleRecommendations(hidden))
        assertNull(unknown.recommendationChannelKey)
        assertNull(external.recommendationChannelKey)
    }

    private fun item(id: String, channelUrl: String?) =
        VideoItem(id, "Video $id", "Creator", "https://example.test/$id", channelUrl = channelUrl)
}
