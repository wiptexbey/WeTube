package dev.PLACEHOLDER.app.navigation

import org.junit.Assert.*
import org.junit.Test

class PreviewCropTest {
    @Test fun portraitPreviewFillsTheCardWithoutSquashingTheVideo() {
        val (x, y) = previewCropScale(9f / 16f, 16f / 9f)
        assertEquals(1f, x, .001f)
        assertEquals(256f / 81f, y, .001f)
        assertEquals(9f / 16f, (16f / 9f) * x / y, .001f)
    }
    @Test fun matchingLandscapePreviewDoesNotZoom() {
        assertEquals(1f to 1f, previewCropScale(16f / 9f, 16f / 9f))
    }
    @Test fun unknownDimensionsNeverApplyAnInvalidTransform() {
        assertEquals(1f to 1f, previewCropScale(Float.NaN, 1f))
        assertEquals(1f to 1f, previewCropScale(0f, 1f))
    }
}
