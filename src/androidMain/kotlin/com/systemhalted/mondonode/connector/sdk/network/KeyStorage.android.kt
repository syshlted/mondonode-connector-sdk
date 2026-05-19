package com.systemhalted.mondonode.connector.sdk.network

import android.content.Context
import android.util.Base64
import com.systemhalted.mondonode.connector.sdk.createEncryptedPrefs

// Set once by MondoNodeConnectorSdk.init(context) before any connector is created.
internal lateinit var appContext: Context

actual class KeyStorage actual constructor() {
    private val prefs by lazy {
        createEncryptedPrefs(appContext, "mn_connector_sdk_keys")
    }

    actual fun savePrivateKeyDer(der: ByteArray) {
        prefs.edit().putString("priv", Base64.encodeToString(der, Base64.NO_WRAP)).apply()
    }

    actual fun loadPrivateKeyDer(): ByteArray? =
        prefs.getString("priv", null)?.let { Base64.decode(it, Base64.NO_WRAP) }

    actual fun savePublicKeyDer(der: ByteArray) {
        prefs.edit().putString("pub", Base64.encodeToString(der, Base64.NO_WRAP)).apply()
    }

    actual fun loadPublicKeyDer(): ByteArray? =
        prefs.getString("pub", null)?.let { Base64.decode(it, Base64.NO_WRAP) }
}
