package dev.PLACEHOLDER.app.data.repository

import android.content.Context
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

@Singleton
class RecommendationFeedbackStore @Inject constructor(@ApplicationContext context: Context) {
    private val values = MutableStateFlow(emptySet<String>())
    val hidden = values.asStateFlow()
    private val writeLock = Mutex()
    private val preferences = CoroutineScope(Dispatchers.IO).async {
        context.getSharedPreferences("recommendation-feedback", Context.MODE_PRIVATE).also {
            values.value = it.getStringSet("hidden", emptySet()).orEmpty().toSet()
        }
    }

    suspend fun current(): Set<String> {
        preferences.await()
        return values.value
    }

    suspend fun setHidden(key: String, hide: Boolean): Boolean = writeLock.withLock {
        val prefs = preferences.await()
        val keys = if (hide) values.value + key else values.value - key
        if (keys == values.value) return@withLock false
        prefs.edit().putStringSet("hidden", keys).apply()
        values.value = keys
        true
    }

    suspend fun clear() = writeLock.withLock {
        preferences.await().edit().remove("hidden").apply()
        values.value = emptySet()
    }
}
