package com.systemhalted.mondonode.connector.sdk.network

import dev.whyoleg.cryptography.CryptographyProvider
import dev.whyoleg.cryptography.algorithms.EC
import dev.whyoleg.cryptography.algorithms.ECDSA
import dev.whyoleg.cryptography.algorithms.SHA256
import kotlin.io.encoding.Base64
import kotlin.io.encoding.ExperimentalEncodingApi

@OptIn(ExperimentalEncodingApi::class)
class KeyManager(private val storage: KeyStorage) {

    private val ecdsa = CryptographyProvider.Default.get(ECDSA)

    private var privateKey: ECDSA.PrivateKey? = null
    private var publicKeyBase64: String? = null

    suspend fun getOrCreatePublicKeyBase64(): String {
        if (publicKeyBase64 == null) load()
        return publicKeyBase64!!
    }

    suspend fun sign(data: ByteArray): ByteArray {
        if (privateKey == null) load()
        return privateKey!!
            .signatureGenerator(SHA256, ECDSA.SignatureFormat.DER)
            .generateSignature(data)
    }

    private suspend fun load() {
        val privDer = storage.loadPrivateKeyDer()
        val pubDer = storage.loadPublicKeyDer()

        if (privDer != null && pubDer != null) {
            privateKey = ecdsa.privateKeyDecoder(EC.Curve.P256).decodeFromByteArray(EC.PrivateKey.Format.DER, privDer)
            publicKeyBase64 = Base64.encode(pubDer)
        } else {
            val keyPair = ecdsa.keyPairGenerator(EC.Curve.P256).generateKey()
            val newPrivDer = keyPair.privateKey.encodeToByteArray(EC.PrivateKey.Format.DER)
            val newPubDer = keyPair.publicKey.encodeToByteArray(EC.PublicKey.Format.DER)
            storage.savePrivateKeyDer(newPrivDer)
            storage.savePublicKeyDer(newPubDer)
            privateKey = keyPair.privateKey
            publicKeyBase64 = Base64.encode(newPubDer)
        }
    }
}
