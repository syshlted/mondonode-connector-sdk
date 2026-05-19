package com.systemhalted.mondonode.connector.sdk

/**
 * SDK lifecycle hook. On Android, call [init] with the application [Context] before
 * creating any [MondoNodeConnector]. On other platforms this is a no-op.
 */
expect object MondoNodeConnectorSdk {
    fun init(context: Any = Unit)
}
