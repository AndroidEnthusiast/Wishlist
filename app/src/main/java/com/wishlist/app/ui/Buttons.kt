package com.wishlist.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/* Buttons and icons of the overhaul: slim pills (owner, 1 January 2027), at least 48 dp to tap. */

/** An icon in the style's line. */
@Composable
fun Pic(g: Glyph, modifier: Modifier = Modifier, size: Dp = 22.dp, tint: Color = Color.Unspecified, filled: Boolean = false, label: String? = null) {
    val k = ink
    Icon(if (filled) g.filled else if (k.chaos) g.heavy else g.line, label, modifier.size(size), tint = if (tint == Color.Unspecified) k.ink else tint)
}

/** An icon you can tap. */
@Composable
fun IconTap(g: Glyph, label: String, modifier: Modifier = Modifier, size: Dp = 22.dp, tint: Color = Color.Unspecified, enabled: Boolean = true, dot: Boolean = false, filled: Boolean = false, onTap: () -> Unit) {
    val k = ink
    Box(modifier.size(48.dp).clip(CircleShape).tap(enabled = enabled, onTap = onTap).semantics { contentDescription = label }, contentAlignment = Alignment.Center) {
        Pic(g, size = size, tint = tint, filled = filled, modifier = if (enabled) Modifier else Modifier.alpha(0.35f))
        if (dot) Box(Modifier.align(Alignment.TopEnd).padding(top = 11.dp, end = 11.dp).size(11.dp).clip(CircleShape).background(k.page).padding(1.5.dp).clip(CircleShape).background(if (k.chaos) Loud.hot else k.accent))
    }
}

/** The one main button of a screen or sheet, full width. */
@Composable
fun BigButton(text: String, modifier: Modifier = Modifier, icon: Glyph? = null, enabled: Boolean = true, danger: Boolean = false, soft: Boolean = false, busy: Boolean = false, onTap: () -> Unit) {
    val k = ink
    val fill = if (soft) (if (k.chaos) k.card else k.soft) else if (danger) (if (k.chaos) Color(0xFFFF6B6B) else k.danger) else k.button
    val on = if (soft) k.ink else if (danger) (if (k.chaos) Loud.ink else k.onDanger) else k.onButton
    Row(
        modifier.fillMaxWidth().alpha(if (enabled) 1f else 0.38f).block(k, round(24.dp), fill, 5.dp).tap(enabled = enabled && !busy, onTap = onTap)
            .heightIn(min = 48.dp).padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(9.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically
    ) {
        if (busy) Spinner(18.dp, on)
        icon?.let { Pic(it, size = 20.dp, tint = on) }
        Words(text, size = 16f, weight = if (k.chaos) W7 else W6, color = on, align = TextAlign.Center, line = 1.2f, max = 2)
    }
}

/** Words as a full-width button, for the way out next to a [BigButton]. */
@Composable
fun PlainButton(text: String, modifier: Modifier = Modifier, danger: Boolean = false, color: Color = Color.Unspecified, onTap: () -> Unit) {
    val k = ink
    Box(modifier.fillMaxWidth().clip(CircleShape).tap(onTap = onTap).heightIn(min = 48.dp).padding(horizontal = 12.dp), contentAlignment = Alignment.Center) {
        Name(text, color = if (danger) k.danger else if (color != Color.Unspecified) color else k.ink, size = 15.5f, align = TextAlign.Center)
    }
}

/** A slim pill, as wide as its words. [strong]: filled. [on]: chosen (null: not a choice). */
@Composable
fun Pill(
    text: String, modifier: Modifier = Modifier, icon: Glyph? = null, strong: Boolean = false, on: Boolean? = null, enabled: Boolean = true, danger: Boolean = false,
    over: Boolean = false, lead: (@Composable RowScope.() -> Unit)? = null, onTap: () -> Unit
) {
    val k = ink
    val fill = when { strong -> k.button; on == true -> k.tint; k.chaos -> k.card; over -> k.raised; LocalSheet.current != null && k.dark -> k.softRaised; else -> k.soft }
    val col = when { strong -> k.onButton; on == true -> k.onTint; danger -> k.danger; else -> k.ink }
    Row(
        modifier.alpha(if (enabled) 1f else 0.45f).tap(enabled = enabled, onTap = onTap)
            .semantics { if (on != null) this[androidx.compose.ui.semantics.SemanticsProperties.Selected] = on }
            .padding(vertical = 3.dp).block(k, round(22.dp), fill, if (on == false) 0.dp else 3.dp, if (on != null) 2.dp else 3.dp)
            .heightIn(min = 42.dp).padding(start = if (icon != null || lead != null) 13.dp else 17.dp, end = 17.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally)
    ) {
        lead?.invoke(this)
        icon?.let { Pic(it, size = 18.dp, tint = col) }
        Words(text, size = 14.5f, weight = if (k.chaos) W7 else W6, color = col, max = 1, line = 1.25f)
    }
}

@Composable
fun Spinner(size: Dp = 26.dp, color: Color = Color.Unspecified) =
    androidx.compose.material3.CircularProgressIndicator(Modifier.size(size), if (color == Color.Unspecified) ink.accent else color, strokeWidth = (size.value / 9).dp)
