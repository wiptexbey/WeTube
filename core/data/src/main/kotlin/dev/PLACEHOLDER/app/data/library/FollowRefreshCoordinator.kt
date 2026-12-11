package dev.PLACEHOLDER.app.data.library

import android.Manifest
import android.app.Notification
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.android.qualifiers.ApplicationContext
import dev.PLACEHOLDER.app.data.download.LibraryWorkerEntryPoint
import dev.PLACEHOLDER.app.database.LibrarySetting
import dev.PLACEHOLDER.app.database.LocalNotificationRecord
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@Singleton
class FollowRefreshCoordinator @Inject constructor(
    @ApplicationContext private val context: Context,
    private val library: LocalLibrary,
) {
    val scheduling = library.dao.observeSetting("channel_updates").map { it == "true" }

    suspend fun enableScheduling(enabled: Boolean = true, unmetered: Boolean = true) {
        library.dao.putSetting(LibrarySetting("channel_updates", enabled.toString()))
        val work = WorkManager.getInstance(context)
        if (!enabled) {
            work.cancelUniqueWork("follow-refresh-periodic")
            return
        }
        val request = PeriodicWorkRequestBuilder<FollowRefreshWorker>(2, TimeUnit.HOURS)
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(
                    if (unmetered) NetworkType.UNMETERED else NetworkType.CONNECTED,
                ).build(),
            )
            .setInputData(workDataOf("notify" to true))
            .build()
        work.enqueueUniquePeriodicWork(
            "follow-refresh-periodic",
            ExistingPeriodicWorkPolicy.UPDATE,
            request,
        )
    }
    fun refreshNow() {
        val request = OneTimeWorkRequestBuilder<FollowRefreshWorker>()
            .setConstraints(
                Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build(),
            )
            .setInputData(workDataOf("notify" to false))
            .build()
        WorkManager.getInstance(
            context,
        ).enqueueUniqueWork("follow-refresh-manual", ExistingWorkPolicy.KEEP, request)
    }
}

class FollowRefreshWorker(context: Context, parameters: WorkerParameters) :
    CoroutineWorker(context, parameters) {
    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val entry = EntryPointAccessors.fromApplication(
            applicationContext,
            LibraryWorkerEntryPoint::class.java,
        )
        val library = entry.library()
        val enabled =
            inputData.getBoolean("notify", false) &&
                library.dao.setting("channel_updates") == "true"
        var failures = 0
        // Least recently checked first keeps work bounded without starving larger local follow lists.
        library.dao.allFollows().sortedBy { it.checkedAt }.take(50).forEach { original ->
            try {
                val page = entry.browse().channelTab(original.channelUrl, "videos")
                val current =
                    library.dao.follow(original.channelUrl)
                        ?: return@forEach
                val known = current.knownVideoIds.split('\n').filter(String::isNotBlank).toSet()
                if (enabled && current.notificationsEnabled && current.checkedAt > 0) {
                    val sound = normalizedFollowSound(library.dao.setting(followSoundKey(current.channelUrl)))
                    page.items.filter { it.id !in known }.take(10).forEach { video ->
                        library.storeVideo(video)
                        val record =
                            LocalNotificationRecord(
                                "${current.channelUrl}:${video.id}",
                                current.channelUrl,
                                video.id,
                                video.title.take(500),
                                System.currentTimeMillis(),
                            )
                        library.dao.putNotification(record)
                        postNotification(record, current.name, sound)
                    }
                }
                library.dao.putFollow(
                    current.copy(
                        checkedAt = System.currentTimeMillis(),
                        knownVideoIds = (
                            page.items.map {
                                it.id
                            } +
                                known
                            ).distinct().take(200).joinToString("\n"),
                    ),
                )
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                failures++
            }
        }
        library.dao.pruneNotifications()
        if (failures > 0 && runAttemptCount < 2) Result.retry() else Result.success()
    }

    private fun postNotification(record: LocalNotificationRecord, channelName: String, sound: String) {
        if (Build.VERSION.SDK_INT >= 33 &&
            applicationContext.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }
        val manager = applicationContext.getSystemService(NotificationManager::class.java)
        if (!manager.areNotificationsEnabled()) return
        val notificationChannel = ensureFollowNotificationChannel(applicationContext, record.channelUrl, channelName, sound)
        val launch = applicationContext.packageManager.getLaunchIntentForPackage(
            applicationContext.packageName,
        )
        val builder = Notification.Builder(applicationContext, notificationChannel)
            .setSmallIcon(android.R.drawable.ic_media_play)
            .setContentTitle(channelName.take(200))
            .setContentText(record.title)
            .setAutoCancel(true)
        if (launch !=
            null
        ) {
            builder.setContentIntent(
                PendingIntent.getActivity(
                    applicationContext,
                    record.id.hashCode(),
                    launch,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                ),
            )
        }
        runCatching { manager.notify(record.id.hashCode(), builder.build()) }
    }
}
