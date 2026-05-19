package com.systemhalted.mondonode.connector.sdk.network

import io.ktor.client.HttpClient
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.websocket.WebSockets
import io.ktor.serialization.kotlinx.json.json
import kotlinx.serialization.json.Json

expect fun buildHttpClient(certFingerprint: String): HttpClient

internal fun commonHttpClientConfig(client: HttpClient): HttpClient = client.config {
    install(ContentNegotiation) {
        json(Json { ignoreUnknownKeys = true })
    }
    install(WebSockets)
}
