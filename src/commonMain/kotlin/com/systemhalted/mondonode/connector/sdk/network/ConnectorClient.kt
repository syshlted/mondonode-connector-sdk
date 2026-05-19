package com.systemhalted.mondonode.connector.sdk.network

import com.systemhalted.mondonode.connector.sdk.model.ApiEndpoint
import com.systemhalted.mondonode.connector.sdk.model.ConnectorConfig
import com.systemhalted.mondonode.connector.sdk.model.baseUrl
import com.systemhalted.mondonode.connector.sdk.model.resolvePath
import io.ktor.client.HttpClient
import io.ktor.client.request.bearerAuth
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType

data class ApiResponse(val statusCode: Int, val body: String)

internal class ConnectorClient(
    private val config: ConnectorConfig,
    private val httpClient: HttpClient,
    private val token: String,
) {
    suspend fun call(
        endpoint: ApiEndpoint,
        pathParamValue: String = "",
        body: String = "",
    ): ApiResponse {
        val url = config.baseUrl() + endpoint.resolvePath(pathParamValue)
        val response = when (endpoint.method) {
            "GET" -> httpClient.get(url) { bearerAuth(token) }
            "PUT" -> httpClient.put(url) {
                bearerAuth(token)
                contentType(ContentType.Application.Json)
                setBody(body)
            }
            "POST" -> httpClient.post(url) {
                bearerAuth(token)
                contentType(ContentType.Application.Json)
                setBody(body)
            }
            else -> error("Unsupported method: ${endpoint.method}")
        }
        return ApiResponse(response.status.value, response.bodyAsText())
    }
}
