package dev.PLACEHOLDER.app.data.library

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import java.security.MessageDigest
import java.net.URI

fun followSoundKey(url: String): String = "follow_sound:" + url.trim().trimEnd('/')

fun normalizedFollowSound(value: String?): String {
    if (value == null || value == "default") return "default"
    if (value == "silent") return "silent"
    return value.takeIf { it.length <= 2048 && runCatching { URI(it).scheme in setOf("content", "android.resource") }.getOrDefault(false) } ?: "default"
}

fun followNotificationChannelId(url: String, sound: String? = null): String {
    val key = if (sound == null) url.trim().trimEnd('/') else "sound:${normalizedFollowSound(sound)}"
    return "uploads_" + MessageDigest.getInstance("SHA-256").digest(key.toByteArray(Charsets.UTF_8))
        .take(16).joinToString("") { "%02x".format(it.toInt() and 255) }
}

fun ensureFollowNotificationChannel(context: Context, url: String, name: String, sound: String? = null): String {
    val manager = context.getSystemService(NotificationManager::class.java)
    val id = followNotificationChannelId(url, sound)
    if (manager.getNotificationChannel(id) == null) {
        val previous = manager.getNotificationChannel("channel_updates")
        val label = if (sound == null) name.take(100) else if (normalizedFollowSound(sound) == "silent") "Yeni videolar · Sessiz" else "Yeni videolar"
        val channel = NotificationChannel(id, label, previous?.importance ?: NotificationManager.IMPORTANCE_DEFAULT)
        if (sound != null) {
            val tone = normalizedFollowSound(sound)
            val uri = when (tone) { "silent" -> null; "default" -> RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION); else -> Uri.parse(tone) }
            channel.setSound(uri, AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_NOTIFICATION)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION).build())
        } else if (previous != null) {
            channel.setSound(previous.sound, previous.audioAttributes)
            channel.enableVibration(previous.shouldVibrate())
        }
        channel.description = "Bu kanalın yeni video bildirimleri"
        manager.createNotificationChannel(channel)
    }
    return id
}
