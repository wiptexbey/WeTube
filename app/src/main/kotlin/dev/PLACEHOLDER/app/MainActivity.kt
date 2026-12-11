package dev.PLACEHOLDER.app

import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.createLifecycleAwareWindowRecomposer
import dagger.hilt.android.AndroidEntryPoint
import dev.PLACEHOLDER.app.designsystem.theme.AppTheme
import dev.PLACEHOLDER.app.media.PlaybackConnection
import dev.PLACEHOLDER.app.navigation.AppNavHost
import dev.PLACEHOLDER.app.navigation.Appearance
import dev.PLACEHOLDER.app.navigation.LocalButtonAppearance
import dev.PLACEHOLDER.app.navigation.ProvidePlaybackVideoSurface
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var playback: PlaybackConnection
    private val account by viewModels<AccountViewModel>()
    private var accountRequest by mutableIntStateOf(0)
    private var playerRequest by mutableIntStateOf(0)
    private var homeRefreshRequest by mutableIntStateOf(1)
    private var externalVideoUrl by mutableStateOf<String?>(null)
    private val appearanceStore by lazy { getSharedPreferences("appearance", MODE_PRIVATE) }
    private var appearance by mutableStateOf(Appearance())
    private var prepareOnLaunch = false
    private var enteredPip = false

    override fun attachBaseContext(base: android.content.Context) {
        super.attachBaseContext(LanguagePreferences.wrap(base))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val animateLaunch = coldLaunchAvailable.compareAndSet(true, false) && savedInstanceState == null
        if (Build.VERSION.SDK_INT >= 31) splashScreen.setOnExitAnimationListener { it.remove() }
        LanguagePreferences.install(this)
        appearance = Appearance.read(appearanceStore)
        val potatoMode = getSharedPreferences("performance", MODE_PRIVATE).getBoolean("potato", false)
        handleIntent(intent)
        prepareOnLaunch = savedInstanceState == null && playerRequest == 0 && accountRequest == 0 && playback.status.value.video == null
        enableEdgeToEdge()
        val parent = if (potatoMode) window.decorView.createLifecycleAwareWindowRecomposer(
            coroutineContext = object : androidx.compose.ui.MotionDurationScale { override val scaleFactor = 0f },
            lifecycle = lifecycle) else null
        setContent(parent = parent) {
            val localizedContext = androidx.compose.runtime.remember(languageRevision) {
                android.view.ContextThemeWrapper(this@MainActivity, R.style.Theme_Placeholder).apply {
                    applyOverrideConfiguration(LanguagePreferences.wrap(this@MainActivity).resources.configuration)
                }
            }
            CompositionLocalProvider(androidx.compose.ui.platform.LocalContext provides localizedContext,
                androidx.compose.ui.platform.LocalConfiguration provides localizedContext.resources.configuration) {
            AppTheme(appearance.theme, appearance.accentColor, appearance.backgroundTint, appearance.amoled) {
                CompositionLocalProvider(LocalButtonAppearance provides appearance) {
                    ProvidePlaybackVideoSurface(playback) {
                    LaunchReveal(animateLaunch, appearance.logoColor,
                        appearance.launchBackground) {
                    AppNavHost(
                        playerRequest = playerRequest, externalVideoUrl = externalVideoUrl,
                        account = account, accountRequest = accountRequest,
                        startupPreparing = prepareOnLaunch,
                        homeRefreshRequest = homeRefreshRequest,
                        appearance = appearance,
                        reopenApp = {
                            startActivity(Intent(this@MainActivity, MainActivity::class.java)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
                        },
                        onAppearanceChange = {
                            appearance = it
                            it.write(appearanceStore)
                        },
                    )
                    }
                    }
                }
            }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIntent(intent)
    }

    private var languageRevision by mutableIntStateOf(0)
    fun applyLanguageChoice() { LanguagePreferences.install(this); languageRevision++ }

    private fun handleIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW && intent.data?.let(account::receive) == true) {
            accountRequest++
            setIntent(Intent(this@MainActivity, MainActivity::class.java))
            return
        }
        val supplied =
            intent?.getStringExtra("videoUrl")
                ?: if (intent?.action ==
                    Intent.ACTION_SEND
                ) {
                    intent.getCharSequenceExtra(Intent.EXTRA_TEXT)?.toString()
                } else {
                    null
                }
        val url = incomingVideoLink(intent?.takeIf { it.action == Intent.ACTION_VIEW }?.dataString, supplied)
        if (url != null || intent?.getBooleanExtra("open_player", false) == true) {
            externalVideoUrl = url
            playerRequest++
            setIntent(Intent(this, MainActivity::class.java))
        }
    }

    override fun onStart() {
        super.onStart()
        playback.setInBackground(false)
    }

    override fun onStop() {
        pauseDismissedPipIfNeeded()
        if (!externalNavigation) playback.setInBackground(!isInPictureInPictureMode)
        super.onStop()
    }

    private fun pauseDismissedPipIfNeeded() {
        if (shouldPauseDismissedPip(enteredPip,
                getSystemService(android.os.PowerManager::class.java)?.isInteractive != false, isChangingConfigurations)) {
            enteredPip = false
            playback.dismissPictureInPicture()
        }
    }

    private var externalNavigation = false

    fun openExternal(intent: Intent) {
        externalNavigation = true
        try { startActivity(intent) } catch (error: RuntimeException) { externalNavigation = false; throw error }
    }

    override fun onResume() {
        super.onResume()
        externalNavigation = false
        if (!isInPictureInPictureMode) enteredPip = false
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (!externalNavigation && playback.status.value.playing &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            val ratio = playback.status.value.aspectRatio.coerceIn(0.42f, 2.39f)
            val params = PictureInPictureParams.Builder().setAspectRatio(
                Rational((ratio * 1_000).toInt(), 1_000),
            )
            if (Build.VERSION.SDK_INT >= 31) params.setSeamlessResizeEnabled(true)
            runCatching { enterPictureInPictureMode(params.build()) }
        }
    }

    override fun onPictureInPictureModeChanged(inPip: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(inPip, newConfig)
        if (inPip) enteredPip = true
        playback.setPictureInPicture(inPip)
        if (!inPip) {
            if (!lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) pauseDismissedPipIfNeeded()
            playback.setInBackground(
                !lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED),
            )
        }
    }
}

private val coldLaunchAvailable = java.util.concurrent.atomic.AtomicBoolean(true)

internal fun shouldPauseDismissedPip(enteredPip: Boolean, interactive: Boolean, changingConfiguration: Boolean): Boolean =
    enteredPip && interactive && !changingConfiguration
