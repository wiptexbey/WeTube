package dev.PLACEHOLDER.app.navigation

internal fun pendingSavedIds(saved: Set<String>, pending: Map<String, Boolean>): Set<String> =
    (saved + pending.filterValues { it }.keys) - pending.filterValues { !it }.keys
