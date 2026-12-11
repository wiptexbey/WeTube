package dev.PLACEHOLDER.app.media

import org.junit.Assert.*
import org.junit.Test

class Json3CaptionsTest {
    @Test fun wordsAppearAtTheirSourceOffsetsAndOldPhraseEndsAtNextPhrase() {
        val cues = json3Captions("""{"events":[
            {"tStartMs":1000,"dDurationMs":5000,"segs":[{"utf8":"hello","tOffsetMs":0},{"utf8":" world","tOffsetMs":300}]},
            {"tStartMs":1900,"dDurationMs":500,"aAppend":1,"segs":[{"utf8":"\n"}]},
            {"tStartMs":2000,"dDurationMs":1000,"segs":[{"utf8":"next"}]}
        ]}""")
        assertEquals(listOf(TimedCaption(1000,1300,"hello"),TimedCaption(1300,2000,"hello world"),TimedCaption(2000,3000,"next")), cues)
        assertFalse(cues.any { 999 in it.startMs until it.endMs })
        assertFalse(cues.any { 3000 in it.startMs until it.endMs })
    }
    @Test fun repeatedSpokenWordsArePreservedAndNotComparedToPreviousText() {
        val cues = json3Captions("""{"events":[{"tStartMs":0,"dDurationMs":1000,"segs":[
            {"utf8":"yes","tOffsetMs":0},{"utf8":" yes","tOffsetMs":250},{"utf8":" yes","tOffsetMs":500}]}]}""")
        assertEquals(listOf("yes","yes yes","yes yes yes"), cues.map { it.text })
        assertEquals(listOf(0L,250L,500L), cues.map { it.startMs })
    }
    @Test fun equalOffsetsAreCombinedAndInvalidOffsetsDoNotDelayOtherWords() {
        val cues = json3Captions("""{"events":[{"tStartMs":500,"dDurationMs":1000,"segs":[
            {"utf8":"one"},{"utf8":" two"},{"utf8":"invalid","tOffsetMs":-1},{"utf8":"late","tOffsetMs":1001}]}]}""")
        assertEquals(listOf(TimedCaption(500,1500,"one two")), cues)
    }
    @Test fun transcriptUsesWholePhrasesInsteadOfOneEntryPerWord() {
        val source = """{"events":[{"tStartMs":1000,"dDurationMs":1000,"segs":[{"utf8":"one","tOffsetMs":0},{"utf8":" two","tOffsetMs":400}]}]}"""
        assertEquals(listOf(TimedCaption(1000,2000,"one two")), json3Captions(source, wordUpdates = false))
    }
    @Test fun emptyAndTimingOnlyEventsProduceNoStaleCaption() {
        assertTrue(json3Captions("""{"events":[{"tStartMs":0,"dDurationMs":10000},{"tStartMs":1000,"dDurationMs":2000,"segs":[{"utf8":"\n"}]}]}""").isEmpty())
    }
}
