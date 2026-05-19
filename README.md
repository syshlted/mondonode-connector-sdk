# MondoNode Connector SDK

[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Maven Central](https://img.shields.io/maven-central/v/com.systemhalted.mondonode.connector/mondonode-connector-sdk)](https://central.sonatype.com/artifact/com.systemhalted.mondonode.connector/mondonode-connector-sdk)

Kotlin Multiplatform client library for connecting to a [MondoNode](https://systemhalted.com)
device via the Connector plugin's HTTPS/WSS API.

Targets: **Android**, **Desktop (JVM)**, **iOS**, **WasmJS (browser)**.

---

## Requirements

| Platform | Minimum |
|---|---|
| Android | minSdk 26 (Android 8.0 Oreo) |
| Desktop JVM | JVM 17 |
| iOS | iOS 14+ |
| WasmJS | Modern browser with WebCrypto support |

Kotlin **2.0+**.

---

## Installation

```kotlin
// build.gradle.kts (Android or Desktop/JVM)
dependencies {
    implementation("com.systemhalted.mondonode.connector:mondonode-connector-sdk:<version>")
}
```

For a KMP project, add the dependency in `commonMain`:

```kotlin
// build.gradle.kts (KMP)
kotlin {
    sourceSets {
        commonMain.dependencies {
            implementation("com.systemhalted.mondonode.connector:mondonode-connector-sdk:<version>")
        }
    }
}
```

Replace `<version>` with the latest release from
[Maven Central](https://central.sonatype.com/artifact/com.systemhalted.mondonode.connector/mondonode-connector-sdk).

---

## Android-only setup

On Android, call `MondoNodeConnectorSdk.init(context)` **once** before creating any connector.
The best place is `Application.onCreate()`:

```kotlin
class MyApp : Application() {
    override fun onCreate() {
        super.onCreate()
        MondoNodeConnectorSdk.init(this)
    }
}
```

On all other platforms `init()` is a no-op and may be omitted.

---

## Quick start

### 1. Configure the connection

```kotlin
val config = ConnectorConfig(
    host           = "192.168.1.42",
    port           = 7433,                         // default connector port
    certFingerprint = "AA:BB:CC:...",              // SHA-256 fingerprint of the connector's TLS cert
    clientLabel    = "My Remote Tool",             // shown in the host's approval dialog
    passphrase     = "abc123",                     // single-use pairing secret; null on subsequent connections
)
```

Obtain the `certFingerprint` and the one-time `passphrase` from the MondoNode Connector plugin's
settings screen on the device. The passphrase is burned by the server after a successful verify
step — leave it `null` (or blank) on subsequent connections from the same client key pair.

### 2. Create and authenticate

```kotlin
val connector = MondoNodeConnector.create(config)

when (val state = connector.authenticate()) {
    is AuthState.Authenticated -> println("Token: ${state.token}")
    is AuthState.Pending       -> println("Waiting for device approval — poll and retry")
    is AuthState.Error         -> println("Auth failed: ${state.message}")
    else -> {}
}
```

If the device returns `AuthState.Pending`, the user must approve the connection on the device.
Once approved, call `connector.completeAuthentication()` to finish the flow and obtain a token.

### 3. Make API calls

```kotlin
val response = connector.call(ApiEndpoint.GET_MONITORS)
println("HTTP ${response.statusCode}: ${response.body}")
```

### 4. Stream real-time events over WebSocket

```kotlin
val session = connector.connectEvents(
    onEvent     = { json -> println("Event: $json") },
    onDisconnect = { println("Disconnected") },
)

// session.connect() suspends until the connection closes; launch it in a coroutine:
coroutineScope.launch { session.connect() }
```

### 5. Clean up

```kotlin
connector.close()
```

---

## Authentication flow

The SDK implements a 3-step EC challenge-response protocol:

```
Client                               MondoNode Connector
──────                               ─────────────────────
POST /v1/auth/request (publicKey)  →
                                   ← status: "pending" | "approved" | "rejected"

[if pending: wait for device approval, then:]
POST /v1/auth/challenge (publicKey) →
                                   ← nonce (32-byte base64)

POST /v1/auth/verify (signature)   →
                                   ← bearer token
```

Key material (EC P-256) is generated on first use and persisted per platform:

| Platform | Storage |
|---|---|
| Android | `EncryptedSharedPreferences` (`mn_connector_sdk_keys`) |
| Desktop | `~/.mn_connector_sdk/priv.der.b64` + `pub.der.b64` |
| iOS | `NSUserDefaults` (`mn_sdk_priv` / `mn_sdk_pub`) |
| WasmJS | `localStorage` (`mn_sdk_priv` / `mn_sdk_pub`) |

The same key pair is reused on subsequent connections. To reset and force new key generation,
delete the stored key material for your platform.

---

## REST API endpoints

| Enum constant | Method | Path | Body |
|---|---|---|---|
| `GET_MONITORS` | GET | `/v1/monitors` | — |
| `SET_MONITORS` | PUT | `/v1/monitors` | JSON array of monitor definitions |
| `GET_PLUGINS` | GET | `/v1/plugins` | — |
| `GET_TRANSFORMERS` | GET | `/v1/transformers` | — |
| `GET_ROUTERS` | GET | `/v1/routers` | — |
| `GET_OUTPUTS` | GET | `/v1/outputs` | — |
| `GET_RESULTS` | GET | `/v1/results` | — |
| `GET_STORAGES` | GET | `/v1/storages` | — |
| `GET_PIPELINE` | GET | `/v1/pipeline` | — |
| `PUT_PIPELINE` | PUT | `/v1/pipeline` | JSON `PipelineGraph` |
| `CONFIGURE_PLUGIN` | POST | `/v1/plugins/{pluginId}/configure` | JSON config object |
| `SET_SUBSCRIPTIONS` | PUT | `/v1/subscriptions` | `{"subscriptions":[...]}` |

Calls that require a path parameter pass it as `pathParamValue`:

```kotlin
connector.call(
    endpoint       = ApiEndpoint.CONFIGURE_PLUGIN,
    pathParamValue = "com.systemhalted.mondonode.plugin.icmp",
    body           = """{"interval":"30s"}""",
)
```

All calls require authentication. `connector.call()` throws `IllegalStateException` if
`authenticate()` has not completed successfully.

---

## WebSocket events

`connectEvents` opens a WebSocket to `wss://<host>:<port>/v1/events?token=<bearer>`. The
server pushes JSON event frames as text frames. Frame format is determined by the Connector
plugin's event subscription model; use `SET_SUBSCRIPTIONS` to control which events are delivered.

`onDisconnect` is called once when the connection closes for any reason (clean close, network
error, or server-side disconnect).

---

## TLS / certificate pinning

The Connector plugin uses a self-signed TLS certificate. The SDK pins by SHA-256 fingerprint
rather than relying on system trust anchors:

| Platform | Mechanism |
|---|---|
| Android | Custom `X509TrustManager` (Ktor OkHttp engine; required for ECDHE_ECDSA + HTTP/2) |
| Desktop | Custom `X509TrustManager` (Ktor OkHttp engine; required for ECDHE_ECDSA + HTTP/2) |
| iOS | `NSURLSession` challenge handler (Darwin engine); fingerprint available for out-of-band verification |
| WasmJS | Browser-delegated TLS; user must accept the self-signed cert exception in the browser |

OkHttp is used on Android and Desktop instead of Ktor CIO because CIO's pure-Kotlin TLS only
supports ECDHE_RSA ciphers, and the Connector plugin's server key is EC P-256 (ECDHE_ECDSA).

Provide the fingerprint as a colon-separated uppercase SHA-256 hex string, e.g.
`"AA:BB:CC:DD:..."`. The SDK normalises separators and case before comparing.

---

## Token lifecycle

After `authenticate()` succeeds, the token is stored internally and used automatically by both
`call()` and `connectEvents()`. To adopt a rotated or IAM-scoped token issued by the server later,
call `replaceToken(newToken)` — this does not affect the persisted key pair.

---

## Third-party dependencies

| Library | Version | License |
|---|---|---|
| `io.ktor:ktor-client-core` | 3.x | Apache 2.0 |
| `io.ktor:ktor-client-okhttp` *(Android, Desktop)* | 3.x | Apache 2.0 |
| `io.ktor:ktor-client-darwin` *(iOS)* | 3.x | Apache 2.0 |
| `io.ktor:ktor-client-js` *(WasmJS)* | 3.x | Apache 2.0 |
| `io.ktor:ktor-client-websockets` | 3.x | Apache 2.0 |
| `io.ktor:ktor-client-content-negotiation` | 3.x | Apache 2.0 |
| `io.ktor:ktor-serialization-kotlinx-json` | 3.x | Apache 2.0 |
| `org.jetbrains.kotlinx:kotlinx-serialization-json` | 1.7.x | Apache 2.0 |
| `org.jetbrains.kotlinx:kotlinx-coroutines-core` | 1.9.x | Apache 2.0 |
| `dev.whyoleg.cryptography:cryptography-core` | 0.4.0 | Apache 2.0 |
| `androidx.security:security-crypto` *(Android only)* | 1.1.x | Apache 2.0 |

---

## Example app

See the
[mondonode-connector-example](https://github.com/syshlted/mondonode-connector-example)
repository for a complete, buildable KMP app using this SDK (Android, iOS, Desktop, WasmJS).

---

## License

```
MIT License

Copyright (c) 2025 SystemHalted

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.
```
