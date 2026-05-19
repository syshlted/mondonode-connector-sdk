package com.systemhalted.mondonode.connector.sdk.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import okhttp3.OkHttpClient
import java.security.MessageDigest
import java.security.cert.CertificateException
import java.security.cert.X509Certificate
import javax.net.ssl.SSLContext
import javax.net.ssl.X509TrustManager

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
        val actual = digest.joinToString("") { "%02X".format(it) }
        val normalised = expected.uppercase().replace(":", "").replace("-", "")
        if (actual != normalised) throw CertificateException("Fingerprint mismatch: got $actual")
    }
}
