package dev.PLACEHOLDER.app.feature.search

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.PLACEHOLDER.app.data.repository.HistoryKind
import dev.PLACEHOLDER.app.data.repository.HistoryRecording
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import org.json.JSONArray

@Singleton
class RecentSearchStore @Inject constructor(
    @ApplicationContext context: Context,
    private val recording: HistoryRecording,
) {
    private val values = MutableStateFlow(emptyList<String>())
    val queries = values.asStateFlow()
    private val mutex = Mutex()
    private val preferences = CoroutineScope(Dispatchers.IO).async {
        context.getSharedPreferences("local_search", Context.MODE_PRIVATE).also { prefs ->
            values.value = runCatching {
                val data = JSONArray(prefs.getString("queries", "[]"))
                (0 until data.length().coerceAtMost(20)).map { data.getString(it).take(200) }
                    .filter(String::isNotBlank).distinct()
            }.getOrDefault(emptyList())
        }
    }

    suspend fun record(query: String) {
        recording.record(HistoryKind.SEARCH) { edit { (listOf(query) + it).distinct().take(20) } }
    }

    suspend fun remove(query: String) = edit { values -> values.filterNot { it == query } }

    suspend fun clear() = edit { emptyList() }

    private suspend fun edit(transform: (List<String>) -> List<String>): Unit = withContext(Dispatchers.IO) {
        mutex.withLock {
            val prefs = preferences.await()
            val updated = transform(values.value)
            if (updated != values.value) {
                prefs.edit().putString("queries", JSONArray(updated).toString()).apply()
                values.value = updated
            }
        }
    }
}
