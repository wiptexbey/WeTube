package dev.PLACEHOLDER.app

import org.junit.Assert.*
import org.junit.Test

class AccountAccessCacheTest {
    @Test fun neverReusesAnExpiredTokenOrAnotherAccountsCredential() {
        val cached = AccountAccessCache("account-a", "synthetic-token", 60_000)
        assertEquals("synthetic-token", cached.forAccount("account-a", 59_999))
        assertNull(cached.forAccount("account-a", 60_000))
        assertNull(cached.forAccount("account-b", 1))
    }
}
