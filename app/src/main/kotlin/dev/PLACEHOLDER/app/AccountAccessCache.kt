package dev.PLACEHOLDER.app

// A short-lived, in-memory credential; never share it between accounts.
internal class AccountAccessCache(val account: String, val token: String, val expiresAt: Long) {
    fun forAccount(name: String, now: Long): String? = token.takeIf { name == account && now < expiresAt }
}
