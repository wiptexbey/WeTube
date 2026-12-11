package dev.PLACEHOLDER.app.data.repository

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

enum class HistoryKind { WATCH, SEARCH }

@Singleton
class HistoryRecording internal constructor(loadPreferences: () -> SharedPreferences) {
    @Inject constructor(@ApplicationContext context: Context) : this({
        context.getSharedPreferences("history-recording", Context.MODE_PRIVATE)
    })

    private val privateSession = MutableStateFlow(false)
    val incognito = privateSession.asStateFlow()
    suspend fun setIncognito(enabled: Boolean) = mutex.withLock { privateSession.value = enabled }

    private val pausedKinds = MutableStateFlow(emptySet<HistoryKind>())
    val paused = pausedKinds.asStateFlow()
    private val mutex = Mutex()
    private val preferences = CoroutineScope(Dispatchers.IO).async {
        loadPreferences().also { prefs ->
            pausedKinds.value = HistoryKind.entries.filter { prefs.getBoolean(it.name, false) }.toSet()
        }
    }

    suspend fun setPaused(kind: HistoryKind, pause: Boolean) = mutex.withLock {
        preferences.await().edit().putBoolean(kind.name, pause).apply()
        pausedKinds.value = if (pause) pausedKinds.value + kind else pausedKinds.value - kind
    }

    suspend fun record(kind: HistoryKind, write: suspend () -> Unit): Boolean = mutex.withLock {
        preferences.await()
        if (privateSession.value || kind in pausedKinds.value) return@withLock false
        write()
        true
    }
}
