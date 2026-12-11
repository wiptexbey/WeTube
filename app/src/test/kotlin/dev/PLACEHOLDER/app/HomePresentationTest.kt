package dev.PLACEHOLDER.app

import org.junit.Assert.*
import org.junit.Test

class HomePresentationTest {
    @Test fun coldStartDoesNotFlashDiscoveryWhileTheAccountRestores() {
        assertEquals(HomeContentSource.RESTORING, homeContentSource(true, false, false, false, false))
        assertEquals(HomeContentSource.ACCOUNT, homeContentSource(false, true, false, false, false))
        assertEquals(HomeContentSource.ACCOUNT, homeContentSource(false, true, false, false, true))
    }
    @Test fun fallbackStartsOnlyAfterFailureAndExistingAccountVideosSurviveRefreshErrors() {
        assertEquals(HomeContentSource.DISCOVERY, homeContentSource(false, true, false, true, false))
        assertEquals(HomeContentSource.ACCOUNT, homeContentSource(false, true, true, true, false))
        assertEquals(HomeContentSource.ACCOUNT, homeContentSource(false, true, false, true, true))
        assertEquals(HomeContentSource.DISCOVERY, homeContentSource(false, false, false, false, false))
    }
}
