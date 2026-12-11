package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.navigation.accountRecoveryHelp
import org.junit.Assert.*
import org.junit.Test

class AccountRecoveryHelpTest {
    @Test fun successfulActionsNeverShowTroubleshooting() {
        assertNull(accountRecoveryHelp("Hesabındaki listeye eklendi.", true))
        assertNull(accountRecoveryHelp("Hesap bağlantısı kaldırıldı.", true))
    }
    @Test fun missingTimeoutAndRegistrationIssuesHaveDifferentSteps() {
        assertEquals("Hesap hizmeti bulunamadı", accountRecoveryHelp("microG bulunamadı", false)?.title)
        assertEquals("microG bağlantısını kontrol et", accountRecoveryHelp("GmsCore zamanında yanıt vermedi", true)?.title)
        assertEquals("Hesap erişimi reddedildi", accountRecoveryHelp("Hesap API’si bu uygulama için etkin değil", true)?.title)
        assertTrue(requireNotNull(accountRecoveryHelp("GmsCore zamanında yanıt vermedi", true)).steps.size >= 3)
    }
}
