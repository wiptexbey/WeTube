package dev.PLACEHOLDER.app

import java.net.URI
import java.net.URLEncoder

internal fun accountClientVersion(kind: String): String = when (kind) {
    "ANDROID" -> "21.03.36"
    "WEB" -> "2.20260623.01.00"
    "WEB_REMIX" -> "1.20250219.01.00" // Verified: YouTube.js Constants.ts YTMUSIC.
    "TVHTML5" -> "7.20260311.12.00"
    else -> error("Unsupported account client")
}

internal fun accountWatchUrl(base: String, nonce: String, seconds: Long? = null, clientKind: String = "TVHTML5"): String {
    val uri = URI(base)
    require(uri.scheme == "https" && uri.host in setOf("www.youtube.com", "s.youtube.com", "youtube.com") &&
        uri.userInfo == null && uri.port == -1 && uri.fragment == null)
    val path = if (seconds == null) "/api/stats/playback" else "/api/stats/watchtime"
    require(uri.path == path && nonce.matches(Regex("[A-Za-z0-9_-]{16}")))
    require(seconds == null || seconds >= 0)
    val version = accountClientVersion(clientKind)
    val parameters = linkedMapOf("ver" to "2", "c" to clientKind.lowercase(java.util.Locale.ROOT), "cver" to version,
        "cbrver" to version, "cpn" to nonce)
    if (seconds == null) parameters.putAll(mapOf("fmt" to "251", "rt" to "0", "rtn" to "0"))
    else parameters.putAll(mapOf("st" to "$seconds.000", "et" to "$seconds.000", "cmt" to "$seconds.000", "final" to "1"))
    val query = uri.rawQuery.orEmpty().split('&').filter { it.isNotEmpty() && it.substringBefore('=') !in parameters }
    val extra = parameters.map { (key, value) -> "$key=${URLEncoder.encode(value, "UTF-8")}" }
    return "https://www.youtube.com$path?" + (query + extra).joinToString("&")
}
