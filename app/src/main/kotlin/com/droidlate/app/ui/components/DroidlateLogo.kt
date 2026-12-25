package com.droidlate.app.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.res.vectorResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.droidlate.app.R

/**
 * Transparent Droidlate "DL" monogram (droid D with antennae + mint L), no
 * backdrop tile. The D is tinted to match the section title colour and the L
 * stays mint, so the mark reads like part of the heading text.
 */
@Composable
fun DroidlateLogo(
    modifier: Modifier = Modifier,
    contentDescription: String? = "Droidlate Logo",
    dTint: Color = Color.Unspecified,
    width: Dp = 34.dp,
    height: Dp = 28.dp,
) {
    Box(modifier = modifier.size(width = width, height = height)) {
        Image(
            painter = rememberVectorPainter(image = ImageVector.vectorResource(R.drawable.ic_droid_d)),
            contentDescription = contentDescription,
            modifier = Modifier.matchParentSize(),
            colorFilter = if (dTint != Color.Unspecified) ColorFilter.tint(dTint) else null,
        )
        Image(
            painter = rememberVectorPainter(image = ImageVector.vectorResource(R.drawable.ic_droid_l)),
            contentDescription = null,
            modifier = Modifier.matchParentSize(),
        )
    }
}

/** Full-colour brand badge (indigo tile + white D + mint L) for icon contexts. */
@Composable
fun DroidlateLogoColor(
    modifier: Modifier = Modifier,
    contentDescription: String? = "Droidlate Logo",
) {
    Image(
        painter = rememberVectorPainter(image = ImageVector.vectorResource(R.drawable.ic_droidlate_logo)),
        contentDescription = contentDescription,
        modifier = modifier.size(32.dp),
    )
}
