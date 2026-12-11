package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.navigation.ProfileCrop
import dev.PLACEHOLDER.app.navigation.profileCrop
import org.junit.Assert.assertEquals
import org.junit.Test

class ProfileCropTest {
    @Test fun cropMatchesCenteredPreviewAndStaysInsidePhoto() {
        assertEquals(ProfileCrop(500, 0, 1000), profileCrop(2000, 1000, 1f, 0f, 0f))
        assertEquals(ProfileCrop(500, 250, 500), profileCrop(2000, 1000, 2f, 0.5f, 0f))
        assertEquals(ProfileCrop(0, 750, 250), profileCrop(2000, 1000, 4f, 100f, -100f))
    }
}
