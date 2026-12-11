package dev.PLACEHOLDER.app.data.repository

import dev.PLACEHOLDER.app.database.VideoDao
import dev.PLACEHOLDER.app.database.VideoRecord
import dev.PLACEHOLDER.app.extractor.ContentExtractor
import dev.PLACEHOLDER.app.model.PlaybackPlan
import dev.PLACEHOLDER.app.model.SearchPage
import dev.PLACEHOLDER.app.model.VideoItem
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class LocalVideoRepositoryTest {
    @Test fun repeatedSearchReusesExtractedPage() = runTest {
        var calls = 0
        val repository = repository { _, _ ->
            calls++
            SearchPage(listOf(video), "next")
        }
        assertEquals(repository.search("query", null), repository.search("query", null))
        assertEquals(1, calls)
    }

    @Test fun concurrentSearchesShareOneExtractionAndOneCallerMayCancel() = runTest {
        var calls = 0
        val gate = CompletableDeferred<SearchPage>()
        val started = CompletableDeferred<Unit>()
        val repository = repository { _, _ ->
            calls++
            started.complete(Unit)
            gate.await()
        }
        val first = async { repository.search("query", null) }
        val second = async { repository.search("query", null) }
        runCurrent()
        started.await()
        assertEquals(1, calls)
        first.cancel()
        gate.complete(SearchPage(listOf(video)))
        assertEquals(listOf(video), second.await().videos)
    }

    @Test fun searchCacheIsBoundedAndPageKeysAreSeparate() = runTest {
        var calls = 0
        val repository = repository { _, _ ->
            calls++
            SearchPage(listOf(video))
        }
        repository.search("q0", null)
        repository.search("q0", "page2")
        repeat(15) { repository.search("q${it + 1}", null) }
        repository.search("q1", null)
        repository.search("q0", null)
        assertEquals(18, calls)
    }

    private val video = VideoItem("id", "title", "channel", "https://example.test/id")

    private fun repository(search: suspend (String, String?) -> SearchPage) = LocalVideoRepository(
        object : ContentExtractor {
            override suspend fun search(query: String, nextPageToken: String?) =
                search.invoke(query, nextPageToken)
            override suspend fun resolve(url: String): PlaybackPlan = error("unused")
        },
        object : VideoDao() {
            override fun saved() = flowOf(emptyList<VideoRecord>())
            override fun history() = flowOf(emptyList<VideoRecord>())
            override suspend fun find(id: String): VideoRecord? = null
            override suspend fun put(record: VideoRecord) = Unit
            override suspend fun clearSaved(id: String) = Unit
            override suspend fun pruneHistory() = Unit
            override suspend fun deleteUnsaved() = Unit
            override suspend fun clearSavedHistory() = Unit
        },
    )
}
