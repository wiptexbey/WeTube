package dev.PLACEHOLDER.app.media.cache

import androidx.media3.datasource.cache.SimpleCache

interface SimpleCacheProvider {
    fun get(): SimpleCache
}
