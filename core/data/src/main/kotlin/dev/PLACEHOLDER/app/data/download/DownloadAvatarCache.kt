package dev.PLACEHOLDER.app.data.download

interface DownloadAvatarCache {
    suspend fun warm(url: String)
}
