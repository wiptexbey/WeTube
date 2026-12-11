package dev.PLACEHOLDER.app

import android.app.Application
import android.content.Context
import coil3.ImageLoader
import coil3.SingletonImageLoader
import coil3.memory.MemoryCache
import coil3.disk.DiskCache
import coil3.disk.directory
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class PlaceholderApplication : Application(), SingletonImageLoader.Factory {
    override fun attachBaseContext(base: Context) { super.attachBaseContext(LanguagePreferences.wrap(base)) }

    override fun onConfigurationChanged(newConfig: android.content.res.Configuration) {
        super.onConfigurationChanged(newConfig)
        LanguagePreferences.install(this)
    }

    override fun onCreate() {
        val process = if (android.os.Build.VERSION.SDK_INT >= 28) getProcessName()
            else getSystemService(android.app.ActivityManager::class.java).runningAppProcesses.orEmpty()
                .firstOrNull { it.pid == android.os.Process.myPid() }?.processName.orEmpty()
        if (process.endsWith(":restart")) return
        super.onCreate()
        LanguagePreferences.install(this)
    }

    @javax.inject.Inject lateinit var recording: dev.PLACEHOLDER.app.data.repository.HistoryRecording

    val avatarImageLoader: ImageLoader by lazy {
        SingletonImageLoader.get(this).newBuilder().diskCache {
            DiskCache.Builder().directory(filesDir.resolve("channel_avatar_cache"))
                .maximumMaxSizeBytes(16L * 1024 * 1024).build()
        }.build()
    }

    override fun newImageLoader(context: Context): ImageLoader = ImageLoader.Builder(context)
        .memoryCache { MemoryCache.Builder().maxSizePercent(context, if ((context.getSystemService(Context.ACTIVITY_SERVICE) as android.app.ActivityManager).isLowRamDevice) 0.10 else 0.18).build() }
        .components {
            add(coil3.intercept.Interceptor { chain ->
                if (recording.incognito.value) chain.withRequest(chain.request.newBuilder()
                    .diskCachePolicy(coil3.request.CachePolicy.DISABLED).build()).proceed()
                else chain.proceed()
            })
        }
        .diskCache {
            DiskCache.Builder()
                .directory(context.cacheDir.resolve("coil3_disk_cache"))
                .maximumMaxSizeBytes(24L * 1024 * 1024)
                .build()
        }
        .build()
}
