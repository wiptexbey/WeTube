package dev.PLACEHOLDER.app.network

import io.ktor.client.HttpClient

interface HttpClientProvider {
    fun create(): HttpClient
}
