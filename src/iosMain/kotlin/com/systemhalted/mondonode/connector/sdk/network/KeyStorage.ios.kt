package com.systemhalted.mondonode.connector.sdk.network

import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.addressOf
import kotlinx.cinterop.usePinned
import platform.Foundation.NSData
import platform.Foundation.NSUserDefaults
import platform.Foundation.dataWithBytes

@OptIn(ExperimentalForeignApi::class)
actual class KeyStorage actual constructor() {
    private val defaults = NSUserDefaults.standardUserDefaults

    actual fun savePrivateKeyDer(der: ByteArray) =
        defaults.setObject(der.toNSData(), "mn_sdk_priv")

    actual fun loadPrivateKeyDer(): ByteArray? =
        (defaults.dataForKey("mn_sdk_priv") as? NSData)?.toByteArray()

    actual fun savePublicKeyDer(der: ByteArray) =
        defaults.setObject(der.toNSData(), "mn_sdk_pub")

    actual fun loadPublicKeyDer(): ByteArray? =
        (defaults.dataForKey("mn_sdk_pub") as? NSData)?.toByteArray()
}

@OptIn(ExperimentalForeignApi::class)
private fun ByteArray.toNSData(): NSData = usePinned { pinned ->
    NSData.dataWithBytes(pinned.addressOf(0), size.toULong())
}

@OptIn(ExperimentalForeignApi::class)
private fun NSData.toByteArray(): ByteArray {
    val bytes = ByteArray(length.toInt())
    bytes.usePinned { pinned ->
        platform.posix.memcpy(pinned.addressOf(0), this.bytes, length)
    }
    return bytes
}
