package dev.PLACEHOLDER.app.auth.session

sealed interface AuthState {
    data object LoggedOut : AuthState
    data object LoggedIn : AuthState
    data object Expired : AuthState
}
