package com.systemhalted.mondonode.connector.sdk.model

enum class ApiEndpoint(
    val label: String,
    val method: String,
    val path: String,
    val hasBody: Boolean = false,
    val pathParam: String? = null,
    val defaultBody: String = "",
) {
    GET_MONITORS("GET /v1/monitors", "GET", "/v1/monitors"),
    SET_MONITORS("PUT /v1/monitors", "PUT", "/v1/monitors", hasBody = true, defaultBody = "[]"),
    GET_PLUGINS("GET /v1/plugins", "GET", "/v1/plugins"),
    GET_TRANSFORMERS("GET /v1/transformers", "GET", "/v1/transformers"),
    GET_ROUTERS("GET /v1/routers", "GET", "/v1/routers"),
    GET_OUTPUTS("GET /v1/outputs", "GET", "/v1/outputs"),
    GET_RESULTS("GET /v1/results", "GET", "/v1/results"),
    GET_STORAGES("GET /v1/storages", "GET", "/v1/storages"),
    GET_PIPELINE("GET /v1/pipeline", "GET", "/v1/pipeline"),
    PUT_PIPELINE("PUT /v1/pipeline", "PUT", "/v1/pipeline", hasBody = true, defaultBody = "{}"),
    CONFIGURE_PLUGIN(
        "POST /v1/plugins/{pluginId}/configure", "POST",
        "/v1/plugins/{pluginId}/configure", hasBody = true, pathParam = "pluginId",
        defaultBody = "{}",
    ),
    SET_SUBSCRIPTIONS(
        "PUT /v1/subscriptions", "PUT", "/v1/subscriptions", hasBody = true,
        defaultBody = """{"subscriptions":[]}""",
    ),
}

fun ApiEndpoint.resolvePath(pathParamValue: String): String =
    if (pathParam != null) path.replace("{$pathParam}", pathParamValue) else path
