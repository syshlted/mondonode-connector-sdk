package com.systemhalted.mondonode.connector.sdk.network

import com.systemhalted.mondonode.connector.sdk.model.AuthState
import com.systemhalted.mondonode.connector.sdk.model.ConnectorConfig
import com.systemhalted.mondonode.connector.sdk.model.baseUrl
import io.ktor.client.HttpClient
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalEncodingApi::class)
internal suspend fun performAuth(
    config: ConnectorConfig,
    client: HttpClient,
    keyManager: KeyManager,
): AuthState {
    val publicKeyBase64 = keyManager.getOrCreatePublicKeyBase64()
    val base = config.baseUrl()

    val passphraseField = config.passphrase
        ?.takeIf { it.isNotBlank() }
        ?.let { ""","passphrase":"$it"""" }
        ?: ""
    val requestResp = client.post("$base/v1/auth/request") {
        contentType(ContentType.Application.Json)
        setBody("""{"publicKey":"$publicKeyBase64","label":"${config.clientLabel}"$passphraseField}""")
    }
    if (!requestResp.status.isSuccess() && requestResp.status.value != 202) {
        return AuthState.Error("Auth request failed: ${requestResp.status}")
    }
    val requestJson = Json.parseToJsonElement(requestResp.bodyAsText()).jsonObject
    return when (requestJson["status"]?.jsonPrimitive?.content) {
        "rejected" -> AuthState.Error("Rejected by host")
        "pending" -> AuthState.Pending
        "approved" -> completeAuth(config, client, keyManager, publicKeyBase64)
        else -> AuthState.Error("Unexpected status in auth response")
    }
}

@OptIn(ExperimentalEncodingApi::class)
internal suspend fun completeAuth(
    config: ConnectorConfig,
    client: HttpClient,
    keyManager: KeyManager,
    publicKeyBase64: String,
): AuthState {
    val base = config.baseUrl()

    val challengeResp = client.post("$base/v1/auth/challenge") {
        contentType(ContentType.Application.Json)
        setBody("""{"publicKey":"$publicKeyBase64"}""")
    }
    if (!challengeResp.status.isSuccess()) {
        return AuthState.Error("Challenge failed: ${challengeResp.status}")
    }
    val nonce = Json.parseToJsonElement(challengeResp.bodyAsText())
        .jsonObject["nonce"]?.jsonPrimitive?.content
        ?: return AuthState.Error("Missing nonce in challenge response")

    val nonceBytes = Base64.decode(nonce)
    val signature = keyManager.sign(nonceBytes)
    val signatureBase64 = Base64.encode(signature)

    val verifyResp = client.post("$base/v1/auth/verify") {
        contentType(ContentType.Application.Json)
        setBody("""{"publicKey":"$publicKeyBase64","signature":"$signatureBase64"}""")
    }
    if (!verifyResp.status.isSuccess()) {
        return AuthState.Error("Signature verification failed: ${verifyResp.status}")
    }
    val token = Json.parseToJsonElement(verifyResp.bodyAsText())
        .jsonObject["token"]?.jsonPrimitive?.content
        ?: return AuthState.Error("Missing token in verify response")

    return AuthState.Authenticated(token, config)
}
