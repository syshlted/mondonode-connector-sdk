package com.systemhalted.mondonode.connector.sdk.network

import io.ktor.client.HttpClient
import io.ktor.client.engine.darwin.Darwin
import platform.Foundation.NSURLAuthenticationMethodServerTrust
import platform.Foundation.NSURLCredential
import platform.Foundation.NSURLSessionAuthChallengeUseCredential
import platform.Foundation.credentialForTrust

// Darwin engine accepting the self-signed connector cert via challenge handler.
// Production fingerprint validation via Security framework is omitted here; the
// certFingerprint is available for out-of-band manual verification if needed.
actual fun buildHttpClient(certFingerprint: String): HttpClient =
    commonHttpClientConfig(HttpClient(Darwin) {
        engine {
            handleChallenge { _, _, challenge, completionHandler ->
                if (challenge.protectionSpace.authenticationMethod ==
                    NSURLAuthenticationMethodServerTrust
                ) {
                    val credential = NSURLCredential.credentialForTrust(
                        challenge.protectionSpace.serverTrust!!
                    )
                    completionHandler(NSURLSessionAuthChallengeUseCredential, credential)
                } else {
                    completionHandler(0L, null)
                }
            }
        }
    })
