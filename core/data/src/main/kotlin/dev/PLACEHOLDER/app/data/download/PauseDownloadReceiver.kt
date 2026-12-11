package dev.PLACEHOLDER.app.data.download

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import dagger.hilt.android.EntryPointAccessors
import java.util.UUID
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class PauseDownloadReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val videoId = intent.getStringExtra("videoId") ?: return
        val workId = intent.data?.schemeSpecificPart?.let {
            runCatching { UUID.fromString(it) }.getOrNull()
        } ?: return
        val application = context.applicationContext
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                EntryPointAccessors.fromApplication(application, LibraryWorkerEntryPoint::class.java)
                    .downloads().pauseFromNotification(videoId, workId)
            } catch (error: Exception) {
                Log.w("WiTubeDownload", "Pause request failed: ${error.javaClass.simpleName}")
            } finally {
                pending.finish()
            }
        }
    }
}
