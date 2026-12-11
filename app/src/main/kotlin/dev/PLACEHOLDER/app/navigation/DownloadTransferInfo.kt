package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import dev.PLACEHOLDER.app.database.DownloadRecord

internal class TransferRate {
    private var bytes = -1L
    private var time = 0L
    fun sample(value: Long, now: Long): Long {
        if (bytes < 0 || value < bytes || now < time) { bytes = value; time = now; return 0 }
        val elapsed = now - time
        if (elapsed < 250) return 0
        val rate = ((value - bytes).toDouble() * 1_000 / elapsed).toLong().coerceAtLeast(0)
        bytes = value
        time = now
        return rate
    }
}
internal fun remainingDownloadSeconds(bytes: Long, total: Long, rate: Long): Long? =
    if (rate > 0 && total > bytes && bytes >= 0) (total - bytes) / rate + if ((total - bytes) % rate == 0L) 0 else 1 else null

@Composable
internal fun DownloadTransferInfo(download: DownloadRecord) {
    val samples = remember(download.videoId, download.workId) { TransferRate() }
    var rate by remember(download.videoId) { mutableLongStateOf(0) }
    LaunchedEffect(download.downloadedBytes, download.state, download.workId) {
        rate = if (download.state == "RUNNING") samples.sample(download.downloadedBytes, android.os.SystemClock.elapsedRealtime()) else 0
    }
    if (rate > 0 && download.state == "RUNNING") {
        val seconds = remainingDownloadSeconds(download.downloadedBytes, download.totalBytes, rate)
        Text(tr("ui_c88d57db936e").format(rate / 1048576.0) + (seconds?.let { tr("ui_d43fd6372d74", it / 60, it % 60) } ?: ""),
            style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
