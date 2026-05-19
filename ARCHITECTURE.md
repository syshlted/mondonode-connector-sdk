# mondonode-connector-sdk — Architecture

KMP client SDK for the `mondonode-plugin-connector` REST/WS API. Targets: Android, Desktop (JVM), iOS, WasmJS. Published to Maven Central as `com.systemhalted.mondonode.connector:mondonode-connector-sdk`. Does not depend on `mondonode-sdk`.

## 1. Public API Surface

```mermaid
classDiagram
    direction TB

    class MondoNodeConnector {
        <<commonMain · facade>>
        +authenticate() AuthState
        +completeAuthentication() AuthState
        +call(endpoint ApiEndpoint) ApiResponse
        +connectEvents(onEvent, onDisconnect) WsSession
        +replaceToken(newToken)
        +close()
        note: create via MondoNodeConnector.create(config)
    }

    class MondoNodeConnectorSdk {
        <<commonMain · singleton>>
        +init(context) [Android only]
        note: must be called once before create() on Android
        note: wires Context for EncryptedSharedPreferences
    }

    class ConnectorConfig {
        <<commonMain · data class>>
        +host String
        +port Int
        +certFingerprint String
        +clientLabel String
        +passphrase String
    }

    class AuthState {
        <<commonMain · sealed>>
    }
    class Idle
    class Connecting
    class Pending
    class Authenticated {
        +token String
        +config ConnectorConfig
    }
    class Error {
        +message String
    }

    class ApiEndpoint {
        <<commonMain · enum>>
        GET_MONITORS
        SET_MONITORS
        GET_PIPELINE
        PUT_PIPELINE
        GET_PLUGINS
        GET_TRANSFORMERS
        GET_ROUTERS
        GET_OUTPUTS
        GET_STORAGES
        GET_RESULTS
        CONFIGURE_PLUGIN
        SET_SUBSCRIPTIONS
        note: CONFIGURE_PLUGIN is the only parametric endpoint (pathParam=pluginId)
    }

    class ApiResponse {
        <<commonMain · data class>>
        +statusCode Int
        +body String
    }

    MondoNodeConnector ..> ConnectorConfig : configured with
    MondoNodeConnector ..> AuthState : returns
    MondoNodeConnector ..> ApiEndpoint : calls
    MondoNodeConnector ..> ApiResponse : returns
    AuthState <|-- Idle
    AuthState <|-- Connecting
    AuthState <|-- Pending
    AuthState <|-- Authenticated
    AuthState <|-- Error
```

---

## 2. Internal Network Layer

```mermaid
classDiagram
    direction TB

    class ConnectorClient {
        <<commonMain>>
        -httpClient HttpClient
        -token String?
        +get(path) ApiResponse
        +post(path, body) ApiResponse
        +put(path, body) ApiResponse
        note: all calls include Bearer token header when authenticated
    }

    class AuthFlow {
        <<commonMain>>
        +requestApproval(client, publicKeyBase64, label, passphrase) AuthState
        +requestChallenge(client, publicKeyBase64) ByteArray
        +verifyChallenge(client, publicKeyBase64, signatureBase64) String
        note: 3-step EC challenge-response
    }

    class WsClient {
        <<commonMain>>
        +connect(url, token, onEvent) WsSession
    }

    class KeyManager {
        <<commonMain>>
        +getOrCreateKeyPair() KeyPair
        +sign(data ByteArray) ByteArray
        +publicKeyBase64() String
        note: EC P-256 · ECDSA signing
    }

    class KeyStorage {
        <<expect · per-platform>>
        +load() ByteArray?
        +save(bytes ByteArray)
    }

    class HttpClientFactory {
        <<expect · per-platform>>
        +create(certFingerprint String) HttpClient
    }

    ConnectorClient ..> HttpClientFactory : built with
    AuthFlow ..> KeyManager : signs nonce
    KeyManager ..> KeyStorage : persists keypair
```

---

## 3. Platform Actuals

```mermaid
graph LR
    subgraph Common["commonMain (expect)"]
        KS_E["KeyStorage (expect)"]
        HC_E["HttpClientFactory (expect)"]
        SDK_E["MondoNodeConnectorSdk (expect)"]
    end

    subgraph Android["androidMain"]
        KS_AND["KeyStorage.android.kt
        EncryptedSharedPreferences
        mn_connector_sdk_keys"]
        HC_AND["HttpClientFactory.android.kt
        OkHttp + SHA-256 FingerprintTrustManager
        ECDHE_ECDSA cipher support · HTTP/2"]
        SDK_AND["MondoNodeConnectorSdk.android.kt
        init(context) wires EncryptedSharedPreferences"]
    end

    subgraph Desktop["desktopMain"]
        KS_DESK["KeyStorage.desktop.kt
        ~/.mn_connector_sdk/ files"]
        HC_DESK["HttpClientFactory.desktop.kt
        OkHttp + SHA-256 FingerprintTrustManager"]
        SDK_DESK["MondoNodeConnectorSdk.desktop.kt
        no-op init()"]
    end

    subgraph iOS["iosMain"]
        KS_IOS["KeyStorage.ios.kt
        NSUserDefaults"]
        HC_IOS["HttpClientFactory.ios.kt
        Darwin challenge handler"]
        SDK_IOS["MondoNodeConnectorSdk.ios.kt"]
    end

    subgraph WASM["wasmJsMain"]
        KS_WASM["KeyStorage.wasmJs.kt
        browser localStorage"]
        HC_WASM["HttpClientFactory.wasmJs.kt
        browser-delegated TLS"]
        SDK_WASM["MondoNodeConnectorSdk.wasmJs.kt"]
    end

    KS_E --> KS_AND & KS_DESK & KS_IOS & KS_WASM
    HC_E --> HC_AND & HC_DESK & HC_IOS & HC_WASM
    SDK_E --> SDK_AND & SDK_DESK & SDK_IOS & SDK_WASM
```
