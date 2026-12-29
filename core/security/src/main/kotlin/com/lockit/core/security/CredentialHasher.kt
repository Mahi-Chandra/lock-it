package com.lockit.core.security

import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

data class DerivedHash(val iterations: Int, val salt: ByteArray, val hash: ByteArray) {
    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other !is DerivedHash) return false
        return iterations == other.iterations &&
            salt.contentEquals(other.salt) &&
            hash.contentEquals(other.hash)
    }

    override fun hashCode(): Int {
        var result = iterations
        result = HASH_PRIME * result + salt.contentHashCode()
        result = HASH_PRIME * result + hash.contentHashCode()
        return result
    }

    companion object {
        private const val HASH_PRIME = 31
    }
}

class CredentialHasher(
    private val secureRandom: SecureRandom = SecureRandom(),
    val defaultIterations: Int = DEFAULT_ITERATIONS,
) {
    fun generateSalt(lengthBytes: Int = SALT_LENGTH_BYTES): ByteArray =
        ByteArray(lengthBytes).also { secureRandom.nextBytes(it) }

    fun hash(secret: CharArray, salt: ByteArray = generateSalt(), iterations: Int = defaultIterations): DerivedHash {
        require(secret.isNotEmpty()) { "Secret must not be empty" }
        require(iterations >= MIN_ITERATIONS) { "Iterations must be at least $MIN_ITERATIONS" }
        val spec = PBEKeySpec(secret, salt, iterations, KEY_LENGTH_BITS)
        return try {
            val factory = SecretKeyFactory.getInstance(PBKDF2_ALGORITHM)
            val derived = factory.generateSecret(spec).encoded
            DerivedHash(
                iterations = iterations,
                salt = salt.copyOf(),
                hash = derived,
            )
        } finally {
            spec.clearPassword()
        }
    }

    fun verify(secret: CharArray, expected: DerivedHash): Boolean {
        if (secret.isEmpty()) return false
        val actual = hash(secret = secret, salt = expected.salt, iterations = expected.iterations)
        return try {
            constantTimeEquals(actual.hash, expected.hash)
        } finally {
            actual.hash.fill(0)
        }
    }

    companion object {
        const val PBKDF2_ALGORITHM = "PBKDF2WithHmacSHA256"
        const val DEFAULT_ITERATIONS = 210_000
        const val MIN_ITERATIONS = 1_000
        const val SALT_LENGTH_BYTES = 16
        const val KEY_LENGTH_BITS = 256

        fun constantTimeEquals(first: ByteArray, second: ByteArray): Boolean = MessageDigest.isEqual(first, second)
    }
}
