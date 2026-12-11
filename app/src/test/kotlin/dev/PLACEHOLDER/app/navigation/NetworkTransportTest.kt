package dev.PLACEHOLDER.app.navigation

import org.junit.Assert.*
import org.junit.Test

class NetworkTransportTest {
    @Test fun initialConnectionAndUnchangedTransportStayQuiet() {
        assertNull(transportChange(null, NetworkTransport.WIFI))
        assertNull(transportChange(NetworkTransport.WIFI, NetworkTransport.WIFI))
        assertNull(transportChange(NetworkTransport.MOBILE, NetworkTransport.MOBILE))
    }
    @Test fun wifiAndMobileHandoversHaveTheCorrectMessage() {
        assertEquals("mobile", transportChange(NetworkTransport.WIFI, NetworkTransport.MOBILE))
        assertEquals("wifi", transportChange(NetworkTransport.MOBILE, NetworkTransport.WIFI))
        assertNull(transportChange(NetworkTransport.OTHER, NetworkTransport.WIFI))
    }
}
