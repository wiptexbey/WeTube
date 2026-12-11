package dev.PLACEHOLDER.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import dev.PLACEHOLDER.app.extractor.LocalContentExtractor
import dev.PLACEHOLDER.app.model.VideoItem
import io.mockk.*
import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test
import java.util.concurrent.atomic.AtomicInteger

class CategoryVerifierTest {
    private fun context(): Context {
        val context = mockk<Context>()
        val prefs = mockk<SharedPreferences>(relaxed = true)
        val editor = mockk<SharedPreferences.Editor>(relaxed = true)
        every { context.getSharedPreferences(any(), any()) } returns prefs
        every { prefs.getString(any(), any()) } answers { secondArg() }
        every { prefs.all } returns emptyMap()
        every { prefs.edit() } returns editor
        every { editor.putString(any(), any()) } returns editor
        return context
    }
    @Test fun ambiguousTitlesNeedMetadataAndCategoryRequestsShareTwoLanesAndCache(): Unit = runBlocking {
        val extractor = mockk<LocalContentExtractor>()
        val active = AtomicInteger(); val maximum = AtomicInteger(); val calls = AtomicInteger()
        coEvery { extractor.contentCategory(any()) } coAnswers {
            calls.incrementAndGet()
            val value = active.incrementAndGet(); maximum.updateAndGet { maxOf(it, value) }
            try { delay(20); if (firstArg<String>().contains("music")) 10 else 20 }
            finally { active.decrementAndGet() }
        }
        val browse = BrowseRepository(extractor)
        val verifier = CategoryVerifier(context(), browse) { false }
        val games = (0..11).map { VideoItem("$it", "A title with no game words", "Creator", "https://example.test/game$it") }
        assertEquals(12, verifier.verify(games, "Oyun").size)
        assertTrue(maximum.get() <= 2)
        val loaded = calls.get()
        assertEquals(12, verifier.verify(games, "Oyun").size)
        assertEquals(loaded, calls.get())
        val music = VideoItem("music", "Minecraft review", "Gaming", "https://example.test/music")
        assertTrue(verifier.verify(listOf(music), "Oyun").isEmpty())
        assertTrue(verifier.verify(listOf(music), "Müzik").isEmpty())
        assertEquals(1, verifier.verify(listOf(music.copy(isMusic = true, isSong = true)), "Müzik").size)
        val wrong = games.first().copy(title = "Official music video")
        assertTrue(verifier.verify(listOf(wrong), "Müzik").isEmpty())
    }
    @Test fun endedBroadcastsAreRejectedWithoutMakingMetadataRequests(): Unit = runBlocking {
        val browse = mockk<BrowseRepository>()
        val verifier = CategoryVerifier(context(), browse) { true }
        val ended = VideoItem("ended", "LIVE stream recording", "Creator", "https://example.test/ended")
        assertEquals(listOf("active"), verifier.verify(listOf(ended, ended.copy(id = "active", isLive = true)), "Canlı").map { it.id })
        coVerify(exactly = 0) { browse.contentCategory(any()) }
    }
    @Test fun aRestrictedVideoDoesNotBlockTheRemainingCandidates(): Unit = runBlocking {
        val browse = mockk<BrowseRepository>()
        coEvery { browse.contentCategory(any()) } throws dev.PLACEHOLDER.app.extractor.ExtractionFailure(dev.PLACEHOLDER.app.extractor.ExtractionFailure.Reason.AGE_RESTRICTED)
        val verifier = CategoryVerifier(context(), browse) { true }
        val ageRestricted = VideoItem("age", "A game", "Creator", "https://example.test/age")
        assertTrue(verifier.verify(listOf(ageRestricted), "Oyun").isEmpty())
        assertEquals(listOf("valid"), verifier.verify(listOf(ageRestricted, ageRestricted.copy(id = "valid", contentCategoryId = 20)), "Oyun").map { it.id })
    }

    @Test fun metadataTimeoutIsRetryableAndDoesNotCancelTheFeed(): Unit = runBlocking {
        val browse = mockk<BrowseRepository>()
        coEvery { browse.contentCategory(any()) } coAnswers { withTimeout(1) { delay(100); 20 } }
        val verifier = CategoryVerifier(context(), browse) { true }
        val video = VideoItem("timeout", "Game", "Creator", "https://example.test/timeout")
        try {
            verifier.verify(listOf(video), "Oyun")
            fail("Expected a retryable error")
        } catch (_: java.io.IOException) { }
        assertTrue(currentCoroutineContext().isActive)
    }

    @Test fun rouletteDoesNotBlockRegularVideosOnCategoryLookups(): Unit = runBlocking {
        val browse = mockk<BrowseRepository>()
        val verifier = CategoryVerifier(context(), browse) { true }
        val video = VideoItem("travel", "Istanbul - Walking tour", "Travel", "https://example.test/travel")
        assertEquals(listOf(video), verifier.verify(listOf(video, video.copy(id="music", isMusic=true)), "Rulet"))
        coVerify(exactly=0) { browse.contentCategory(any()) }
    }

    @Test fun gamingRejectsFoodAndMusicRegardlessOfTheirTitles(): Unit = runBlocking {
        val browse = mockk<BrowseRepository>()
        coEvery { browse.contentCategory("https://example.test/food") } returns 26
        coEvery { browse.contentCategory("https://example.test/music") } returns 10
        coEvery { browse.contentCategory("https://example.test/game") } returns 20
        val candidates=listOf("food","music","game").map { VideoItem(it,"Minecraft gaming", "Creator", "https://example.test/$it") }
        assertEquals(listOf("game"),CategoryVerifier(context(),browse) { true }.verify(candidates,"Oyun").map { it.id })
    }
    @Test fun musicRejectsClipsEvenWhenTheirCategoryIsMusic(): Unit = runBlocking {
        val browse = mockk<BrowseRepository>()
        val clip=VideoItem("clip","Official music video","Artist","https://example.test/clip",isMusic=true,contentCategoryId=10)
        val song=clip.copy(id="song",isSong=true)
        assertEquals(listOf(song),CategoryVerifier(context(),browse) { true }.verify(listOf(clip,song),"Müzik"))
        coVerify(exactly=0) { browse.contentCategory(any()) }
    }

}
