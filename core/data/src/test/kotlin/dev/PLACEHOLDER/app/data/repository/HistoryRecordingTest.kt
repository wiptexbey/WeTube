package dev.PLACEHOLDER.app.data.repository

import android.content.SharedPreferences
import java.lang.reflect.Proxy
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class HistoryRecordingTest {
    @Test fun privateSessionBlocksBothHistoriesWithoutPersistingOrChangingPausePreferences() = runBlocking {
        val prefs = preferences()
        val recording = HistoryRecording { prefs }
        recording.setPaused(HistoryKind.WATCH, true)
        recording.setIncognito(true)
        assertFalse(recording.record(HistoryKind.WATCH) { error("private watch leaked") })
        assertFalse(recording.record(HistoryKind.SEARCH) { error("private search leaked") })
        assertFalse(HistoryRecording { prefs }.incognito.value)
        recording.setIncognito(false)
        assertFalse(recording.record(HistoryKind.WATCH) { error("pause was lost") })
        assertTrue(recording.record(HistoryKind.SEARCH) {})
    }

    @Test fun pauseSurvivesReloadAndOnlyBlocksTheSelectedHistory() = runBlocking {
        val prefs = preferences()
        val original = HistoryRecording { prefs }
        original.setPaused(HistoryKind.WATCH, true)
        val reopened = HistoryRecording { prefs }
        val captured = mutableListOf<String>()

        assertFalse(reopened.record(HistoryKind.WATCH) { captured += "paused video" })
        assertTrue(reopened.record(HistoryKind.SEARCH) { captured += "search" })
        reopened.setPaused(HistoryKind.WATCH, false)
        assertTrue(reopened.record(HistoryKind.WATCH) { captured += "video" })

        assertEquals(listOf("search", "video"), captured)
    }

    private fun preferences(): SharedPreferences {
        val values = mutableMapOf<String, Boolean>()
        return proxy(SharedPreferences::class.java) { _, method, args ->
            when (method) {
                "getBoolean" -> values[args[0] as String] ?: args[1]
                "edit" -> proxy(SharedPreferences.Editor::class.java) { editor, operation, supplied ->
                    when (operation) {
                        "putBoolean" -> editor.also { values[supplied[0] as String] = supplied[1] as Boolean }
                        "apply" -> null
                        else -> error("Unexpected editor operation $operation")
                    }
                }
                else -> error("Unexpected preferences operation $method")
            }
        }
    }

    private fun <T> proxy(type: Class<T>, call: (Any, String, Array<out Any?>) -> Any?): T =
        type.cast(Proxy.newProxyInstance(type.classLoader, arrayOf(type)) { target, method, args ->
            call(target, method.name, args.orEmpty())
        })
}
