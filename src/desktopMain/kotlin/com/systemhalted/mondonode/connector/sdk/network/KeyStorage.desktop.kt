package com.systemhalted.mondonode.connector.sdk.network

import java.io.File
import java.util.Base64

private val storageDir = File(System.getProperty("user.home"), ".mn_connector_sdk").also { it.mkdirs() }

actual class KeyStorage actual constructor() {
    actual fun savePrivateKeyDer(der: ByteArray) =
        File(storageDir, "priv.der.b64").writeText(Base64.getEncoder().encodeToString(der))

    actual fun loadPrivateKeyDer(): ByteArray? =
        File(storageDir, "priv.der.b64").takeIf { it.exists() }
            ?.readText()?.let { Base64.getDecoder().decode(it) }

    actual fun savePublicKeyDer(der: ByteArray) =
        File(storageDir, "pub.der.b64").writeText(Base64.getEncoder().encodeToString(der))

    actual fun loadPublicKeyDer(): ByteArray? =
        File(storageDir, "pub.der.b64").takeIf { it.exists() }
            ?.readText()?.let { Base64.getDecoder().decode(it) }
}
