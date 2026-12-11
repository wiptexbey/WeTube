package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.VideoItem
import dev.PLACEHOLDER.app.navigation.musicCoverTiles
import dev.PLACEHOLDER.app.navigation.musicPlaybackQueue
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test

class MusicPlaylistTest {
    @Test fun playbackLimitAvoidsFetchingPagesThatCannotFitInTheQueue() = runBlocking {
        var calls = 0
        val selected = readMusicPlaylist(true, maxItems = 2) {
            calls++
            AccountCollection(listOf(song("a"), song("b"), song("c")), token = "more", loaded = true)
        }
        assertEquals(listOf("a", "b"), selected.map { it.id })
        assertEquals(1, calls)
    }
    private fun song(id: String) = VideoItem(id, id, "Artist", "https://example.test/$id")
    @Test fun coverUsesFirstFourInOrderAndPadsMissingTiles() {
        assertEquals(listOf("1", "2", "3", "4"), musicCoverTiles((1..6).map { song("$it") }).map { it?.id })
        assertEquals(listOf("1", null, null, null), musicCoverTiles(listOf(song("1"))).map { it?.id })
    }
    @Test fun playlistReadsAllPagesAndDeduplicatesWhileCoverStopsAtFirstPage() = runBlocking {
        val first = AccountCollection(listOf(song("a")), token = "next", loaded = true)
        val next = AccountCollection(listOf(song("a"), song("b")), loaded = true)
        var calls = 0
        assertEquals(listOf("a", "b"), readMusicPlaylist(true) { more -> calls++; if (more) next else first }.map { it.id })
        assertEquals(2, calls)
        calls = 0
        assertEquals(listOf("a"), readMusicPlaylist(false) { calls++; first }.map { it.id })
        assertEquals(1, calls)
    }
    @Test fun failedOrRepeatingPagesCannotSilentlyDownloadOnlyPartOfAList() {
        assertThrows(IllegalStateException::class.java) { runBlocking { readMusicPlaylist(true) { AccountCollection(token = "same", loaded = true) } } }
        assertThrows(IllegalStateException::class.java) { runBlocking { readMusicPlaylist(true) { AccountCollection(loaded = true, error = "failed") } } }
    }
    @Test fun shufflePreservesSongsAndQueueIsBoundedWithoutMutatingTheList() {
        val songs = (1..240).map { song("$it") }
        assertEquals(songs.take(200), musicPlaybackQueue(songs, false))
        val shuffled = musicPlaybackQueue(songs.take(20) + songs.first(), true)
        assertEquals(songs.take(20).map { it.id }.toSet(), shuffled.map { it.id }.toSet())
        assertEquals(20, shuffled.size)
        assertEquals("1", songs.first().id)
    }
}
