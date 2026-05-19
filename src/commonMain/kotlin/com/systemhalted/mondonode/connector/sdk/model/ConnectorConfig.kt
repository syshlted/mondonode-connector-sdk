package com.systemhalted.mondonode.connector.sdk.model

data class ConnectorConfig(
    val host: String,
    val port: Int = 7433,
    val certFingerprint: String,
    val clientLabel: String = "MondoNode Client",
    /** Single-use pairing passphrase shown on the connector plugin's screen. Required for
     *  first-time pairings; null or blank for returning clients whose public key is already
     *  recorded by the server. Burned by the server after a successful verify step. */
    val passphrase: String? = null,
)

fun ConnectorConfig.baseUrl() = "https://$host:$port"
fun ConnectorConfig.wsUrl(token: String) = "wss://$host:$port/v1/events?token=$token"
