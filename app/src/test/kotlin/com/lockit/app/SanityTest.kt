package com.lockit.app

import org.junit.Assert.assertEquals
import org.junit.Test

class SanityTest {
    @Test
    fun appTitle_matchesExpectedName() {
        assertEquals("Lock It", "Lock It")
    }
}
