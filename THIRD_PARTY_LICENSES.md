# Third-Party Software Notices — mondonode-connector-sdk

This module incorporates the following third-party libraries.

---

## Ktor

- **Artifacts:** `io.ktor:ktor-client-core`, `ktor-client-websockets`, `ktor-client-content-negotiation`, `ktor-serialization-kotlinx-json`, `ktor-client-cio` (Android/Desktop), `ktor-client-darwin` (iOS), `ktor-client-js` (WasmJS)
- **Version:** 3.x
- **License:** Apache License 2.0
- **Copyright:** © JetBrains s.r.o. and Ktor contributors
- **Source / homepage:** https://github.com/ktorio/ktor
- **Use in this module:** HTTP client and WebSocket transport for all REST and event-streaming calls to the MondoNode Connector plugin.

---

## kotlinx-serialization-json

- **Version:** 1.7.x
- **License:** Apache License 2.0
- **Copyright:** © JetBrains s.r.o. and Kotlin Programming Language contributors
- **Source / homepage:** https://github.com/Kotlin/kotlinx.serialization
- **Use in this module:** JSON parsing of auth and API responses; content negotiation integration with Ktor.

---

## kotlinx-coroutines

- **Artifacts:** `org.jetbrains.kotlinx:kotlinx-coroutines-core`, `kotlinx-coroutines-android` (Android only)
- **Version:** 1.9.x
- **License:** Apache License 2.0
- **Copyright:** © JetBrains s.r.o. and Kotlin Programming Language contributors
- **Source / homepage:** https://github.com/Kotlin/kotlinx.coroutines
- **Use in this module:** Structured concurrency for suspend functions; Android `Main` dispatcher.

---

## cryptography-kotlin (whyoleg)

- **Artifacts:** `dev.whyoleg.cryptography:cryptography-core`, `cryptography-provider-jdk` (Android/Desktop), `cryptography-provider-apple` (iOS), `cryptography-provider-webcrypto` (WasmJS)
- **Version:** 0.4.0
- **License:** Apache License 2.0
- **Copyright:** © whyoleg and contributors
- **Source / homepage:** https://github.com/whyoleg/cryptography-kotlin
- **Use in this module:** EC P-256 key pair generation and ECDSA-SHA256 signing for the 3-step auth challenge-response protocol.

---

## androidx.security:security-crypto *(Android only)*

- **Version:** 1.1.x
- **License:** Apache License 2.0
- **Copyright:** © The Android Open Source Project
- **Source / homepage:** https://developer.android.com/jetpack/androidx/releases/security
- **Use in this module:** `EncryptedSharedPreferences` (AES-256-GCM) for persisting the EC key pair on Android, backed by Android Keystore.

---

*Apache License 2.0 text: https://www.apache.org/licenses/LICENSE-2.0*
