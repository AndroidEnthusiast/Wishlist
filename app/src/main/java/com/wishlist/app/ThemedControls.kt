package com.wishlist.app

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider as M3Slider
import androidx.compose.material3.SliderColors
import androidx.compose.material3.SliderDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier

/* The style's menus, tick boxes, choice circles, chips, tabs, spinners, progress bars, dividers and sliders (see Themed.kt). */

/* The menu (⋮ and the pick-one lists) is a bottom sheet since 21 November 2026: MenuSheet.kt. */

/** A slider in the style's colour (a colour given, as for brightness in the colour picker, stays). */
@Composable
fun Slider(
    value: Float, onValueChange: (Float) -> Unit, modifier: Modifier = Modifier,
    valueRange: ClosedFloatingPointRange<Float> = 0f..1f, colors: SliderColors? = null
) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val col = if (look.design == "chaos") look.line else cs.primary
    M3Slider(
        value, onValueChange, modifier, valueRange = valueRange,
        colors = colors ?: SliderDefaults.colors(thumbColor = col, activeTrackColor = col, inactiveTrackColor = cs.primaryContainer)
    )
}
