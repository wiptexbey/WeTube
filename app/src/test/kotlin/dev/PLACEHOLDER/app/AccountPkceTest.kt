package dev.PLACEHOLDER.app

import org.junit.Assert.assertEquals
import org.junit.Test

class AccountPkceTest {
    @Test fun producesTheRfc7636S256Challenge() {
        assertEquals(
            "E9Melhoa2OwvFrEMTJguCHaoeK1t8URWbuGJSstw-cM",
            accountPkceChallenge("dBjftJeZ4CVP-mB92K27uhbUJU1p1r_wW1gFWFOEjXk"),
        )
    }
}
