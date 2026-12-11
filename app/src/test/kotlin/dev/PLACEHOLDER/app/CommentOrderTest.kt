package dev.PLACEHOLDER.app

import dev.PLACEHOLDER.app.navigation.*
import dev.PLACEHOLDER.app.model.CommentItem
import org.junit.Assert.*
import org.junit.Test

class CommentOrderTest {
    @Test fun confirmedPostAppearsBelowPinnedWithoutLosingFullText() {
        val own = CommentItem("own", "@me", "full ".repeat(100), postedByViewer = true)
        val pinned = CommentItem("pinned", "creator", "Pinned", isPinned = true)
        val ordinary = CommentItem("other", "Other", "Text")
        val ordered = orderedComments(listOf(ordinary, own, pinned, ordinary))
        assertEquals(listOf("pinned", "own", "other"), ordered.map { it.id })
        assertEquals(own.text, ordered[1].text)
    }
    @Test fun creatorCommentAnchorsPostWhenThereIsNoPinnedComment() {
        val creator = CommentItem("creator", "creator", "Text", isChannelOwner = true)
        val own = CommentItem("own", "me", "Text", postedByViewer = true)
        assertEquals(listOf(creator, own), orderedComments(listOf(own, creator)))
    }
    @Test fun authorPrefixIsOnlyRemovedFromDisplay() {
        assertEquals("someone", displayCommentAuthor(" @someone "))
        assertEquals("name@example.com", displayCommentAuthor("name@example.com"))
    }
}
