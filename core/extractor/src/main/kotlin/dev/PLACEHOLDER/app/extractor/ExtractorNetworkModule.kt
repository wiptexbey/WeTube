package dev.PLACEHOLDER.app.extractor

import android.content.Context
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.util.concurrent.TimeUnit
import javax.inject.Named
import javax.inject.Singleton
import okhttp3.Cache
import okhttp3.ConnectionPool
import okhttp3.OkHttpClient

@Module
@InstallIn(SingletonComponent::class)
object ExtractorNetworkModule {
    @Provides @Singleton
    @Named("extractor")
    fun client(@ApplicationContext context: Context): OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(
            15,
            TimeUnit.SECONDS,
        ).readTimeout(20, TimeUnit.SECONDS).callTimeout(45, TimeUnit.SECONDS)
        .connectionPool(ConnectionPool(8, 5, TimeUnit.MINUTES))
        .cache(Cache(context.cacheDir.resolve("extractor-http"), 16L * 1024 * 1024)).build()
}
