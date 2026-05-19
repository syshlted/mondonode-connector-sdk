package com.systemhalted.mondonode.connector.sdk.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import okhttp3.OkHttpClient
import java.security.MessageDigest
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.X509TrustManager

// OkHttp is used instead of CIO because CIO's pure-Kotlin TLS stack only supports ECDHE_RSA
// cipher suites. The MondoNode Connector plugin uses an EC server key, which requires
// ECDHE_ECDSA. OkHttp delegates to the platform TLS stack, which supports both.
// HTTP/2 is also supported by OkHttp out of the box.
actual fun buildHttpClient(certFingerprint: String): HttpClient {
    val trustManager = FingerprintTrustManager(certFingerprint)
    val sslContext = SSLContext.getInstance("TLS").apply {
        init(null, arrayOf(trustManager), null)
    }
    return commonHttpClientConfig(HttpClient(OkHttp) {
        engine {
            preconfigured = OkHttpClient.Builder()
                .sslSocketFactory(sslContext.socketFactory, trustManager)
                .hostnameVerifier { _, _ -> true }
                .build()
        }
    })
}

private class FingerprintTrustManager(private val expected: String) : X509TrustManager {
    override fun getAcceptedIssuers(): Array<X509Certificate> = emptyArray()
    override fun checkClientTrusted(chain: Array<X509Certificate>?, authType: String?) {}
    override fun checkServerTrusted(chain: Array<X509Certificate>?, authType: String?) {
        if (expected.isBlank()) return  // no fingerprint configured → opportunistic TLS
        val cert = chain?.firstOrNull() ?: throw CertificateException("No certificate")
        val digest = MessageDigest.getInstance("SHA-256").digest(cert.encoded)
        // Strip separators from both sides before comparing so we handle all three formats
        // the connector plugin and editor may produce: plain hex, colon-separated, hyphen-separated.
        val actual = digest.joinToString("") { "%02X".format(it) }
        val normalised = expected.uppercase().replace(":", "").replace("-", "")
        if (actual != normalised) throw CertificateException("Fingerprint mismatch: got $actual")
    }
}
