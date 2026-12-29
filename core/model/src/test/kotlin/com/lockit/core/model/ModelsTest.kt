package com.lockit.core.model

import org.junit.Assert.assertEquals
import org.junit.Test

class ModelsTest {
    @Test
    fun timeoutMillis_matchSpec() {
        assertEquals(0L, Timeout.IMMEDIATELY.millis)
        assertEquals(120_000L, Timeout.TWO_MIN.millis)
        assertEquals(300_000L, Timeout.FIVE_MIN.millis)
    }

    @Test
    fun enums_haveExpectedEntries() {
        assertEquals(listOf(ThemeMode.LIGHT, ThemeMode.DARK, ThemeMode.AMOLED), ThemeMode.entries)
        assertEquals(listOf(LockType.PIN, LockType.PATTERN, LockType.PASSWORD), LockType.entries)
    }
}
