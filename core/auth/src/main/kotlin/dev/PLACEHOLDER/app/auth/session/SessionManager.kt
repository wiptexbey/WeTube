package dev.PLACEHOLDER.app.auth.session

import kotlinx.coroutines.flow.StateFlow

interface SessionManager {
    val state: StateFlow<AuthState>
}
