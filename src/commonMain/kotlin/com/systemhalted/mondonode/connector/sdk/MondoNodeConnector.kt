package com.systemhalted.mondonode.connector.sdk

import com.systemhalted.mondonode.connector.sdk.model.ApiEndpoint
import com.systemhalted.mondonode.connector.sdk.model.AuthState
import com.systemhalted.mondonode.connector.sdk.model.ConnectorConfig
import com.systemhalted.mondonode.connector.sdk.network.ApiResponse
import com.systemhalted.mondonode.connector.sdk.network.ConnectorClient
import com.systemhalted.mondonode.connector.sdk.network.KeyManager
import com.systemhalted.mondonode.connector.sdk.network.KeyStorage
import com.systemhalted.mondonode.connector.sdk.network.WsClient
import com.systemhalted.mondonode.connector.sdk.network.buildHttpClient
import com.systemhalted.mondonode.connector.sdk.network.completeAuth
import com.systemhalted.mondonode.connector.sdk.network.performAuth
import io.ktor.client.HttpClient

/**
 * Entry point for connecting to a MondoNode device via the Connector plugin.
 *
 * Create with [MondoNodeConnector.create], call [authenticate] to run the
 * 3-step EC auth flow, then use [call] and [connectEvents] with the shared token.
 *
 * [replaceToken] is provided as an IAM hook: if the server later issues a
 * scoped or rotated token, supply it here without rebuilding the connector.
 */
class MondoNodeConnector private constructor(
    val config: ConnectorConfig,
    private val httpClient: HttpClient,
    private val keyManager: KeyManager,
) {
    private var _token: String? = null

    /** The bearer token in use, or null if not yet authenticated. */
    val token: String? get() = _token

    companion object {
        fun create(config: ConnectorConfig): MondoNodeConnector {
            val client = buildHttpClient(config.certFingerprint)
            val keyManager = KeyManager(KeyStorage())
            return MondoNodeConnector(config, client, keyManager)
        }
    }

    /**
     * Run the full 3-step auth flow (register → pending/approved → challenge → verify).
     * Returns [AuthState.Authenticated] on success, [AuthState.Pending] if the device
     * is waiting for user approval, or [AuthState.Error] on failure.
     * On success the token is stored internally and shared by [call] and [connectEvents].
     */
    suspend fun authenticate(): AuthState {
        val result = performAuth(config, httpClient, keyManager)
        if (result is AuthState.Authenticated) _token = result.token
        return result
    }

    /**
     * Complete auth after the device approves a previously pending registration.
     * Call this when polling determines the device has moved from pending to approved.
     */
    suspend fun completeAuthentication(): AuthState {
        val pubKey = keyManager.getOrCreatePublicKeyBase64()
        val result = completeAuth(config, httpClient, keyManager, pubKey)
        if (result is AuthState.Authenticated) _token = result.token
        return result
    }

    /**
     * Make an authenticated REST call. Throws [IllegalStateException] if not authenticated.
     */
    suspend fun call(
        endpoint: ApiEndpoint,
        pathParamValue: String = "",
        body: String = "",
    ): ApiResponse {
        val tok = _token ?: error("Not authenticated — call authenticate() first")
        return ConnectorClient(config, httpClient, tok).call(endpoint, pathParamValue, body)
    }

    /**
     * Open a WebSocket event stream. The returned [WsSession] must be launched in a
     * coroutine; it suspends until the connection closes.
     * Throws [IllegalStateException] if not authenticated.
     *
     * The same token shared with [call] is used, so IAM scope applies equally.
     */
    fun connectEvents(onEvent: (String) -> Unit, onDisconnect: () -> Unit): WsSession {
        val tok = _token ?: error("Not authenticated — call authenticate() first")
        val wsClient = WsClient(config, httpClient, tok, onEvent, onDisconnect)
        return WsSession(wsClient)
    }

    /**
     * Replace the bearer token without rebuilding the connector.
     * Use this to adopt a rotated or IAM-scoped token issued by the server.
     */
    fun replaceToken(newToken: String) { _token = newToken }

    fun close() = httpClient.close()
}

/** Thin wrapper around [WsClient] so callers don't need to import internal types. */
class WsSession internal constructor(private val client: WsClient) {
    suspend fun connect() = client.connect()
}
