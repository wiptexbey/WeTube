package dev.PLACEHOLDER.app.data.repository
import org.junit.Assert.*
import org.junit.Test
class ChannelAvatarStoreTest {
    @Test fun onlyFreshSecureAvatarAddressesAreRestored() {
        val now = 1_000_000_000L
        val stored = mapOf("https://channel.test/fresh" to "$now\nhttps://image.test/a",
            "https://channel.test/old" to "1\nhttps://image.test/old", "bad" to "$now\nhttps://image.test/b", "https://channel.test/bad" to "broken")
        assertEquals(mapOf("https://channel.test/fresh" to "https://image.test/a"), cachedAvatarUrls(stored, now))
    }
    @Test fun persistedMetadataIsBounded() {
        val now = 1_000_000_000L
        val stored = (0..600).associate { "https://channel.test/$it" to "${now - it}\nhttps://image.test/$it" }
        val cached = cachedAvatarUrls(stored, now)
        assertEquals(512, cached.size)
        assertTrue("https://channel.test/0" in cached)
        assertFalse("https://channel.test/600" in cached)
    }
}
