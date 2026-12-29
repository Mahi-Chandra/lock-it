package com.lockit.core.designsystem.theme

import androidx.compose.ui.graphics.Color
import org.junit.Assert.assertEquals
import org.junit.Test

class LockItColorSchemesTest {
    @Test
    fun amoledColorSchemeFrom_preservesAccentAndOverridesSurfaces() {
        val customAccent = Color(0xFFAA88FF)
        val fakeDynamicDark = LockItDarkColorScheme.copy(primary = customAccent)

        val amoled = amoledColorSchemeFrom(fakeDynamicDark)

        assertEquals(customAccent, amoled.primary)
        assertEquals(Color.Black, amoled.background)
        assertEquals(Color.Black, amoled.surface)
        assertEquals(Color.Black, amoled.surfaceDim)
        assertEquals(LockItColorTokens.Amoled.SurfaceContainerLow, amoled.surfaceContainerLow)
        assertEquals(LockItColorTokens.Amoled.SurfaceContainer, amoled.surfaceContainer)
        assertEquals(LockItColorTokens.Amoled.SurfaceContainerHigh, amoled.surfaceContainerHigh)
        assertEquals(LockItColorTokens.Amoled.SurfaceContainerHighest, amoled.surfaceContainerHighest)
    }

    @Test
    fun motionTokens_matchDesignSystem() {
        assertEquals(150, LockItMotion.STATE_CHANGE_DURATION_MS)
        assertEquals(300, LockItMotion.SURFACE_ENTER_DURATION_MS)
        assertEquals(200, LockItMotion.SURFACE_EXIT_DURATION_MS)
    }
}
