package dev.PLACEHOLDER.app.data.repository

import dev.PLACEHOLDER.app.model.VideoItem
import org.junit.Assert.*
import org.junit.Test

class RouletteDiscoveryTest {
    private fun video(id: String, title: String) = VideoItem(id, title, "Creator", "https://www.youtube.com/watch?v=$id")
    @Test fun savedListsAndSongsDoNotBecomeDiscoverySeeds() {
        val tech = video("abcdefghijk", "Kotlin coroutines programming")
        val song = video("12345678901", "SavedArtist Song").copy(isSong = true)
        val saved = video("zyxwvutsrqp", "SavedOnlyZebraTopic")
        val profile = RecommendationProfile(history = listOf(tech, song), liked = listOf(song), saved = listOf(saved, song))
        val clean = rouletteDiscoveryProfile(profile)
        assertEquals(listOf(tech), clean.history)
        assertTrue(clean.liked.isEmpty())
        assertTrue(clean.saved.isEmpty())
        for (rotation in 0..7) {
            val source = categorySource("Rulet", rotation, rotation % 2 == 1, profile)
            assertNotEquals("library", source.kind)
            assertFalse(source.query.contains("SavedOnlyZebraTopic", true))
            assertFalse(source.query.contains("SavedArtist", true))
        }
    }
    @Test fun normalWatchHistoryCanRequestFreshRelatedVideos() {
        val seed = video("abcdefghijk", "Kotlin coroutines programming")
        val source = categorySource("Rulet", 2, false, RecommendationProfile(history = listOf(seed)))
        assertEquals("discovery-related", source.kind)
        assertEquals(seed.url, source.query)
    }
    @Test fun anAllMusicProfileStillHasGeneralDiscoverySources() {
        val song = video("12345678901", "SavedArtist Song").copy(isMusic = true, isSong = true)
        val source = categorySource("Rulet", 0, false, RecommendationProfile(history = listOf(song), saved = listOf(song)))
        assertEquals("videos", source.kind)
        assertTrue(source.query.isNotBlank())
        assertFalse(source.query.contains("SavedArtist", true))
    }
}
