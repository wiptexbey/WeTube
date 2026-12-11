package dev.PLACEHOLDER.app

import kotlinx.serialization.json.*

internal fun playlistCreationBody(title: String, privacy: String, videoId: String?): JsonObject {
    val name = title.trim()
    require(name.length in 1..100)
    require(privacy in setOf("PRIVATE", "UNLISTED", "PUBLIC"))
    require(videoId == null || videoId.matches(Regex("[A-Za-z0-9_-]{11}")))
    return buildJsonObject {
        put("title", name)
        put("privacyStatus", privacy)
        putJsonArray("videoIds") { if (videoId != null) add(videoId) }
    }
}

internal fun retryPlaylistCreation(status: Int?, hasNextClient: Boolean): Boolean =
    status == 400 && hasNextClient

internal fun playlistDeletionConfirmed(response: JsonElement): Boolean {
    val body = response as? JsonObject ?: return false
    if (body["error"] != null) return false
    val status = body["status"]?.jsonPrimitive?.content
    if (status != null) return status == "STATUS_SUCCEEDED"
    return playlistEditConfirmed(response) || body["responseContext"] is JsonObject
}
