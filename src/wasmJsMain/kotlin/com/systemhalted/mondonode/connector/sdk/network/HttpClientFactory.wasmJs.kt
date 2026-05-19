package com.systemhalted.mondonode.connector.sdk.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.js.Js

// Browser-managed TLS. The user must accept the self-signed cert exception in the
// browser before the SDK can reach the connector endpoint.
actual fun buildHttpClient(certFingerprint: String): HttpClient =
    commonHttpClientConfig(HttpClient(Js))
