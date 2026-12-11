package dev.PLACEHOLDER.app.extractor

import java.io.IOException
import org.junit.Assert.*
import org.junit.Test
import org.schabi.newpipe.extractor.exceptions.AgeRestrictedContentException
import org.schabi.newpipe.extractor.exceptions.PrivateContentException

class ExtractionReasonTest {
    @Test fun actualAccessRestrictionsSurviveWrappedErrors() {
        assertEquals(ExtractionFailure.Reason.AGE_RESTRICTED, extractionReason(RuntimeException(AgeRestrictedContentException("restricted"))))
        assertEquals(ExtractionFailure.Reason.PRIVATE, extractionReason(PrivateContentException("private")))
    }
    @Test fun ageIsNeverGuessedFromAnUnknownMessage() {
        assertEquals(ExtractionFailure.Reason.SOURCE_CHANGED, extractionReason(IllegalStateException("18+ playback parser failed")))
        assertEquals(ExtractionFailure.Reason.NETWORK, extractionReason(RuntimeException(IOException("offline"))))
    }
}
