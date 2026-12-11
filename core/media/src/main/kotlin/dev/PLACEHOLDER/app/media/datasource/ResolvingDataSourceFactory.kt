package dev.PLACEHOLDER.app.media.datasource

import androidx.media3.datasource.ResolvingDataSource

interface ResolvingDataSourceFactory {
    fun create(): ResolvingDataSource.Factory
}
