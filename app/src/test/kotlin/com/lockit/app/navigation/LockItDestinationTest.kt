package com.lockit.app.navigation

import org.junit.Assert.assertEquals
import org.junit.Test

class LockItDestinationTest {
    @Test
    fun destinations_matchExpectedOrderAndLabels() {
        assertEquals(
            listOf("Home", "Apps", "Custom Lock", "Settings"),
            LockItDestination.entries.map { it.label },
        )
    }

    @Test
    fun fromRoute_returnsMatchingDestinationOrDefaultsToHome() {
        assertEquals(LockItDestination.HOME, LockItDestination.fromRoute("home"))
        assertEquals(LockItDestination.APPS, LockItDestination.fromRoute("apps"))
        assertEquals(LockItDestination.CUSTOM_LOCK, LockItDestination.fromRoute("custom_lock"))
        assertEquals(LockItDestination.SETTINGS, LockItDestination.fromRoute("settings"))
        assertEquals(LockItDestination.HOME, LockItDestination.fromRoute(null))
        assertEquals(LockItDestination.HOME, LockItDestination.fromRoute("unknown"))
    }
}
