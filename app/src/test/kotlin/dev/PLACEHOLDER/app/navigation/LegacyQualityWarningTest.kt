package dev.PLACEHOLDER.app.navigation

import org.junit.Assert.*
import org.junit.Test

class LegacyQualityWarningTest {
    @Test fun onlyAndroidEightAndEarlierHaveTheWarning() {
        assertTrue(legacyQualityWarning(26))
        assertTrue(legacyQualityWarning(27))
        assertFalse(legacyQualityWarning(28))
        assertFalse(legacyQualityWarning(35))
    }
}
