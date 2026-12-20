package com.lockit.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ColorTokensTest {
    @Test
    fun seedAndAmoledSurface_matchDesignSystem() {
        assertEquals(Color(0xFF7C5DFA), LockItColorTokens.Seed)
        assertEquals(Color(0xFF000000), LockItColorTokens.Amoled.Surface)
        assertEquals(Color(0xFF0B0A10), LockItColorTokens.Amoled.SurfaceContainerLow)
        assertEquals(Color(0xFF14121C), LockItColorTokens.Amoled.SurfaceContainer)
        assertEquals(Color(0xFF1E1B28), LockItColorTokens.Amoled.SurfaceContainerHigh)
        assertEquals(Color(0xFF282434), LockItColorTokens.Amoled.SurfaceContainerHighest)
    }

    @Test
    fun lightAndDarkSchemes_haveDistinctSurfaces() {
        assertEquals(Color(0xFFFDF8FF), LockItColorTokens.Light.Surface)
        assertEquals(Color(0xFF14121B), LockItColorTokens.Dark.Surface)
        assertNotEquals(LockItColorTokens.Light.Primary, LockItColorTokens.Dark.Primary)
        assertNotEquals(LockItColorTokens.Dark.Surface, LockItColorTokens.Amoled.Surface)
    }
}
