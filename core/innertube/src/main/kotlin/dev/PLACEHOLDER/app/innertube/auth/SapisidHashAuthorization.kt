package dev.PLACEHOLDER.app.innertube.auth

interface SapisidHashAuthorization {
    // TODO: Derive the authorization header from a cookie, origin and timestamp.
    fun create(cookie: String, origin: String, epochSeconds: Long): String
}
