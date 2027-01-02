package com.wishlist.app

import androidx.compose.material3.Typography
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/* The styles (see Design.kt): their type scale and weights. */

/**
 * The fonts of each style. Quiet: Fraunces headings (a soft serif, since 7 November 2026) with Figtree text. Chaos:
 * Bungee headings, Bricolage Grotesque text, handwritten Caveat for small labels. (Bungee comes in one weight.)
 */
fun typographyFor(design: String): Typography = com.wishlist.app.ui.materialType(design)

/** The thickness of the style's lines around cards, buttons, fields and badges: thick ink in chaos, none in Quiet. */
val Look.edge: Dp get() = if (design == "chaos") 3.dp else 0.dp
