package dev.PLACEHOLDER.app

import kotlinx.serialization.json.*
import java.io.ByteArrayOutputStream

internal enum class CommentOperation { LIKE, UNLIKE, REPLY, EDIT, DELETE }
internal data class CommentCommand(val endpoint: String, val payload: JsonObject)

private fun commentVarint(value: Int): ByteArray {
    var number = value
    return ByteArrayOutputStream().apply {
        do { val next = number and 127; number = number ushr 7; write(next or if (number > 0) 128 else 0) } while (number > 0)
    }.toByteArray()
}
private fun commentField(field: Int, value: ByteArray) = commentVarint(field * 8 + 2) + commentVarint(value.size) + value
private fun commentString(field: Int, value: String) = commentField(field, value.encodeToByteArray())
private fun commentToken(value: ByteArray) = java.net.URLEncoder.encode(java.util.Base64.getEncoder().encodeToString(value), "UTF-8")

internal fun focusedCommentToken(videoId: String, commentId: String): String {
    require(videoId.matches(Regex("[A-Za-z0-9_-]{11}")) && isReplyParentId(commentId))
    val options = commentString(4, videoId) + byteArrayOf(120, 2) + commentString(16, commentId)
    val params = commentField(4, options) + commentString(8, "comments-section")
    return commentToken(commentField(2, commentString(2, videoId)) + byteArrayOf(24, 6) + commentField(6, params))
}

internal fun sourceCommentCommand(node: JsonElement?): CommentCommand? {
    if (node == null) return null
    for (part in nativeNodes(node)) {
        (part["performCommentActionEndpoint"] as? JsonObject)?.let { action ->
            val actions = action["actions"] as? JsonArray ?: action["action"]?.let { JsonArray(listOf(it)) } ?: return@let
            return CommentCommand("comment/perform_comment_action", buildJsonObject { put("actions", actions) })
        }
        for ((key, field, path) in listOf(
            Triple("createCommentReplyEndpoint", "createReplyParams", "comment/create_comment_reply"),
            Triple("updateCommentEndpoint", "updateCommentParams", "comment/update_comment"))) {
            val body = part[key] as? JsonObject ?: continue
            body[field]?.takeIf { nativeText(it).isNotBlank() }?.let {
                return CommentCommand(path, buildJsonObject { put(field, it) })
            }
        }
    }
    return null
}

internal fun commentCommand(response: JsonElement, id: String, operation: CommentOperation): CommentCommand? {
    val nodes = nativeNodes(response).toList()
    val view = nodes.mapNotNull { it["commentViewModel"] as? JsonObject }.firstOrNull { nativeText(it["commentId"]) == id }
    val legacy = nodes.mapNotNull { it["commentRenderer"] as? JsonObject }.firstOrNull { nativeText(it["commentId"]) == id }
    val toolbarKey = nativeText(view?.get("toolbarSurfaceKey"))
    val toolbar = nodes.mapNotNull { it["engagementToolbarSurfaceEntityPayload"] as? JsonObject }
        .firstOrNull { toolbarKey.isNotEmpty() && nativeText(it["key"]) == toolbarKey }
    val name = when (operation) { CommentOperation.LIKE -> "likeCommand"; CommentOperation.UNLIKE -> "unlikeCommand"; CommentOperation.REPLY -> "replyCommand"; else -> null }
    if (name != null) sourceCommentCommand(toolbar?.get(name))?.let { return it }
    if (legacy != null && name != null) {
        val buttons = (legacy["actionButtons"] as? JsonObject)?.get("commentActionButtonsRenderer") as? JsonObject
        val button = buttons?.get(if (operation == CommentOperation.REPLY) "replyButton" else "likeButton")
        val toggle = (button as? JsonObject)?.get("toggleButtonRenderer") as? JsonObject
        val endpoint = toggle?.get(if (operation == CommentOperation.UNLIKE) "toggledServiceEndpoint" else "defaultServiceEndpoint")
        sourceCommentCommand(endpoint ?: if (operation == CommentOperation.REPLY) button else null)?.let { return it }
    }
    val menuIcon = when (operation) { CommentOperation.EDIT -> "EDIT"; CommentOperation.DELETE -> "DELETE"; else -> return null }
    val surfaceKey = nativeText(view?.get("commentSurfaceKey"))
    val surface = nodes.mapNotNull { it["commentSurfaceEntityPayload"] as? JsonObject }
        .firstOrNull { surfaceKey.isNotEmpty() && nativeText(it["key"]) == surfaceKey }
    for (scope in listOfNotNull(legacy, surface)) for (menu in nativeNodes(scope)) {
        val item = menu["menuServiceItemRenderer"] as? JsonObject ?: continue
        val icon = nativeText((item["icon"] as? JsonObject)?.get("iconType"))
        if (icon == menuIcon) sourceCommentCommand(item["serviceEndpoint"])?.let { return it }
    }
    return null
}

internal fun commentTranslationParams(text: String, language: String): String {
    require(language.matches(Regex("[A-Za-z]{2,3}(?:-[A-Za-z0-9]{2,8})*")))
    val cleaned = java.text.Normalizer.normalize(text, java.text.Normalizer.Form.NFC)
        .replace(Regex("[^\\p{L}\\p{N}\\p{P}\\p{Z}]"), "").trim().take(10_000)
    require(cleaned.isNotBlank())
    val translation = commentString(2, " ") + commentField(3, commentField(1, commentString(1, cleaned))) + commentString(4, language)
    val payload = byteArrayOf(8, 22, 16, 2) + commentString(3, " ") + commentString(5, " ") + commentString(23, " ") + commentField(31, translation)
    return commentToken(payload)
}
