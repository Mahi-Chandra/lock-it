package com.lockit.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CredentialHasherTest {
    private val hasher = CredentialHasher(defaultIterations = 10_000)

    @Test
    fun hashAndVerify_acceptsMatchingSecretAndRejectsWrongSecret() {
        val derived = hasher.hash("4829".toCharArray())

        assertTrue(hasher.verify("4829".toCharArray(), derived))
        assertFalse(hasher.verify("4820".toCharArray(), derived))
        assertFalse(hasher.verify("".toCharArray(), derived))
    }

    @Test
    fun hash_usesDifferentRandomSaltsForIdenticalSecrets() {
        val first = hasher.hash("1234".toCharArray())
        val second = hasher.hash("1234".toCharArray())

        assertFalse(first.salt.contentEquals(second.salt))
        assertFalse(first.hash.contentEquals(second.hash))
        assertTrue(hasher.verify("1234".toCharArray(), first))
        assertTrue(hasher.verify("1234".toCharArray(), second))
    }

    @Test
    fun hash_isDeterministicWithSameSalt() {
        val salt = hasher.generateSalt()
        val first = hasher.hash("SecretPass9!".toCharArray(), salt = salt)
        val second = hasher.hash("SecretPass9!".toCharArray(), salt = salt)

        assertEquals(first, second)
    }

    @Test
    fun constantTimeEquals_checksContentAndLength() {
        val a = byteArrayOf(1, 2, 3, 4)
        val b = byteArrayOf(1, 2, 3, 4)
        val c = byteArrayOf(1, 2, 3, 5)
        val d = byteArrayOf(1, 2, 3)

        assertTrue(CredentialHasher.constantTimeEquals(a, b))
        assertFalse(CredentialHasher.constantTimeEquals(a, c))
        assertFalse(CredentialHasher.constantTimeEquals(a, d))
    }

    @Test(expected = IllegalArgumentException::class)
    fun hash_rejectsEmptySecret() {
        hasher.hash(CharArray(0))
    }

    @Test(expected = IllegalArgumentException::class)
    fun hash_rejectsLowIterations() {
        hasher.hash("1234".toCharArray(), iterations = 100)
    }

    @Test
    fun defaultIterations_meetsOwaspMinimum() {
        assertTrue(CredentialHasher.DEFAULT_ITERATIONS >= 210_000)
    }
}
