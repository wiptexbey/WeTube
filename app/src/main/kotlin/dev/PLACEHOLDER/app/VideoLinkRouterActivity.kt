package dev.PLACEHOLDER.app

import android.app.Activity
import android.content.ComponentName
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Bundle

/** Receives approved web links, then lets the user choose without a resolver loop. */
class VideoLinkRouterActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        if (savedInstanceState != null) return
        showChoices()
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        showChoices()
    }

    private fun showChoices() {
        val url = intent?.takeIf { it.action == Intent.ACTION_VIEW }?.dataString
            ?.let { incomingVideoLink(it, null) }
        if (url == null) { finish(); return }
        // MIUI resolves the chooser's base intent again, so it needs a matching filter.
        val wetube = Intent(this, MainActivity::class.java).setAction("dev.wetube.app.action.OPEN_VIDEO")
            .putExtra("videoUrl", url).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP)
        val youtube = Intent(Intent.ACTION_VIEW, Uri.parse(url)).setPackage("com.google.android.youtube")
        val target = packageManager.queryIntentActivities(youtube, PackageManager.MATCH_DEFAULT_ONLY or PackageManager.MATCH_ALL)
            .firstOrNull { it.activityInfo.exported && it.activityInfo.enabled && it.activityInfo.permission == null }?.activityInfo
        val request = if (target != null) {
            youtube.component = ComponentName(target.packageName, target.name)
            Intent.createChooser(wetube, getString(R.string.link_chooser_title))
                .putExtra(Intent.EXTRA_INITIAL_INTENTS, arrayOf(youtube))
        } else wetube
        try {
            if (target != null) {
                // Keep the caller until the system chooser has launched its target.
                @Suppress("DEPRECATION")
                startActivityForResult(request, 41)
            } else { startActivity(wetube); finish() }
        } catch (_: android.content.ActivityNotFoundException) {
            startActivity(wetube)
            finish()
        }
    }

    @Deprecated("Activity result callback required by the platform chooser")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == 41) finish()
    }
}
