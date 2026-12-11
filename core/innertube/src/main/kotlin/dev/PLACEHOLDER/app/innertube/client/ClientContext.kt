package dev.PLACEHOLDER.app.innertube.client

import kotlinx.serialization.Serializable

@Serializable
data class ClientContext(
    val clientName: String,
    val clientVersion: String,
    val hl: String,
    val gl: String,
)
