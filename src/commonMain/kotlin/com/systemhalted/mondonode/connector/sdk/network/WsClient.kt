package com.systemhalted.mondonode.connector.sdk.network

import com.systemhalted.mondonode.connector.sdk.model.ConnectorConfig
import com.systemhalted.mondonode.connector.sdk.model.wsUrl
import io.ktor.client.HttpClient
import io.ktor.client.plugins.websocket.webSocket
import io.ktor.websocket.Frame
import io.ktor.websocket.readText
import kotlinx.coroutines.isActive

internal class WsClient(
    private val config: ConnectorConfig,
    private val httpClient: HttpClient,
    private val token: String,
    private val onEvent: (String) -> Unit,
    private val onDisconnect: () -> Unit,
) {
    suspend fun connect() {
        try {
            httpClient.webSocket(config.wsUrl(token)) {
                while (isActive) {
                    val frame = incoming.receive()
                    if (frame is Frame.Text) onEvent(frame.readText())
                }
            }
        } finally {
            onDisconnect()
        }
    }
}
