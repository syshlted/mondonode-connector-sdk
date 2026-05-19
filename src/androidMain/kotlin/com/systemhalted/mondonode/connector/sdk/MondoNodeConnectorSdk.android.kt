package com.systemhalted.mondonode.connector.sdk

import android.content.Context
import com.systemhalted.mondonode.connector.sdk.network.appContext

/**
 * Call once from your Application.onCreate() or MainActivity.onCreate() before
 * creating any [MondoNodeConnector] instance.
 */
actual object MondoNodeConnectorSdk {
    actual fun init(context: Any) {
        appContext = (context as Context).applicationContext
    }
}
