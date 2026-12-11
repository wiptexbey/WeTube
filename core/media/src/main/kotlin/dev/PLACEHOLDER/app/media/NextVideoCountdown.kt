package dev.PLACEHOLDER.app.media

import kotlinx.coroutines.delay

internal suspend fun runNextVideoCountdown(valid: () -> Boolean, tick: (Int?) -> Unit, finish: () -> Unit) {
    try {
        for (seconds in 5 downTo 1) {
            if (!valid()) return
            tick(seconds)
            delay(1_000)
        }
        if (valid()) finish()
    } finally { tick(null) }
}

internal fun autoplayAfterUpgrade(defaultApplied: Boolean, saved: Boolean?): Boolean =
    if (!defaultApplied) true else saved ?: true
