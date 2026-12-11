package dev.PLACEHOLDER.app.auth.cookie

interface CookieExtractor {
    // TODO: Read cookies through the platform CookieManager.
    fun extract(origin: String): String?
}
