package com.lockit.core.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PatternSerializerTest {
    @Test
    fun serializeAndDeserialize_roundTripsValidPattern() {
        val nodes = listOf(0, 1, 2, 5, 8)
        val serialized = PatternSerializer.serialize(nodes)

        assertEquals("0,1,2,5,8", serialized)
        assertEquals(nodes, PatternSerializer.deserialize(serialized))
    }

    @Test
    fun isValid_rejectsTooShortDuplicatesAndOutOfRange() {
        assertTrue(PatternSerializer.isValid(listOf(0, 3, 6, 7)))
        assertFalse(PatternSerializer.isValid(listOf(0, 1, 2)))
        assertFalse(PatternSerializer.isValid(listOf(0, 1, 1, 2)))
        assertFalse(PatternSerializer.isValid(listOf(0, 1, 2, 9)))
        assertFalse(PatternSerializer.isValid(listOf(-1, 0, 1, 2)))
    }

    @Test(expected = IllegalArgumentException::class)
    fun serialize_throwsOnInvalidPattern() {
        PatternSerializer.serialize(listOf(0, 1))
    }

    @Test(expected = IllegalArgumentException::class)
    fun deserialize_throwsOnNonNumericToken() {
        PatternSerializer.deserialize("0,1,x,3")
    }
}
