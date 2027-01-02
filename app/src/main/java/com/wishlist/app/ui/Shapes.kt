package com.wishlist.app.ui

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.graphics.drawOutline
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wishlist.app.hardShadow
import com.wishlist.app.pressScale

/* The shapes of the overhaul: soft and lineless in the calm style, ink lines and hard shadows in Gen Z chaos. */

/** A rounded corner; chaos uses its own tighter ones. */
@Composable
fun round(calm: Dp, chaos: Dp = 14.dp): Shape = RoundedCornerShape(if (ink.chaos) chaos else calm)

/** A filled shape. Chaos adds its line ([line]) and its hard shadow ([depth]). */
fun Modifier.block(k: Ink, shape: Shape, fill: Color, depth: Dp = 4.dp, line: Dp = 3.dp): Modifier =
    if (k.chaos) (if (depth > 0.dp) hardShadow(k.shadow, shape, depth) else this).clip(shape).background(fill).insideLine(line, k.ink, shape)
    else clip(shape).background(fill)

/** A line exactly along the inside of a shape that is already clipped to it (corners and all). */
internal fun Modifier.insideLine(width: Dp, color: Color, shape: Shape): Modifier = if (width <= 0.dp) this else clip(shape).drawWithCache {
    val o = shape.createOutline(size, layoutDirection, this)
    val s = androidx.compose.ui.graphics.drawscope.Stroke(width.toPx() * 2)
    onDrawWithContent { drawContent(); drawOutline(o, color, style = s) }
}

private val TILTS = listOf(-1.2f, 1.2f, -0.8f, 0.9f)

/** How crooked chaos hangs card number [i]; the calm style hangs straight. */
fun Ink.tilt(i: Int): Float = if (chaos) TILTS[Math.floorMod(i, TILTS.size)] else 0f

/** Chaos puts everything on a tilted card (owner, 1 January 2027); the calm style has no card at all. */
fun Modifier.loudCard(k: Ink, i: Int = 0, radius: Dp = 18.dp, fill: Color = k.card): Modifier =
    if (!k.chaos) this else rotate(k.tilt(i)).block(k, RoundedCornerShape(radius), fill, 5.dp)

/** A tap (and a long press), sinking a little while pressed. */
@OptIn(ExperimentalFoundationApi::class)
fun Modifier.tap(label: String? = null, role: Role? = Role.Button, enabled: Boolean = true, sink: Boolean = true, onHold: (() -> Unit)? = null, onTap: () -> Unit): Modifier = composed {
    (if (sink) this.pressScale() else this).combinedClickable(
        enabled = enabled, onClickLabel = label, role = role, onLongClick = onHold, onClick = onTap
    )
}
