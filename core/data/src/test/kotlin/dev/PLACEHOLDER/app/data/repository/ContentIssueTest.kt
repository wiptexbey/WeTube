package dev.PLACEHOLDER.app.data.repository

import dev.PLACEHOLDER.app.extractor.ExtractionFailure
import org.junit.Assert.*
import org.junit.Test

class ContentIssueTest {
    @Test fun accessReasonsStayTypedAndAreNotSilentlySkippedAsRemovedVideos() {
        val age = ExtractionFailure(ExtractionFailure.Reason.AGE_RESTRICTED)
        assertEquals(ContentIssue.AGE_RESTRICTED, age.contentIssue())
        assertTrue(age.userMessage().contains("18+"))
        assertFalse(age.isUnavailableContent())
        val parser = ExtractionFailure(ExtractionFailure.Reason.SOURCE_CHANGED)
        assertEquals(ContentIssue.SOURCE_CHANGED, parser.contentIssue())
        assertFalse(parser.isUnavailableContent())
        assertEquals(ContentIssue.PRIVATE, ExtractionFailure(ExtractionFailure.Reason.PRIVATE).contentIssue())
    }
}
