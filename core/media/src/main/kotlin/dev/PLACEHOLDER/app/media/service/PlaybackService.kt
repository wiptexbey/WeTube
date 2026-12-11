package dev.PLACEHOLDER.app.media.service

import dev.PLACEHOLDER.app.common.UiText.text as tr
import android.app.PendingIntent
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.util.Base64
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.upstream.DefaultBandwidthMeter
import androidx.media3.session.CommandButton
import androidx.media3.session.DefaultMediaNotificationProvider
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import androidx.media3.session.SessionCommand
import androidx.media3.session.SessionResult
import com.google.common.util.concurrent.Futures
import com.google.common.util.concurrent.ListenableFuture
import dagger.hilt.android.AndroidEntryPoint
import dev.PLACEHOLDER.app.media.LocalDash
import dev.PLACEHOLDER.app.media.OfflineFiles
import dev.PLACEHOLDER.app.media.PlaybackQueue
import dev.PLACEHOLDER.app.media.cache.ShortPlaybackCache
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

@AndroidEntryPoint
@UnstableApi
class PlaybackService : MediaSessionService() {
    @Inject lateinit var queue: PlaybackQueue
    @Inject lateinit var shortCache: ShortPlaybackCache
    private var session: MediaSession? = null
    private val maintenance = CoroutineScope(Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        maintenance.launch {
            shortCache.pruneExpired()
            val oldCache = cacheDir.resolve("video-streams")
            if (oldCache.isDirectory) {
                runCatching {
                    SimpleCache.delete(oldCache, StandaloneDatabaseProvider(this@PlaybackService))
                }
            }
        }
        val client = OkHttpClient.Builder().connectTimeout(
            10,
            TimeUnit.SECONDS,
        ).readTimeout(15, TimeUnit.SECONDS)
            .connectionPool(okhttp3.ConnectionPool(8, 5, TimeUnit.MINUTES)).build()
        val data = DefaultDataSource.Factory(
            this,
            OkHttpDataSource.Factory(client).setUserAgent("Mozilla/5.0"),
        )
        val base = DefaultMediaSourceFactory(data).setSubtitleParserFactory(dev.PLACEHOLDER.app.media.CaptionParserFactory())
        val shorts = DefaultMediaSourceFactory(shortCache.playback(data)).setSubtitleParserFactory(dev.PLACEHOLDER.app.media.CaptionParserFactory())
        val sources = object : MediaSource.Factory by base {
            override fun createMediaSource(mediaItem: MediaItem): MediaSource {
                val uri = mediaItem.localConfiguration?.uri ?: error("Missing media URI")
                require(allowedUri(uri))
                val dash = mediaItem.localConfiguration?.tag as? LocalDash
                if (dash != null) {
                    val payload = Base64.encodeToString(dash.manifest.toByteArray(), Base64.NO_WRAP)
                    return base.createMediaSource(
                        mediaItem.buildUpon().setUri("data:application/dash+xml;base64,$payload")
                            .build(),
                    )
                }
                val factory = if (mediaItem.mediaMetadata.extras?.getBoolean("short_cache") == true &&
                    uri.scheme == "https"
                ) shorts else base
                val main = factory.createMediaSource(mediaItem)
                val audio = mediaItem.mediaMetadata.extras?.getString("audio_url") ?: return main
                require(Uri.parse(audio).scheme == "https")
                return MergingMediaSource(main, factory.createMediaSource(MediaItem.fromUri(audio)))
            }
        }
        val lowRam = getSystemService(android.app.ActivityManager::class.java)?.isLowRamDevice == true
        val memoryClass = getSystemService(android.app.ActivityManager::class.java)?.memoryClass ?: 128
        val buffer = dev.PLACEHOLDER.app.media.streamingBufferPolicy(lowRam, memoryClass)
        val loadControl = DefaultLoadControl.Builder()
            .setBufferDurationsMsForStreaming(buffer.minMs, buffer.maxMs, buffer.startMs, buffer.rebufferMs)
            .setTargetBufferBytes(buffer.bytes)
            .setPrioritizeTimeOverSizeThresholds(false)
            .build()
        val bandwidth = DefaultBandwidthMeter.Builder(this)
            .setInitialBitrateEstimate(C.NETWORK_TYPE_WIFI, 5_000_000L)
            .build()
        val player = ExoPlayer.Builder(
            this,
            androidx.media3.exoplayer.DefaultRenderersFactory(this).setEnableDecoderFallback(true),
        ).setTrackSelector(androidx.media3.exoplayer.trackselection.DefaultTrackSelector(this,
            androidx.media3.exoplayer.trackselection.AdaptiveTrackSelection.Factory(2_500, 15_000, 5_000, 1920, 1920, .75f)))
            .setMediaSourceFactory(sources).setLoadControl(loadControl).setBandwidthMeter(bandwidth)
            .setSeekBackIncrementMs(10_000).setSeekForwardIncrementMs(10_000).build().apply {
                setAudioAttributes(
                    AudioAttributes.Builder().setUsage(
                        C.USAGE_MEDIA,
                    ).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
                    true,
                )
                setHandleAudioBecomingNoisy(true)
                setWakeMode(C.WAKE_MODE_LOCAL)
            }
        queue.attach(player, bandwidth)
        val sessionPlayer = object : ForwardingPlayer(player) {
            override fun getAvailableCommands(): Player.Commands =
                super.getAvailableCommands().buildUpon()
                    .add(Player.COMMAND_SEEK_TO_NEXT).add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                    .add(
                        Player.COMMAND_SEEK_TO_PREVIOUS,
                    ).add(Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM).build()
            override fun isCommandAvailable(command: Int): Boolean =
                availableCommands.contains(command)
            override fun seekToNext() = queue.next()
            override fun seekToNextMediaItem() = queue.next()
            override fun seekToPrevious() = queue.previous()
            override fun seekToPreviousMediaItem() = queue.previous()
        }
        val builder = MediaSession.Builder(
            this,
            sessionPlayer,
        ).setCallback(object : MediaSession.Callback {
            override fun onConnect(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
            ): MediaSession.ConnectionResult {
                if (!trusted(controller)) return MediaSession.ConnectionResult.reject()
                val commands = MediaSession.ConnectionResult.DEFAULT_SESSION_COMMANDS.buildUpon()
                    .add(
                        SessionCommand(BACK, Bundle.EMPTY),
                    ).add(SessionCommand(FORWARD, Bundle.EMPTY))
                    .add(
                        SessionCommand(PREVIOUS, Bundle.EMPTY),
                    ).add(SessionCommand(NEXT, Bundle.EMPTY)).build()
                val playerCommands =
                    MediaSession.ConnectionResult.DEFAULT_PLAYER_COMMANDS.buildUpon()
                if (!ownController(controller)) {
                    playerCommands.remove(
                        Player.COMMAND_CHANGE_MEDIA_ITEMS,
                    ).remove(Player.COMMAND_SET_MEDIA_ITEM)
                }
                return MediaSession.ConnectionResult.AcceptedResultBuilder(session)
                    .setAvailableSessionCommands(
                        commands,
                    ).setAvailablePlayerCommands(playerCommands.build()).build()
            }

            override fun onCustomCommand(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                command: SessionCommand,
                args: Bundle,
            ): ListenableFuture<SessionResult> {
                if (!trusted(
                        controller,
                    )
                ) {
                    return Futures.immediateFuture(
                        SessionResult(SessionResult.RESULT_ERROR_PERMISSION_DENIED),
                    )
                }
                when (command.customAction) {
                    BACK -> player.seekBack()

                    FORWARD -> player.seekForward()

                    PREVIOUS -> queue.previous()

                    NEXT -> queue.next()

                    else -> return Futures.immediateFuture(
                        SessionResult(SessionResult.RESULT_ERROR_NOT_SUPPORTED),
                    )
                }
                return Futures.immediateFuture(SessionResult(SessionResult.RESULT_SUCCESS))
            }

            override fun onAddMediaItems(
                session: MediaSession,
                controller: MediaSession.ControllerInfo,
                mediaItems: MutableList<MediaItem>,
            ): ListenableFuture<MutableList<MediaItem>> {
                if (!ownController(controller)) return Futures.immediateFuture(mutableListOf())
                return Futures.immediateFuture(
                    mediaItems.mapNotNull { item ->
                        val uri = item.requestMetadata.mediaUri ?: item.localConfiguration?.uri
                        uri?.takeIf(::allowedUri)?.let { item.buildUpon().setUri(it).build() }
                    }.toMutableList(),
                )
            }
        })
        packageManager.getLaunchIntentForPackage(packageName)?.let { intent ->
            builder.setSessionActivity(
                PendingIntent.getActivity(
                    this,
                    0,
                    intent.putExtra("open_player", true).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                    PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
                ),
            )
        }
        session = builder.build().apply {
            setMediaButtonPreferences(
                listOf(
                    commandButton(CommandButton.ICON_PREVIOUS, tr("ui_d24654414297"), PREVIOUS),
                    commandButton(CommandButton.ICON_NEXT, tr("ui_4e654c0c34d1"), NEXT),
                ),
            )
        }
        setMediaNotificationProvider(
            DefaultMediaNotificationProvider.Builder(this).build().apply {
                setSmallIcon(android.R.drawable.ic_media_play)
            },
        )
    }

    private fun commandButton(icon: Int, title: String, action: String): CommandButton =
        CommandButton.Builder(
            icon,
        ).setDisplayName(title).setSessionCommand(SessionCommand(action, Bundle.EMPTY)).build()
    private fun ownController(controller: MediaSession.ControllerInfo): Boolean =
        controller.packageName == packageName && controller.isPackageNameVerified
    private fun trusted(controller: MediaSession.ControllerInfo): Boolean =
        ownController(controller) || controller.isTrusted
    private fun allowedUri(uri: Uri): Boolean = uri.scheme == "https" ||
        (
            uri.scheme == "file" &&
                uri.path?.let { OfflineFiles.resolve(File(filesDir, "downloads"), it) } != null
            )
    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? =
        session.takeIf { trusted(controllerInfo) }
    override fun onTaskRemoved(rootIntent: Intent?) {
        if (session?.player?.playWhenReady != true && !queue.holdsDismissedPip) stopSelf()
        super.onTaskRemoved(rootIntent)
    }
    override fun onDestroy() {
        queue.detach()
        session?.run {
            player.release()
            release()
        }
        session = null
        maintenance.cancel()
        super.onDestroy()
    }
    private companion object {
        const val BACK = "witube.seek_back"
        const val FORWARD = "witube.seek_forward"
        const val PREVIOUS = "witube.queue_previous"
        const val NEXT = "witube.queue_next"
    }
}
