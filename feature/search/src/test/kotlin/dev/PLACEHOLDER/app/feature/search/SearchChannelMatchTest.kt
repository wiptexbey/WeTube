package dev.PLACEHOLDER.app.feature.search

import dev.PLACEHOLDER.app.model.SearchResult
import org.junit.Assert.*
import org.junit.Test

class SearchChannelMatchTest {
    @Test fun theNamedChannelWinsOverUnrelatedSearchChannels() {
        val target = SearchResult.Channel("https://www.youtube.com/@MrBeast", "MrBeast")
        assertEquals(target, matchingSearchChannel(" mr beast ", listOf(SearchResult.Channel("https://www.youtube.com/@other", "MrBeast fan clips"), target)))
    }
    @Test fun handlesAlsoFindTheChannelEvenWhenTheDisplayNameDiffers() {
        val target = SearchResult.Channel("https://www.youtube.com/@creator/", "Different display name")
        assertEquals(target, matchingSearchChannel("@CREATOR", listOf(target)))
    }
    @Test fun generalVideoQueriesDoNotPromoteAnUnrelatedChannel() {
        assertNull(matchingSearchChannel("fps farkı", listOf(SearchResult.Channel("https://www.youtube.com/@gaming", "Gaming"))))
        assertNull(matchingSearchChannel("@", listOf(SearchResult.Channel("https://www.youtube.com/@gaming", "Gaming"))))
    }
}
