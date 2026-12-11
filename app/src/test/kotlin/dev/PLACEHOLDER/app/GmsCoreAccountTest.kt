package dev.PLACEHOLDER.app

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GmsCoreAccountTest {
    @Test fun separatesApplicationRegistrationFromAccountReverificationWithoutLeakingDetails() {
        assertTrue(gmsAuthErrorMessage("UNREGISTERED_ON_API_CONSOLE").contains("paket ve imza"))
        assertTrue(gmsAuthErrorMessage("This android application is not registered to use OAuth2.0").contains("paket ve imza"))
        assertTrue(gmsAuthErrorMessage("NeedsBrowser").contains("yeniden doğrulama"))
        assertFalse(gmsAuthErrorMessage("private account detail").contains("private account detail"))
        assertTrue(gmsAuthErrorMessage(null).contains("yanıt"))
    }
    @Test fun acceptsOnlyTheSelectedProviderAccount() {
        assertTrue(gmsAccountMatches("app.revanced", "selected@example.test"))
        assertTrue(gmsAccountMatches("app.revanced", "selected@example.test", "selected@example.test"))
        assertFalse(gmsAccountMatches("app.revanced", "other@example.test", "selected@example.test"))
        assertFalse(gmsAccountMatches("another.provider", "selected@example.test"))
        assertFalse(gmsAccountMatches("app.revanced", " "))
    }

    @Test fun requiresPermissionBeforeUsingAStoredAccount() {
        assertFalse(LinkedAccountState().canUseAccount)
        val linked = LinkedAccountState(title = "My channel")
        assertTrue(linked.canUseAccount)
        assertFalse(linked.copy(gmsConsentRequired = true).canUseAccount)
    }

    @Test fun separatesKnownApiFailuresWithoutExposingTheServerBody() {
        assertTrue(accountApiMessage("youtubeSignupRequired").orEmpty().contains("kanal"))
        assertTrue(accountApiMessage("accessNotConfigured").orEmpty().contains("etkin değil"))
        assertTrue(accountApiMessage("insufficientPermissions").orEmpty().contains("yetersiz"))
        assertNull(accountApiMessage("server-provided detail"))
    }
}
