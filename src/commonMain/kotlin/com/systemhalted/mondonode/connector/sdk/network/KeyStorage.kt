package com.systemhalted.mondonode.connector.sdk.network

expect class KeyStorage() {
    fun savePrivateKeyDer(der: ByteArray)
    fun loadPrivateKeyDer(): ByteArray?
    fun savePublicKeyDer(der: ByteArray)
    fun loadPublicKeyDer(): ByteArray?
}
