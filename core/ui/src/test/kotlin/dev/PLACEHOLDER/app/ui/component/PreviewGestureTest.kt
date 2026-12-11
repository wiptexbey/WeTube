package dev.PLACEHOLDER.app.ui.component

import org.junit.Assert.*
import org.junit.Test

class PreviewGestureTest {
    @Test fun verticalHoldGesturesOnlyChangePreviewMuteAfterTheThreshold() {
        assertNull(previewMuteForDrag(0f, 24f))
        assertNull(previewMuteForDrag(23f, 24f))
        assertEquals(true, previewMuteForDrag(24f, 24f))
        assertEquals(false, previewMuteForDrag(-24f, 24f))
        assertNotEquals(PreviewSoundRequest(false, 1), PreviewSoundRequest(false, 2))
    }
}
