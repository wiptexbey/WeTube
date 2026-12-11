package dev.PLACEHOLDER.app.extractor
import org.junit.Assert.*
import org.junit.Test
class VideoCategoryTest {
    @Test fun sourceCategoriesUseMetadataAcrossLanguages() {
        assertEquals(10, sourceCategoryId("Música"))
        assertEquals(20, sourceCategoryId("Gaming"))
        assertEquals(27, sourceCategoryId("Eğitim"))
        assertEquals(28, sourceCategoryId("Science & Technology"))
        assertEquals(0, sourceCategoryId("unknown"))
        assertNull(sourceCategoryId(null))
    }
}
