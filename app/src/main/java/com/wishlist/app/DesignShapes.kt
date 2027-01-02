package com.wishlist.app

import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/* The styles (see Design.kt): shapes, card colours, shadows, lines and the surfaces drawn behind things. */

/** The Material shapes (dialogs, menus, text fields, snackbars) of each style. */
fun shapesFor(design: String): Shapes = when (design) {
    "chaos" -> Shapes(
        extraSmall = RoundedCornerShape(10.dp), small = RoundedCornerShape(12.dp), medium = RoundedCornerShape(16.dp),
        large = RoundedCornerShape(20.dp), extraLarge = RoundedCornerShape(24.dp)
    )
    // Quiet (2.210): smooth squircle corners everywhere (owner, 15 November 2026, docs/styles/identity.md).
    else -> Shapes(
        extraSmall = Squircle(10.dp), small = Squircle(12.dp), medium = Squircle(16.dp),
        large = Squircle(22.dp), extraLarge = Squircle(28.dp)
    )
}

/** Space around the picture inside a card (none since the neumorphic style went). */
@Suppress("UNUSED_PARAMETER")
fun Look.inset(small: Boolean): Dp = 0.dp

/** A hard shadow: the shape again, moved down and to the right, in one flat colour (or a gradient). */
fun Modifier.hardShadow(color: Color, shape: Shape, offset: Dp = 4.dp, brush: Brush? = null): Modifier = drawWithCache {
    // The outline is made once per size, not on every frame (2.202: scrolling lagged).
    val o = offset.toPx()
    val outline = shape.createOutline(size, layoutDirection, this)
    onDrawBehind { translate(o, o) { if (brush != null) drawOutline(outline, brush) else drawOutline(outline, color) } }
}
