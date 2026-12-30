package com.lockit.core.common

import org.junit.Assert.assertEquals
import org.junit.Test

class DurationFormatterTest {
    @Test
    fun formatElapsedDuration_formatsHoursMinutesSecondsAndClampsNegative() {
        assertEquals("00:00:00", formatElapsedDuration(0L))
        assertEquals("00:00:00", formatElapsedDuration(-5_000L))
        assertEquals("04:28:15", formatElapsedDuration((4 * 3600 + 28 * 60 + 15) * 1_000L))
    }

    @Test
    fun formatRemainingCountdown_omitsHoursUnderOneHour() {
        assertEquals("00:00", formatRemainingCountdown(0L))
        assertEquals("14:32", formatRemainingCountdown((14 * 60 + 32) * 1_000L))
        assertEquals("01:00:01", formatRemainingCountdown((3600 + 1) * 1_000L))
        assertEquals("00:01", formatRemainingCountdown(200L))
    }

    @Test
    fun formatLockedAppsCount_handlesSingularAndPlural() {
        assertEquals("0 apps locked", formatLockedAppsCount(0))
        assertEquals("1 app locked", formatLockedAppsCount(1))
        assertEquals("12 apps locked", formatLockedAppsCount(12))
    }
}
