package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.navigation.playerBackgroundRoute
import org.junit.Assert.assertEquals
import org.junit.Test

class PlayerBackgroundRouteTest {
    @Test fun minimizingVideoKeepsTheAccountAndLocalPlaylistIdentifiers() {
        assertEquals("accountPlaylist" to "PL123", playerBackgroundRoute("player", "", listOf("home", "", "accountPlaylist", "PL123")))
        assertEquals("localPlaylist" to "local-42", playerBackgroundRoute("player", "", listOf("localPlaylist", "local-42", "player", "")))
        assertEquals("home" to "", playerBackgroundRoute("player", "", emptyList()))
        assertEquals("channel" to "UC123", playerBackgroundRoute("channel", "UC123", emptyList()))
    }
}
