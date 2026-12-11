package dev.PLACEHOLDER.app

import android.content.Context
import coil3.request.ImageRequest
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import dev.PLACEHOLDER.app.data.download.DownloadAvatarCache
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DownloadAvatarModule {
    @Provides @Singleton
    fun avatarCache(@ApplicationContext context: Context): DownloadAvatarCache = object : DownloadAvatarCache {
        override suspend fun warm(url: String) {
            val loader = (context.applicationContext as PlaceholderApplication).avatarImageLoader
            loader.execute(ImageRequest.Builder(context).data(url).memoryCacheKey(url).diskCacheKey(url).size(192, 192).build())
        }
    }
}
