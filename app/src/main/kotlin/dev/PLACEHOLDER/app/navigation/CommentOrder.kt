package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.model.CommentItem

internal fun displayCommentAuthor(author: String): String = author.trim().trimStart('@')

internal fun orderedComments(items: List<CommentItem>): List<CommentItem> {
    val unique = items.distinctBy { it.id }
    val anchor = unique.firstOrNull { it.isPinned } ?: unique.firstOrNull { it.isChannelOwner }
    return listOfNotNull(anchor) + unique.filter { it != anchor && it.postedByViewer } +
        unique.filter { it != anchor && !it.postedByViewer }
}
