package com.lockit.core.security

import com.lockit.core.model.LockType
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException
import java.util.Base64

enum class VerifyResult {
    VALID,
    INVALID,
    NOT_SET,
    NEEDS_RESET,
}

private data class CredentialRecord(val lockType: LockType, val derivedHash: DerivedHash) {
    fun encode(): ByteArray {
        val encoder = Base64.getEncoder()
        val saltB64 = encoder.encodeToString(derivedHash.salt)
        val hashB64 = encoder.encodeToString(derivedHash.hash)
        return "$FORMAT_VERSION|$lockType|${derivedHash.iterations}|$saltB64|$hashB64"
            .toByteArray(Charsets.UTF_8)
    }

    companion object {
        private const val FORMAT_VERSION = "v1"
        private const val FIELD_COUNT = 5
        private const val IDX_VERSION = 0
        private const val IDX_LOCK_TYPE = 1
        private const val IDX_ITERATIONS = 2
        private const val IDX_SALT = 3
        private const val IDX_HASH = 4

        fun decode(bytes: ByteArray): CredentialRecord {
            val parts = String(bytes, Charsets.UTF_8).split("|")
            require(parts.size == FIELD_COUNT && parts[IDX_VERSION] == FORMAT_VERSION) {
                "Unsupported credential record format"
            }
            val lockType =
                LockType.entries.firstOrNull { it.name == parts[IDX_LOCK_TYPE] }
                    ?: throw IllegalArgumentException("Unknown lock type")
            val iterations =
                parts[IDX_ITERATIONS].toIntOrNull()
                    ?: throw IllegalArgumentException("Invalid iteration count")
            require(iterations >= CredentialHasher.MIN_ITERATIONS) {
                "Iteration count below minimum"
            }
            val decoder = Base64.getDecoder()
            val salt = decoder.decode(parts[IDX_SALT])
            val hash = decoder.decode(parts[IDX_HASH])
            require(salt.isNotEmpty() && hash.isNotEmpty()) {
                "Salt and hash must not be empty"
            }
            return CredentialRecord(
                lockType = lockType,
                derivedHash = DerivedHash(iterations = iterations, salt = salt, hash = hash),
            )
        }
    }
}

class CredentialManager(
    private val store: CredentialStore,
    private val cipher: SecretCipher,
    private val hasher: CredentialHasher = CredentialHasher(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
) {
    suspend fun setCredential(id: String, lockType: LockType, secret: String) = withContext(dispatcher) {
        val secretChars = secret.toCharArray()
        val derived =
            try {
                hasher.hash(secretChars)
            } finally {
                secretChars.fill('\u0000')
            }
        val plaintext = CredentialRecord(lockType = lockType, derivedHash = derived).encode()
        try {
            val encrypted =
                try {
                    cipher.encrypt(plaintext)
                } catch (_: GeneralSecurityException) {
                    cipher.resetKey()
                    cipher.encrypt(plaintext)
                }
            store.put(id, encrypted)
        } finally {
            plaintext.fill(0)
            derived.hash.fill(0)
        }
    }

    suspend fun verifyCredential(id: String, secret: String): VerifyResult = withContext(dispatcher) {
        val encrypted = store.get(id) ?: return@withContext VerifyResult.NOT_SET
        val record = readRecordOrNull(encrypted) ?: return@withContext VerifyResult.NEEDS_RESET
        val secretChars = secret.toCharArray()
        return@withContext try {
            if (hasher.verify(secretChars, record.derivedHash)) {
                VerifyResult.VALID
            } else {
                VerifyResult.INVALID
            }
        } finally {
            secretChars.fill('\u0000')
            record.derivedHash.hash.fill(0)
        }
    }

    suspend fun deleteCredential(id: String) = withContext(dispatcher) {
        store.delete(id)
    }

    suspend fun getLockType(id: String): LockType? = withContext(dispatcher) {
        val encrypted = store.get(id) ?: return@withContext null
        val record = readRecordOrNull(encrypted) ?: return@withContext null
        record.derivedHash.hash.fill(0)
        record.lockType
    }

    suspend fun hasUsableCredential(id: String): Boolean = getLockType(id) != null

    suspend fun isNeedsReset(id: String): Boolean = withContext(dispatcher) {
        val encrypted = store.get(id) ?: return@withContext false
        val record = readRecordOrNull(encrypted)
        record?.derivedHash?.hash?.fill(0)
        record == null
    }

    private fun readRecordOrNull(encrypted: ByteArray): CredentialRecord? {
        val plaintext =
            try {
                cipher.decrypt(encrypted)
            } catch (_: GeneralSecurityException) {
                return null
            }
        return try {
            CredentialRecord.decode(plaintext)
        } catch (_: IllegalArgumentException) {
            null
        } finally {
            plaintext.fill(0)
        }
    }

    companion object {
        const val DEFAULT_CREDENTIAL_ID = "default"

        fun appCredentialId(packageName: String): String = "app:$packageName"
    }
}
