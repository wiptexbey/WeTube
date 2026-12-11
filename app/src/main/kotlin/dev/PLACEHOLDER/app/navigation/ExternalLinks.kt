package dev.PLACEHOLDER.app.navigation

import dev.PLACEHOLDER.app.common.UiText.text as tr
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import dev.PLACEHOLDER.app.MainActivity

internal fun Context.openExternalSafely(intent: Intent) {
    var target: Context = this
    while (target is ContextWrapper && target !is Activity) target = target.baseContext
    try {
        if (target is MainActivity) target.openExternal(intent)
        else startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (_: android.content.ActivityNotFoundException) {
        android.widget.Toast.makeText(this, tr("ui_01608537c636"), android.widget.Toast.LENGTH_SHORT).show()
    } catch (_: SecurityException) {
        android.widget.Toast.makeText(this, tr("ui_617e1d1a67c6"), android.widget.Toast.LENGTH_SHORT).show()
    }
}

internal fun Context.openWebLink(url: String) {
    descriptionTarget(url)?.let { ExternalLinkRequest.url = it }
}
