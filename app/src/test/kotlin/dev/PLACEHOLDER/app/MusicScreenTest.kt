package dev.PLACEHOLDER.app
import dev.PLACEHOLDER.app.navigation.moveMusicShortcut
import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.navigation.showMusicSkeleton
import dev.PLACEHOLDER.app.navigation.musicShortcutOptions
import dev.PLACEHOLDER.app.database.PlaylistRecord
import dev.PLACEHOLDER.app.navigation.musicSearchQuery
import dev.PLACEHOLDER.app.navigation.normalizeTabOrder
import org.junit.Assert.*
import org.junit.Test
class MusicScreenTest {
    @Test fun recommendationsNeverFillWithPopularSongsWithoutListeningAndStayAtFive() {
        fun song(id: String) = VideoItem(id, id, "Artist", "https://example.test/$id")
        val recent = listOf(song("heard1"), song("heard2"))
        val similar = (1..10).map { song("related$it") }
        assertTrue(selectMusicRecommendations(emptyList(), similar).isEmpty())
        val result = selectMusicRecommendations(recent, similar + recent)
        assertEquals(5, result.size)
        assertEquals(recent, result.take(2))
        assertEquals(5, result.distinctBy { it.id }.size)
    }
    @Test fun shortcutMovesKeepEveryIdentityAndIgnoreInvalidTargets() {
        val keys = listOf("local:a", "remote:b", "remote:c")
        assertEquals(listOf("remote:b", "remote:c", "local:a"), moveMusicShortcut(keys, "local:a", 2))
        assertEquals(keys, moveMusicShortcut(keys, "local:a", -1))
        assertEquals(keys, moveMusicShortcut(keys, "missing", 0))
    }
    @Test fun musicSkeletonCoversInitialFrameButNeverHidesCachedSongsOrErrors() {
        assertTrue(showMusicSkeleton(false, false, 0, null))
        assertTrue(showMusicSkeleton(true, true, 0, null))
        assertFalse(showMusicSkeleton(true, true, 5, null))
        assertFalse(showMusicSkeleton(false, true, 0, null))
        assertFalse(showMusicSkeleton(true, false, 0, "network error"))
    }
    @Test fun shortcutsKeepRemoteAndLocalListsWithTheSameIdDistinct() {
        val options = musicShortcutOptions(listOf(PlaylistRecord("same", "Yerel", 0)), mapOf("same" to "Hesap"))
        assertEquals(listOf("local:same", "remote:same"), options.map { it.key })
        assertEquals("Hesap", options.single { it.remote }.name)
        assertEquals(listOf("remote:same"), options.filter { it.key in setOf("remote:same") }.map { it.key })
        assertEquals(listOf("local:same"), musicShortcutOptions(listOf(PlaylistRecord("same", "Yerel", 0)), emptyMap()).map { it.key })
    }
    @Test fun retiredTabsAreRemovedWithoutChangingTheSavedOrder() {
        assertEquals(listOf("you", "home", "subscriptions"), normalizeTabOrder(listOf("you", "shorts", "home", "subscriptions")))
        assertFalse(normalizeTabOrder(listOf("shorts")).contains("shorts"))
    }
    @Test fun musicSearchUsesTheDeviceLanguageAndBoundsInput() {
        assertEquals("Türkçe müzik official audio", musicSearchQuery(" ", "tr"))
        assertEquals("music songs official audio", musicSearchQuery("", "en"))
        assertEquals("Sanatçı official audio", musicSearchQuery(" Sanatçı ", "tr"))
        assertTrue(musicSearchQuery("x".repeat(500), "tr").length <= 200)
    }
}
