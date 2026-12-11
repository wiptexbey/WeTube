package dev.PLACEHOLDER.app.ui.component
import org.junit.Assert.*
import org.junit.Test
class ArtworkSourcesTest {
    @Test fun tinyMissingThumbnailPlaceholdersAreRejectedButDecodedSmallCardsAreAllowed() {
        val url = "https://i.ytimg.com/vi/cachetest01/maxresdefault.jpg"
        assertFalse(usableArtwork(url, 120, false))
        assertTrue(usableArtwork(url, 148, true))
        assertTrue(usableArtwork(url, 1280, false))
        assertTrue(usableArtwork("https://example.test/avatar.jpg", 120, false))
    }
    @Test fun successfulFallbackIsUsedFirstOnTheNextRender() {
        val original = "https://i.ytimg.com/vi/cachetest01/hqdefault.jpg"
        val fallback = "https://i.ytimg.com/vi/cachetest01/hq720.jpg"
        ArtworkSources.success(original, fallback)
        assertEquals(fallback, ArtworkSources.candidates(original).first())
        assertEquals(ArtworkSources.candidates(original).distinct(), ArtworkSources.candidates(original))
    }
    @Test fun rememberedSourcesHaveABoundedLifetimeInMemory() {
        val original = "https://test.example/old"
        ArtworkSources.success(original, "https://test.example/resolved-old")
        repeat(129) { ArtworkSources.success("https://test.example/$it", "https://cdn.example/$it") }
        assertEquals(listOf(original), ArtworkSources.candidates(original))
    }
    @Test fun thumbnailRevisionsDoNotReuseAnUnrelatedCachedImage() {
        assertNotEquals(artworkCacheKey("https://test.example/a?v=1", "https://test.example/high"),
            artworkCacheKey("https://test.example/a?v=2", "https://test.example/high"))
    }
}
