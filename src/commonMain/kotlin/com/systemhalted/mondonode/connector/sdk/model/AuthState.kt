package com.systemhalted.mondonode.connector.sdk.model

sealed class AuthState {
    data object Idle : AuthState()
    data object Connecting : AuthState()
    data object Pending : AuthState()
    data class Authenticated(val token: String, val config: ConnectorConfig) : AuthState()
    data class Error(val message: String) : AuthState()
}
