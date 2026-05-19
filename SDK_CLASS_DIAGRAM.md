```mermaid
classDiagram
    %% ── ENTRY POINT ──────────────────────────────────────────────────────

    class MondoNodeConnector {
        +config: ConnectorConfig
        +token: String?
        +create(config: ConnectorConfig)$ MondoNodeConnector
        +authenticate() AuthState
        +completeAuthentication() AuthState
        +call(endpoint: ApiEndpoint, pathParamValue: String, body: String) ApiResponse
        +connectEvents(onEvent: (String)→Unit, onDisconnect: ()→Unit) WsSession
        +replaceToken(newToken: String)
        +close()
    }

    class WsSession {
        +connect()
    }

    class MondoNodeConnectorSdk {
        <<object>>
        +init(context: Any)
    }

    MondoNodeConnector ..> WsSession : creates
    MondoNodeConnector ..> MondoNodeConnectorSdk : Android requires init via

    %% ── CONFIGURATION & AUTH MODELS ──────────────────────────────────────

    class ConnectorConfig {
        +host: String
        +port: Int = 7433
        +certFingerprint: String
        +clientLabel: String
        +passphrase: String
        +baseUrl() String
        +wsUrl(token: String) String
    }

    class AuthState {
        <<sealed>>
    }

    class Idle {
        <<data object>>
    }

    class Connecting {
        <<data object>>
    }

    class Pending {
        <<data object>>
    }

    class Authenticated {
        +token: String
        +config: ConnectorConfig
    }

    class Error {
        +message: String
    }

    AuthState <|-- Idle
    AuthState <|-- Connecting
    AuthState <|-- Pending
    AuthState <|-- Authenticated
    AuthState <|-- Error

    MondoNodeConnector --> ConnectorConfig : uses
    MondoNodeConnector ..> AuthState : returns

    %% ── REST API MODEL ───────────────────────────────────────────────────

    class ApiEndpoint {
        <<enumeration>>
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
        GET_RESULTS_HISTORY
        CONFIGURE_PLUGIN
        SET_SUBSCRIPTIONS
        +label: String
        +method: String
        +path: String
        +hasBody: Boolean
        +pathParam: String?
        +defaultBody: String
        +resolvePath(pathParamValue: String) String
    }

    class ApiResponse {
        +statusCode: Int
        +body: String
    }

    MondoNodeConnector ..> ApiEndpoint : call parameter
    MondoNodeConnector ..> ApiResponse : call return

    %% ── KEY MANAGEMENT ───────────────────────────────────────────────────

    class KeyManager {
        +getOrCreatePublicKeyBase64() String
        +sign(data: ByteArray) ByteArray
    }

    class KeyStorage {
        <<expect>>
        +savePrivateKeyDer(der: ByteArray)
        +loadPrivateKeyDer() ByteArray?
        +savePublicKeyDer(der: ByteArray)
        +loadPublicKeyDer() ByteArray?
    }

    class KeyStorageAndroid {
        <<actual Android>>
        -prefs: EncryptedSharedPreferences
    }

    class KeyStorageDesktop {
        <<actual Desktop>>
        -storageDir: ~/.mn_connector_sdk/
    }

    class KeyStorageIos {
        <<actual iOS>>
        -defaults: NSUserDefaults
    }

    class KeyStorageWasmJs {
        <<actual WasmJS>>
        -localStorage: external object
    }

    KeyManager --> KeyStorage : delegates persistence
    KeyStorage <|.. KeyStorageAndroid
    KeyStorage <|.. KeyStorageDesktop
    KeyStorage <|.. KeyStorageIos
    KeyStorage <|.. KeyStorageWasmJs

    MondoNodeConnector --> KeyManager : auth signing

    %% ── TLS / HTTP INFRASTRUCTURE ────────────────────────────────────────

    class HttpClientFactory {
        <<expect>>
        +buildHttpClient(certFingerprint: String) HttpClient
    }

    class HttpClientAndroid {
        <<actual Android>>
        OkHttp engine + FingerprintTrustManager
        note: OkHttp required (CIO lacks ECDHE_ECDSA)
        note: enables HTTP/2
    }

    class HttpClientDesktop {
        <<actual Desktop>>
        OkHttp engine + FingerprintTrustManager
        note: OkHttp required (CIO lacks ECDHE_ECDSA)
        note: enables HTTP/2
    }

    class HttpClientIos {
        <<actual iOS>>
        Darwin engine + challenge handler
    }

    class HttpClientWasmJs {
        <<actual WasmJS>>
        Js engine (browser-delegated TLS)
    }

    HttpClientFactory <|.. HttpClientAndroid
    HttpClientFactory <|.. HttpClientDesktop
    HttpClientFactory <|.. HttpClientIos
    HttpClientFactory <|.. HttpClientWasmJs

    MondoNodeConnector --> HttpClientFactory : creates via buildHttpClient
```
