# Changelog

All notable changes to `mondonode-connector-sdk` will be documented in this file.

The format follows [Keep a Changelog](https://keepachangelog.com/en/1.1.0/).
This project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [0.1.0] — 2025

### Added

- Initial public release of the Kotlin Multiplatform client SDK for the
  MondoNode Connector plugin REST and WebSocket API.
- Targets: Android (API 26+), Desktop/JVM (JVM 17), iOS (arm64, x64,
  Simulator arm64), WasmJS (browser).
- `MondoNodeConnector` facade: `authenticate()`, `completeAuthentication()`,
  `call(endpoint)`, `connectEvents(onEvent, onDisconnect)`, `replaceToken()`,
  `close()`.
- `ConnectorConfig`: host, port, TLS certificate SHA-256 fingerprint
  pinning, client label, and first-time pairing passphrase.
- `AuthState` sealed class: `Idle`, `Connecting`, `Pending`, `Authenticated(token, config)`,
  `Error(message)`.
- Platform HTTP clients: OkHttp on Android/Desktop (ECDHE_ECDSA + HTTP/2),
  Darwin challenge handler on iOS, browser fetch on WasmJS.
- `KeyManager` / `KeyStorage`: EC P-256 key generation and ECDSA signing,
  persisted per-platform (Android Keystore via EncryptedSharedPreferences,
  desktop file, iOS NSUserDefaults, WasmJS localStorage).
- `ApiEndpoint` constants covering monitors, plugins, results, pipeline,
  storages, and subscriptions.
- `MondoNodeConnectorSdk.init(context)` required once on Android before
  creating any connector instance.
- Cryptography via `whyoleg/cryptography-kotlin` 0.4.0.
