package com.droidlate.app.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * Expressive shape tokens ported from mpvRex. Cards are generously rounded
 * (24dp), pills are full circles, and bottom sheets get 28dp top corners.
 */
object DroidlateShapes {
    val Card = RoundedCornerShape(24.dp)
    val LargeCard = RoundedCornerShape(28.dp)
    val Inner = RoundedCornerShape(12.dp)
    val Squircle = RoundedCornerShape(14.dp)
    val Pill = CircleShape
    val BottomSheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val Chip = RoundedCornerShape(12.dp)
}

val AppShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/** Full-pill corner shape used across chips, buttons and badges. */
val PillShape = CircleShape

/** 24dp card silhouette, exported for quick use inside screens. */
val CardShape = RoundedCornerShape(24.dp)

/** Inner surface / text-field shape. */
val InnerShape = RoundedCornerShape(16.dp)
