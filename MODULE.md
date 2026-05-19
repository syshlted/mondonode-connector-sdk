# Module mondonode-connector-sdk

Kotlin Multiplatform client library for connecting to a [MondoNode](https://systemhalted.com)
device via the Connector plugin's HTTPS/WSS API.

Provides everything needed to authenticate with a MondoNode Connector endpoint, call its REST
API, and stream real-time events over WebSocket:

- **Entry point** — `MondoNodeConnector`: create, authenticate, call, stream events.
- **Lifecycle hook** — `MondoNodeConnectorSdk.init(context)`: Android-only initialisation
  (no-op on all other platforms).
- **Configuration** — `ConnectorConfig`: host, port, TLS fingerprint, client label.
- **Auth states** — `AuthState`: sealed class covering `Idle`, `Connecting`, `Pending`,
  `Authenticated`, and `Error` outcomes.
- **REST model** — `ApiEndpoint`: typed enum of all supported endpoints; `ApiResponse`: HTTP
  status + body.
- **Key management** — `KeyManager` + `KeyStorage`: EC P-256 key generation and ECDSA signing,
  persisted per-platform (Android Keystore-backed `EncryptedSharedPreferences`, desktop file,
  iOS `NSUserDefaults`, WasmJS `localStorage`).
- **TLS pinning** — platform `buildHttpClient`: SHA-256 fingerprint pinning on Android/Desktop;
  Darwin challenge handler on iOS; browser-delegated on WasmJS.

## Quick start

Add the dependency in `commonMain` (KMP) or directly (Android/Desktop):

```kotlin
// build.gradle.kts
dependencies {
    implementation("com.systemhalted.mondonode.connector:mondonode-connector-sdk:<version>")
}
```

On Android, initialise once before creating any connector:

```kotlin
// Application.onCreate()
MondoNodeConnectorSdk.init(this)
```

Create, authenticate, and call:

```kotlin
val config = ConnectorConfig(
    host            = "192.168.1.42",
    certFingerprint = "AA:BB:CC:...",
)
val connector = MondoNodeConnector.create(config)

when (val state = connector.authenticate()) {
    is AuthState.Authenticated -> { /* proceed */ }
    is AuthState.Pending       -> { /* wait for device approval, then completeAuthentication() */ }
    is AuthState.Error         -> { /* handle error */ }
    else -> {}
}

val response = connector.call(ApiEndpoint.GET_MONITORS)
```

See the [mondonode-connector-example](https://github.com/systemhalted) repository for a
complete working example app across all supported platforms.

## Package structure

| Package | Contents |
|---|---|
| `com.systemhalted.mondonode.connector.sdk` | `MondoNodeConnector`, `MondoNodeConnectorSdk`, `WsSession` |
| `com.systemhalted.mondonode.connector.sdk.model` | `ConnectorConfig`, `AuthState`, `ApiEndpoint`, `ApiResponse` |
| `com.systemhalted.mondonode.connector.sdk.network` | `KeyManager`, `KeyStorage` (expect/actual); internal HTTP/WS infrastructure |
