package dev.PLACEHOLDER.app.extractor

import org.junit.Assert.assertEquals
import org.junit.Test
import org.schabi.newpipe.extractor.Image

class ThumbnailTest {
    @Test fun prefersHdAndKeepsSmallProfileImagesSmall() {
        fun image(width: Int) = Image("https://image.test/$width", width * 9 / 16, width, Image.ResolutionLevel.HIGH)
        val images = listOf(image(320), image(640), image(1280), image(1920))
        assertEquals("https://image.test/1280", selectThumbnail(images))
        assertEquals("https://image.test/640", selectThumbnail(images.take(2)))
        assertEquals("https://image.test/320", selectThumbnail(images, 96))
    }
}
