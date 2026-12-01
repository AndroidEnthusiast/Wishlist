package com.wishlist.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

/*
 * The pink piggy bank (owner, 1 December 2026; docs/decisions/prices.md "Bought and saved"): after "Mark as bought"
 * with a saving. The owner's layout: the wish's picture left, a pile of coins in the middle (the starting price above
 * it), a pink piggy bank right. Most coins slide into the picture ("Paid" under it), the rest hop into the piggy, which
 * wiggles, and "Saved" counts up under it. A new member of the little real objects (Objects.kt: light from the top
 * left, a springy settle); a rare-moment exception to "under a second": about 1.5 s, a tap skips to the end, one
 * vibration, and with Remove animations only the end picture. The scene is drawn in a 264 × 150 space, scaled to fit.
 */

/** The whole scene in milliseconds. */
internal const val PIGGY_MS = 1500

/** Coins in the pile. */
private const val COINS = 9

/** How many of the pile's coins go into the piggy: at least 1, at most all but 1, in proportion to the saving. */
internal fun piggyCoins(start: Double, saved: Double): Int {
    if (start <= 0.0 || saved <= 0.0) return 1
    return (COINS * saved / start).roundToInt().coerceIn(1, COINS - 1)
}

/** Where coin [i] of the pile sits (in the 264 × 150 space): a little pyramid, 4 + 3 + 2. */
private fun pileSpot(i: Int): Offset {
    val row = when { i < 4 -> 0; i < 7 -> 1; else -> 2 }
    val inRow = when (row) { 0 -> i; 1 -> i - 4; else -> i - 7 }
    val count = 4 - row
    val x = 132f + (inRow - (count - 1) / 2f) * 15f
    val y = 86f - row * 11f
    return Offset(x, y)
}

private val PICTURE = Offset(36f, 56f)
private val SLOT = Offset(226f, 44f)

/** Coin [i]'s flight: starts at [startMs], lasts 420 ms. Coins to the picture go first, the piggy's last. */
private fun coinStart(i: Int, toPiggy: Boolean, pigFirst: Int): Int =
    if (toPiggy) 700 + (i - pigFirst) * 90 else 250 + i * 60

/** Where coin [i] is at time [t] (ms), and how big (0 = gone). */
private fun coinAt(i: Int, t: Float, toPiggy: Boolean, pigFirst: Int): Pair<Offset, Float> {
    // The pile empties from the top down: the first coins to leave are the top ones (no coins left floating).
    val from = pileSpot(COINS - 1 - i)
    if (t < 120f) return from to (t / 120f).coerceIn(0f, 1f) // the pile pops in
    val s = coinStart(i, toPiggy, pigFirst)
    val p = ((t - s) / 420f).coerceIn(0f, 1f)
    if (p <= 0f) return from to 1f
    if (p >= 1f) return from to 0f
    val to = if (toPiggy) SLOT else PICTURE
    // Ease in-out along a little arc: a hop up into the piggy's slot, a low slide to the picture.
    val e = (1 - kotlin.math.cos(p * PI.toFloat())) / 2f
    val lift = (if (toPiggy) 26f else 14f) * sin(p * PI.toFloat())
    val pos = Offset(from.x + (to.x - from.x) * e, from.y + (to.y - from.y) * e - lift)
    return pos to (1f - 0.45f * e)
}

/** The pop-up after "Mark as bought" with a saving: the scene, the title and Done. */
@Composable
fun PiggyDialog(p: ReceivedFlow.Piggy, onDone: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDone,
        title = { Text(tr("Worth the wait"), textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth()) },
        text = { PiggyScene(p.wish, startPrice(p.wish) ?: p.paid, p.paid, p.saved) },
        // A lone button closes the dialog, so it is plain words (docs/STYLE.md "Dialogs").
        confirmButton = { TextButton(onClick = onDone) { Text(tr("Done")) } }
    )
}

/** The picture, the coins and the piggy, with "Paid" and "Saved" under them. A tap skips to the end. */
@Composable
fun PiggyScene(w: Wish, start: Double, paid: Double, saved: Double, frozenAt: Int? = null) {
    val ctx = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val still = frozenAt == null && animationsOff(ctx)
    val t = remember { Animatable(if (still) PIGGY_MS.toFloat() else (frozenAt ?: 0).toFloat()) }
    val scope = rememberCoroutineScope()
    val toPig = piggyCoins(start, saved)
    val pigFirst = COINS - toPig
    LaunchedEffect(Unit) {
        if (still || frozenAt != null) return@LaunchedEffect
        val buzzAt = coinStart(COINS - 1, true, pigFirst) + 420f
        launch {
            kotlinx.coroutines.delay(buzzAt.toLong())
            if (t.value < PIGGY_MS) haptic.performHapticFeedback(HapticFeedbackType.Confirm)
        }
        t.animateTo(PIGGY_MS.toFloat(), tween(PIGGY_MS, easing = LinearEasing))
    }
    val now = t.value
    val cur = w.currency
    val said = tr("Paid %1\$s, saved %2\$s", money(paid, cur), money(saved, cur))
    BoxWithConstraints(
        Modifier.fillMaxWidth().semantics { contentDescription = said }
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { scope.launch { t.snapTo(PIGGY_MS.toFloat()) } },
        contentAlignment = Alignment.TopCenter
    ) {
        val wDp = minOf(maxWidth, 288.dp)
        val k = wDp / 264f
        Box(Modifier.width(wDp).height(k * 150f + 8.dp)) {
            // The picture bounces a little as the paid coins arrive.
            val lastPaid = coinStart(pigFirst - 1, false, pigFirst) + 420f
            val bounce = bump(now, lastPaid)
            Box(Modifier.offset(x = 0.dp, y = k * 20f).graphicsLayer { scaleX = 1f + 0.06f * bounce; scaleY = 1f + 0.06f * bounce }) {
                WishThumb(w, k * 72f)
            }
            val ink = MaterialTheme.colorScheme.onSurfaceVariant
            // The starting price above the pile; gone before the coins hop to the piggy (they pass where it was).
            Text(
                money(start, cur), style = MaterialTheme.typography.labelLarge, color = ink, textAlign = TextAlign.Center,
                maxLines = 1, softWrap = false,
                modifier = Modifier.offset(x = k * 92f, y = k * 26f).width(k * 80f).graphicsLayer { alpha = 1f - ((now - 550f) / 200f).coerceIn(0f, 1f) }
            )
            val lastPig = coinStart(COINS - 1, true, pigFirst) + 420f
            val wiggle = bump(now, lastPig)
            Canvas(Modifier.fillMaxSize()) {
                val u = size.width / 264f
                // The piggy, wiggling as the last coin drops in.
                translate(180f * u, 34f * u) {
                    rotate(6f * sin(wiggle * 3f * PI.toFloat()) * wiggle, pivot = Offset(42f * u, 56f * u)) { drawPiggy(84f * u, 62f * u) }
                }
                for (i in 0 until COINS) {
                    val (pos, s) = coinAt(i, now, i >= pigFirst, pigFirst)
                    if (s > 0f) drawCoin(Offset(pos.x * u, pos.y * u), 9f * u * s)
                }
            }
            val paidIn = ((now - (lastPaid - 200f)) / 250f).coerceIn(0f, 1f)
            Amount(tr("Paid"), money(paid, cur), ink, MaterialTheme.colorScheme.onSurface, Modifier.offset(y = k * 100f).width(k * 76f).graphicsLayer { alpha = paidIn })
            // "Saved" counts up from 0 under the piggy.
            val count = ((now - 900f) / 600f).coerceIn(0f, 1f)
            val shown = Math.round(saved * count * 100) / 100.0
            Amount(tr("Saved"), money(shown, cur), ink, berryInk(), Modifier.offset(x = k * 182f, y = k * 100f).width(k * 80f).graphicsLayer { alpha = ((now - 800f) / 200f).coerceIn(0f, 1f) })
        }
    }
}

/** 0 → 1 → 0 over 300 ms from [at]: a small bump when something lands. */
private fun bump(now: Float, at: Float): Float {
    val p = ((now - at) / 300f).coerceIn(0f, 1f)
    return if (p <= 0f || p >= 1f) 0f else sin(p * PI.toFloat())
}

@Composable
private fun Amount(label: String, value: String, ink: Color, strong: Color, modifier: Modifier) {
    Column(modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = ink, maxLines = 1)
        // Never cut off: a long amount shrinks to fit (FitText).
        FitText(value, MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold), strong, Modifier.fillMaxWidth())
    }
}

// Colours of the drawn objects (docs/STYLE.md: fixed colours only in drawn illustrations).
private val PigBody = Color(0xFFF6A3C0)
private val PigShade = Color(0xFFE47FA5)
private val PigLight = Color(0xFFFFD6E4)
private val PigSnout = Color(0xFFF08AB0)
private val PigDeep = Color(0xFFB2456F)
private val PigEye = Color(0xFF3B2330)
private val CoinFace = Color(0xFFF2C14E)
private val CoinRim = Color(0xFFC98E14)
private val CoinShine = Color(0xFFFFE9A6)

/** One gold coin facing you, lit from the top left. */
internal fun DrawScope.drawCoin(c: Offset, r: Float) {
    drawCircle(CoinRim, r, c)
    drawCircle(CoinFace, r * 0.82f, c)
    drawCircle(CoinRim.copy(alpha = 0.55f), r * 0.55f, c, style = Stroke(r * 0.1f))
    drawCircle(CoinShine, r * 0.22f, Offset(c.x - r * 0.35f, c.y - r * 0.35f))
}

/** The pink piggy bank facing left (towards the coins), [w] × [h], lit from the top left. */
internal fun DrawScope.drawPiggy(w: Float, h: Float) {
    val u = w / 84f
    // Legs behind the body.
    for (x in listOf(18f, 30f, 52f, 64f)) {
        drawRoundRect(if (x == 30f || x == 64f) PigShade else PigBody, Offset(x * u, 46f * u), Size(9f * u, 14f * u), CornerRadius(3f * u))
    }
    // The curly tail on the right.
    val tail = Path().apply {
        moveTo(77f * u, 28f * u)
        cubicTo(86f * u, 22f * u, 86f * u, 34f * u, 80f * u, 32f * u)
        cubicTo(76f * u, 30f * u, 80f * u, 24f * u, 84f * u, 26f * u)
    }
    drawPath(tail, PigShade, style = Stroke(2.4f * u, cap = StrokeCap.Round))
    // Body: a shaded oval with a lighter top left.
    drawOval(PigShade, Offset(8f * u, 12f * u), Size(72f * u, 42f * u))
    drawOval(PigBody, Offset(8f * u, 11f * u), Size(70f * u, 39f * u))
    drawOval(PigLight.copy(alpha = 0.8f), Offset(22f * u, 15f * u), Size(26f * u, 10f * u))
    // The ear, a soft triangle.
    val ear = Path().apply { moveTo(22f * u, 16f * u); lineTo(27f * u, 2f * u); lineTo(36f * u, 13f * u); close() }
    drawPath(ear, PigShade)
    // The coin slot on top.
    drawRoundRect(PigDeep, Offset(38f * u, 11f * u), Size(18f * u, 3.4f * u), CornerRadius(1.7f * u))
    // Snout with nostrils, and the eye.
    drawOval(PigShade, Offset(0f, 24f * u), Size(15f * u, 16f * u))
    drawOval(PigSnout, Offset(1f * u, 24f * u), Size(13f * u, 15f * u))
    drawCircle(PigDeep, 1.6f * u, Offset(5.5f * u, 30f * u))
    drawCircle(PigDeep, 1.6f * u, Offset(5.5f * u, 35f * u))
    drawCircle(PigEye, 2.4f * u, Offset(21f * u, 24f * u))
    drawCircle(Color.White.copy(alpha = 0.9f), 0.8f * u, Offset(20.2f * u, 23.2f * u))
}

/** A small resting piggy (Home's "Saved" line): the same drawing, [size] wide. */
@Composable
fun PiggyIcon(size: Dp, modifier: Modifier = Modifier) {
    Canvas(modifier.size(size, size * 62f / 84f)) { drawPiggy(this.size.width, this.size.height) }
}
