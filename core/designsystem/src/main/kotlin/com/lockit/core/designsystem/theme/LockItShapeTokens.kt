package com.lockit.core.designsystem.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

object LockItShapeTokens {
    val Small = RoundedCornerShape(12.dp)
    val Default = RoundedCornerShape(20.dp)
    val Medium = RoundedCornerShape(24.dp)
    val Large = RoundedCornerShape(28.dp)
    val ExtraLarge = RoundedCornerShape(32.dp)
    val Pill = CircleShape
    val SheetTop = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val DrawerEnd = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp)
}

val LockItShapes =
    Shapes(
        extraSmall = LockItShapeTokens.Small,
        small = LockItShapeTokens.Small,
        medium = LockItShapeTokens.Medium,
        large = LockItShapeTokens.Large,
        extraLarge = LockItShapeTokens.ExtraLarge,
    )
