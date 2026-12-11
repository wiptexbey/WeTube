package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.model.VideoItem
import org.junit.Assert.*
import org.junit.Test

class MusicCategoryPresentationTest {
    private val song = VideoItem("song", "Track", "Artist", "https://example.test/song", isMusic = true, isSong = true)
    private val unrelated = song.copy(id = "game", title = "Minecraft", isMusic = false)
    @Test fun refreshAndPaginationCannotKeepUnrelatedVideosInsideMusic() {
        assertEquals(listOf(song), mergeCategoryFeed("Müzik", listOf(unrelated), listOf(song), false))
        assertEquals(listOf(song), mergeCategoryFeed("Müzik", listOf(song), listOf(unrelated), true))
    }
    @Test fun sharedLiveAndMusicListsNeverUseTheGeneralAccountFeed() {
        assertEquals(HomeContentSource.DISCOVERY, homeContentSource(false, false, true, false, false))
        val live = song.copy(id = "live", isLive = true, isMusic = false)
        assertEquals(listOf(live), mergeCategoryFeed("Canlı", listOf(song, unrelated), listOf(live), false))
        assertEquals(listOf(song), mergeCategoryFeed("Müzik", listOf(live, unrelated), listOf(song), false))
    }

}
