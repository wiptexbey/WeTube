package dev.PLACEHOLDER.app

import android.content.Context
import android.content.Intent

internal fun restartForPreferences(context: Context) {
    context.startActivity(Intent(context, PreferencesRestartActivity::class.java)
        .putExtra("previousPid", android.os.Process.myPid()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
}
