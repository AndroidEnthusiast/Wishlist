package com.wishlist.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wishlist.app.animationsOff
import kotlin.math.sin

private const val BOW = "M100 62C82 24 42 28 50 48c5 13 30 14 50 14zM100 62c18-38 58-34 50-14-5 13-30 14-50 14z"

/** The box with the name in it (our own drawing). [open]: its lid flies off. */
@Composable
internal fun GiftBox(open: Boolean, modifier: Modifier = Modifier, size: Dp = 210.dp) {
    val k = ink
    val still = animationsOff(LocalContext.current)
    val lift = remember { Animatable(0f) }
    LaunchedEffect(open) { if (open) lift.animateTo(1f, tween(if (still) 0 else 550)) else lift.snapTo(0f) }
    val bob by if (still) remember { androidx.compose.runtime.mutableFloatStateOf(0f) } else rememberInfiniteTransition(label = "box").animateFloat(0f, 6.283f, infiniteRepeatable(tween(3200, easing = LinearEasing), RepeatMode.Restart), label = "bob")
    val bow = remember { PathParser().parsePathString(BOW).toPath() }
    val body = if (k.chaos) Loud.sky else Color(0xFF8FB08A)
    val lid = if (k.chaos) Loud.hot else Color(0xFFA3C19D)
    val band = if (k.chaos) Loud.sun else Color(0xFFF5EFE2)
    val edge = if (k.chaos) Loud.ink else Color(0xFFE2D9C4)
    Canvas(modifier.size(size)) {
        scale(this.size.width / 200f, Offset.Zero) {
            val a = 1f - lift.value
            if (!k.chaos) drawOval(Color.Black.copy(alpha = 0.10f * a), Offset(28f, 175f), Size(144f, 16f))
            translate(0f, 24f * lift.value) { box(36f, 86f, 128f, 94f, 12f, body, k.chaos, a); box(88f, 86f, 24f, 94f, 0f, band, k.chaos, a) }
            translate(0f, -70f * lift.value + sin(bob) * 2f) {
                rotate(-14f * lift.value + sin(bob) * 1.2f, Offset(100f, 78f)) {
                    box(27f, 62f, 146f, 32f, 10f, lid, k.chaos, a); box(88f, 62f, 24f, 32f, 0f, band, k.chaos, a)
                    drawPath(bow, band, a); drawPath(bow, edge, a, Stroke(if (k.chaos) 4f else 2.5f))
                    drawCircle(band, 10f, Offset(100f, 58f), a); drawCircle(edge, 10f, Offset(100f, 58f), a, Stroke(if (k.chaos) 4f else 2.5f))
                }
            }
        }
    }
}

private fun DrawScope.box(x: Float, y: Float, w: Float, h: Float, r: Float, fill: Color, line: Boolean, a: Float) {
    drawRoundRect(fill, Offset(x, y), Size(w, h), CornerRadius(r), Fill, a)
    if (line) drawRoundRect(Loud.ink, Offset(x, y), Size(w, h), CornerRadius(r), Stroke(4f), a)
}

/** Confetti falling over the page for about two seconds each time [run] goes up; not with animations off. */
@Composable
internal fun Party(run: Int) {
    if (run == 0 || animationsOff(LocalContext.current)) return
    val p = remember(run) { Animatable(0f) }
    LaunchedEffect(run) { p.animateTo(1f, tween(2400, easing = LinearEasing)) }
    if (p.value >= 1f) return
    val colours = if (ink.chaos) Loud.all else listOf(Color(0xFFE8A598), Color(0xFFF0C96B), Color(0xFF8FB08A), Color(0xFF7FA8D9), Color(0xFFB9A3D6))
    Canvas(Modifier.fillMaxSize()) {
        val rnd = kotlin.random.Random(run)
        repeat(90) { i ->
            val x = rnd.nextFloat() * size.width
            val speed = 0.7f + rnd.nextFloat() * 0.8f
            val y = -rnd.nextFloat() * size.height * 0.4f + p.value * speed * size.height * 1.4f
            val at = Offset(x + sin((p.value * 6f + i) * 1.3f) * 18f, y)
            rotate(p.value * 540f * speed + i * 23f, at) { drawRoundRect(colours[i % colours.size], at - Offset(8f, 12f), Size(16f, 24f), CornerRadius(5f), alpha = 1f - p.value * 0.5f) }
        }
    }
}
