package dev.PLACEHOLDER.app.ui.component

import kotlinx.coroutines.*
import kotlinx.coroutines.test.*
import org.junit.Assert.*
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class InitialCoverBatchTest {
    @Test fun firstPairStartsTogetherAndReleasesOnlyWhenBothFinish() = runTest {
        val first = CompletableDeferred<Unit>()
        val second = CompletableDeferred<Unit>()
        val started = mutableListOf<String>()
        val batch = async {
            prepareInitialCovers(listOf("a", "b", "c")) {
                started += it
                if (it == "a") first.await() else second.await()
            }
        }
        runCurrent()
        assertEquals(listOf("a", "b"), started)
        first.complete(Unit)
        runCurrent()
        assertFalse(batch.isCompleted)
        second.complete(Unit)
        batch.await()
        assertTrue(batch.isCompleted)
    }
}
