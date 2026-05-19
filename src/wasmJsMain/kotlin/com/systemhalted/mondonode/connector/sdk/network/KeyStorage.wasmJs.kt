package com.systemhalted.mondonode.connector.sdk.network

import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalEncodingApi::class)
actual class KeyStorage actual constructor() {
    actual fun savePrivateKeyDer(der: ByteArray) =
        localStorage.setItem("mn_sdk_priv", Base64.encode(der))

    actual fun loadPrivateKeyDer(): ByteArray? =
        localStorage.getItem("mn_sdk_priv")?.let { Base64.decode(it) }

    actual fun savePublicKeyDer(der: ByteArray) =
        localStorage.setItem("mn_sdk_pub", Base64.encode(der))

    actual fun loadPublicKeyDer(): ByteArray? =
        localStorage.getItem("mn_sdk_pub")?.let { Base64.decode(it) }
}

private external object localStorage {
    fun setItem(key: String, value: String)
    fun getItem(key: String): String?
}
