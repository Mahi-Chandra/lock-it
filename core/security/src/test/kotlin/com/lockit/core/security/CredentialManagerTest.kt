package com.lockit.core.security

import com.lockit.core.model.LockType
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.security.GeneralSecurityException
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

class CredentialManagerTest {
    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun setVerifyDelete_defaultAndPerAppCredentials() = runTest {
        val cipher = InMemoryAesGcmCipher()
        val store = InMemoryCredentialStore()
        val manager = newManager(store, cipher)

        val defaultId = CredentialManager.DEFAULT_CREDENTIAL_ID
        val bankId = CredentialManager.appCredentialId("com.example.bank")

        assertEquals(VerifyResult.NOT_SET, manager.verifyCredential(defaultId, "1234"))

        manager.setCredential(defaultId, LockType.PIN, "1234")
        manager.setCredential(bankId, LockType.PATTERN, PatternSerializer.serialize(listOf(0, 1, 2, 5)))

        assertEquals(LockType.PIN, manager.getLockType(defaultId))
        assertEquals(LockType.PATTERN, manager.getLockType(bankId))
        assertTrue(manager.hasUsableCredential(defaultId))
        assertEquals(VerifyResult.VALID, manager.verifyCredential(defaultId, "1234"))
        assertEquals(VerifyResult.INVALID, manager.verifyCredential(defaultId, "9999"))
        assertEquals(VerifyResult.VALID, manager.verifyCredential(bankId, "0,1,2,5"))
        assertEquals(VerifyResult.INVALID, manager.verifyCredential(bankId, "0,1,2,4"))

        manager.deleteCredential(bankId)
        assertEquals(VerifyResult.NOT_SET, manager.verifyCredential(bankId, "0,1,2,5"))
        assertNull(manager.getLockType(bankId))
        assertEquals(VerifyResult.VALID, manager.verifyCredential(defaultId, "1234"))
    }

    @Test
    fun storedBytes_neverContainPlaintextSecretAndDifferPerSave() = runTest {
        val secret = "MySuperSecret42!"
        val cipher = InMemoryAesGcmCipher()
        val store = InMemoryCredentialStore()
        val manager = newManager(store, cipher)
        val id = CredentialManager.DEFAULT_CREDENTIAL_ID

        manager.setCredential(id, LockType.PASSWORD, secret)
        val firstBlob = store.get(id)!!
        assertFalse(String(firstBlob, Charsets.ISO_8859_1).contains(secret))

        manager.setCredential(id, LockType.PASSWORD, secret)
        val secondBlob = store.get(id)!!
        assertFalse(String(secondBlob, Charsets.ISO_8859_1).contains(secret))
        assertFalse(firstBlob.contentEquals(secondBlob))
    }

    @Test
    fun tamperedStorage_returnsNeedsReset() = runTest {
        val cipher = InMemoryAesGcmCipher()
        val store = InMemoryCredentialStore()
        val manager = newManager(store, cipher)
        val id = CredentialManager.DEFAULT_CREDENTIAL_ID

        manager.setCredential(id, LockType.PIN, "2580")
        val tampered = store.get(id)!!.copyOf()
        tampered[tampered.lastIndex] = (tampered.last().toInt() xor 0xFF).toByte()
        store.put(id, tampered)

        assertEquals(VerifyResult.NEEDS_RESET, manager.verifyCredential(id, "2580"))
        assertTrue(manager.isNeedsReset(id))
        assertFalse(manager.hasUsableCredential(id))
        assertNull(manager.getLockType(id))
    }

    @Test
    fun keyLoss_returnsNeedsResetAndRecoversAfterSettingNewCredential() = runTest {
        val cipher = InMemoryAesGcmCipher()
        val store = InMemoryCredentialStore()
        val manager = newManager(store, cipher)
        val id = CredentialManager.DEFAULT_CREDENTIAL_ID

        manager.setCredential(id, LockType.PIN, "1357")
        assertEquals(VerifyResult.VALID, manager.verifyCredential(id, "1357"))

        // Simulate Android Keystore key loss / invalidation
        cipher.resetKey()

        assertEquals(VerifyResult.NEEDS_RESET, manager.verifyCredential(id, "1357"))
        assertTrue(manager.isNeedsReset(id))
        assertFalse(manager.hasUsableCredential(id))

        // Setting a fresh credential recovers cleanly
        manager.setCredential(id, LockType.PASSWORD, "NewPass99")
        assertFalse(manager.isNeedsReset(id))
        assertTrue(manager.hasUsableCredential(id))
        assertEquals(VerifyResult.VALID, manager.verifyCredential(id, "NewPass99"))
    }

    @Test
    fun fileCredentialStore_roundTripsAndHashesFilename() {
        val dir = tempFolder.newFolder("creds")
        val store = FileCredentialStore(dir)
        val pkgId = CredentialManager.appCredentialId("com.secret.banking")
        val payload = byteArrayOf(10, 20, 30, 40)

        store.put(pkgId, payload)
        assertTrue(store.contains(pkgId))
        assertTrue(payload.contentEquals(store.get(pkgId)))

        val filenames = dir.list().orEmpty()
        assertEquals(1, filenames.size)
        assertFalse(filenames.first().contains("banking"))

        store.delete(pkgId)
        assertFalse(store.contains(pkgId))
        assertNull(store.get(pkgId))
    }

    private fun newManager(store: CredentialStore, cipher: SecretCipher): CredentialManager = CredentialManager(
        store = store,
        cipher = cipher,
        hasher = CredentialHasher(defaultIterations = 10_000),
    )

    private class InMemoryCredentialStore : CredentialStore {
        private val map = mutableMapOf<String, ByteArray>()

        override fun put(id: String, encryptedBytes: ByteArray) {
            map[id] = encryptedBytes.copyOf()
        }

        override fun get(id: String): ByteArray? = map[id]?.copyOf()

        override fun delete(id: String) {
            map.remove(id)
        }

        override fun contains(id: String): Boolean = map.containsKey(id)
    }

    private class InMemoryAesGcmCipher : SecretCipher {
        private val random = SecureRandom()
        private var key: SecretKey = newKey()

        override fun encrypt(plaintext: ByteArray): ByteArray {
            val iv = ByteArray(12).also { random.nextBytes(it) }
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.ENCRYPT_MODE, key, GCMParameterSpec(128, iv))
            val encrypted = cipher.doFinal(plaintext)
            return ByteArray(1 + iv.size + encrypted.size).apply {
                this[0] = iv.size.toByte()
                iv.copyInto(this, destinationOffset = 1)
                encrypted.copyInto(this, destinationOffset = 1 + iv.size)
            }
        }

        override fun decrypt(ciphertextWithIv: ByteArray): ByteArray {
            if (ciphertextWithIv.isEmpty()) throw GeneralSecurityException("Empty")
            val ivLen = ciphertextWithIv[0].toInt() and 0xFF
            val header = 1 + ivLen
            if (ivLen <= 0 || ciphertextWithIv.size <= header) throw GeneralSecurityException("Bad")
            val iv = ciphertextWithIv.copyOfRange(1, header)
            val body = ciphertextWithIv.copyOfRange(header, ciphertextWithIv.size)
            val cipher = Cipher.getInstance("AES/GCM/NoPadding")
            cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
            return cipher.doFinal(body)
        }

        override fun resetKey() {
            key = newKey()
        }

        private fun newKey(): SecretKey = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    }
}
