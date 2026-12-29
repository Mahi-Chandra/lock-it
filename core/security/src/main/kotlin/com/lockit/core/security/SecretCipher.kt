package com.lockit.core.security

import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import java.security.GeneralSecurityException
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

interface SecretCipher {
    fun encrypt(plaintext: ByteArray): ByteArray

    fun decrypt(ciphertextWithIv: ByteArray): ByteArray

    fun resetKey()
}

class KeystoreCipherException(message: String, cause: Throwable? = null) : GeneralSecurityException(message, cause)

class AndroidKeystoreSecretCipher(private val keyAlias: String = DEFAULT_KEY_ALIAS) : SecretCipher {
    private val keyStore: KeyStore =
        KeyStore.getInstance(ANDROID_KEYSTORE).apply {
            load(null)
        }

    override fun encrypt(plaintext: ByteArray): ByteArray {
        val secretKey = getOrCreateKey()
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, secretKey)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plaintext)
        return ByteArray(1 + iv.size + ciphertext.size).apply {
            this[0] = iv.size.toByte()
            iv.copyInto(this, destinationOffset = 1)
            ciphertext.copyInto(this, destinationOffset = 1 + iv.size)
        }
    }

    override fun decrypt(ciphertextWithIv: ByteArray): ByteArray {
        if (ciphertextWithIv.isEmpty()) {
            throw KeystoreCipherException("Encrypted payload is empty")
        }
        val ivLength = ciphertextWithIv[0].toInt() and BYTE_MASK
        val headerSize = 1 + ivLength
        if (ivLength <= 0 || ciphertextWithIv.size <= headerSize) {
            throw KeystoreCipherException("Encrypted payload is malformed")
        }
        val secretKey =
            getExistingKey()
                ?: throw KeystoreCipherException("Keystore key '$keyAlias' is missing")
        val iv = ciphertextWithIv.copyOfRange(1, headerSize)
        val ciphertext = ciphertextWithIv.copyOfRange(headerSize, ciphertextWithIv.size)
        return try {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, secretKey, GCMParameterSpec(GCM_TAG_BITS, iv))
            cipher.doFinal(ciphertext)
        } catch (e: GeneralSecurityException) {
            throw KeystoreCipherException("Failed to decrypt credential blob", e)
        }
    }

    override fun resetKey() {
        if (keyStore.containsAlias(keyAlias)) {
            keyStore.deleteEntry(keyAlias)
        }
        generateKey()
    }

    private fun getExistingKey(): SecretKey? {
        val entry = keyStore.getEntry(keyAlias, null) as? KeyStore.SecretKeyEntry
        return entry?.secretKey
    }

    private fun getOrCreateKey(): SecretKey = getExistingKey() ?: generateKey()

    private fun generateKey(): SecretKey {
        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec =
            KeyGenParameterSpec
                .Builder(
                    keyAlias,
                    KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT,
                ).setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(AES_KEY_BITS)
                .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    companion object {
        const val DEFAULT_KEY_ALIAS = "lock_it_credential_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val AES_KEY_BITS = 256
        private const val GCM_TAG_BITS = 128
        private const val BYTE_MASK = 0xFF
    }
}
