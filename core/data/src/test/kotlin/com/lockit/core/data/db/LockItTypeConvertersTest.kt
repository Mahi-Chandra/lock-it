package com.lockit.core.data.db

import com.lockit.core.model.LockType
import com.lockit.core.model.Timeout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LockItTypeConvertersTest {
    private val converters = LockItTypeConverters()

    @Test
    fun lockType_roundTripsAndHandlesNullOrUnknown() {
        LockType.entries.forEach { type ->
            assertEquals(type, converters.toLockType(converters.fromLockType(type)))
        }
        assertNull(converters.fromLockType(null))
        assertNull(converters.toLockType(null))
        assertNull(converters.toLockType("UNKNOWN"))
    }

    @Test
    fun timeout_roundTripsAndHandlesNullOrUnknown() {
        Timeout.entries.forEach { timeout ->
            assertEquals(timeout, converters.toTimeout(converters.fromTimeout(timeout)))
        }
        assertNull(converters.fromTimeout(null))
        assertNull(converters.toTimeout(null))
        assertNull(converters.toTimeout("UNKNOWN"))
    }
}
