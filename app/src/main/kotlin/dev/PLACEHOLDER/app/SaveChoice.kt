package dev.PLACEHOLDER.app

internal fun nextSaveChoice(saved: Boolean, pending: Boolean?): Boolean = !(pending ?: saved)
internal fun settledSaveChoices(pending: Map<String, Boolean>, id: String, applied: Boolean): Map<String, Boolean> =
    if (pending[id] == applied) pending - id else pending
