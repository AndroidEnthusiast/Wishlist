package com.wishlist.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.drawText
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import java.text.DateFormat
import java.util.Date
import kotlin.math.abs

/* A wish's price page (see PriceHistory.kt): the price history, its chart and the lowest and highest price. */

@Composable
internal fun HistoryBody(points: List<PricePoint>, currency: String, nowSec: Long, gold: Color? = null, w: Wish) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val range = remember(points, nowSec) { chartRange(points, nowSec) }
    var frac by remember(points) { mutableStateOf(1f) }
    val span = (range.t1 - range.t0).toDouble()
    val curT = range.t0 + (frac * span).toLong()
    val curP = priceAt(points, curT)
    val fmt = remember { DateFormat.getDateInstance(DateFormat.MEDIUM) }
    fun day(t: Long): String = fmt.format(Date(t * 1000))
    // A price drop counts down to the new price when the page opens (Celebrate.kt, owner 15 November 2026).
    val counting = rememberCountDown(w)
    val now = frac >= 0.995f
    val shown = if (now && counting != null) counting else curP

    // The price under your finger, big and bold (equal-width figures); without touching: today's price and its change.
    Row(verticalAlignment = Alignment.CenterVertically) {
        val atTarget = gold != null && now
        Text(
            money(shown, currency),
            style = MaterialTheme.typography.headlineMedium.number(look), fontWeight = FontWeight.Bold,
            color = if (atTarget) gold!! else cs.onSurface
        )
        val ch = changeSince(points)
        if (now && ch != null) {
            val down = ch.first < 0
            val tint = if (down) look.drop else look.rise
            Text(
                (if (down) "−" else "+") + Math.round(abs(ch.second)) + "%",
                style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = tint,
                modifier = Modifier.padding(start = 10.dp).clip(look.soft(8.dp)).background(tint.copy(alpha = 0.14f))
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            )
        }
        Spacer(Modifier.weight(1f))
        Text(if (now) tr("Now") else day(curT), style = MaterialTheme.typography.labelLarge, color = cs.onSurfaceVariant)
    }
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        PriceChart(
            points, range, frac, { frac = it },
            line = cs.primary, label = cs.onSurfaceVariant, dotInner = look.card,
            modifier = Modifier.fillMaxWidth().height(140.dp)
                .semantics { contentDescription = tr("Price history graph. Slide a finger to see the price on a date.") }
        )
        Row(Modifier.fillMaxWidth()) {
            Text(day(range.t0), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
            Spacer(Modifier.weight(1f))
            Text(tr("Today"), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant)
        }
    }
    // Only the lowest and the highest, as one quiet line (owner, 5 December 2026: "Only lowest and highest. Changes are
    // irrelevant"; the three tiles went). Not when the price never changed.
    val lo = points.minOf { it.p }
    val hi = points.maxOf { it.p }
    if (hi > lo) Text(
        tr("Lowest %s", money(lo, currency)) + " · " + tr("Highest %s", money(hi, currency)),
        style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant
    )
    val ch = changeSince(points)
    Text(
        if (ch == null) {
            if (points.size < 2) tr("Tracking since %s. No price change yet.", day(range.t0))
            else tr("Back at the first price since %s.", day(range.t0))
        } else (if (ch.first < 0) "−" else "+") + tr("%1\$s (%2\$d%%) since %3\$s", money(abs(ch.first), currency), Math.round(abs(ch.second)), day(range.t0)),
        style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant
    )
}

/**
 * A step graph (a price stays the same until the next change), redrawn for the design reset (owner, 5 December 2026:
 * "Clean steps, no grid"): a thin line in your colour with a soft fade under it, no grid or box, "Lowest" by the lowest
 * step and a dot on the price shown. Hold and slide to read the price on a day; let go and it returns to today
 * ("Slide a finger to read a price").
 */
@Composable
private fun PriceChart(
    points: List<PricePoint>,
    range: ChartRange,
    frac: Float,
    onFrac: (Float) -> Unit,
    line: Color,
    label: Color,
    dotInner: Color,
    modifier: Modifier
) {
    val measurer = androidx.compose.ui.text.rememberTextMeasurer()
    val small = MaterialTheme.typography.labelSmall.copy(color = label)
    val lowest = tr("Lowest")
    Canvas(
        modifier.pointerInput(points) {
            val padX = 8.dp.toPx()
            fun toFrac(x: Float): Float = ((x - padX) / (size.width - 2 * padX)).coerceIn(0f, 1f)
            awaitEachGesture {
                val down = awaitFirstDown()
                onFrac(toFrac(down.position.x))
                do {
                    val ev = awaitPointerEvent()
                    val ch = ev.changes.firstOrNull() ?: break
                    if (ch.pressed) {
                        onFrac(toFrac(ch.position.x))
                        ch.consume()
                    }
                } while (ch.pressed)
                onFrac(1f)
            }
        }
    ) {
        val padX = 8.dp.toPx()
        val padY = 10.dp.toPx()
        // Room under the line for the "Lowest" label.
        val padB = 18.dp.toPx()
        val w = size.width - 2 * padX
        val h = size.height - padY - padB
        val bottom = size.height
        val span = (range.t1 - range.t0).toFloat()
        val yr = (range.yMax - range.yMin).toFloat()
        fun x(t: Long): Float = padX + (t - range.t0).toFloat() / span * w
        fun y(p: Double): Float = padY + ((range.yMax - p).toFloat() / yr) * h

        fun trace(p: Path) {
            p.moveTo(x(points[0].t), y(points[0].p))
            for (i in 1 until points.size) {
                p.lineTo(x(points[i].t), y(points[i - 1].p))
                p.lineTo(x(points[i].t), y(points[i].p))
            }
            p.lineTo(x(range.t1), y(points.last().p))
        }

        val stroke = Path().also { trace(it) }
        val area = Path().also {
            trace(it)
            it.lineTo(x(range.t1), bottom)
            it.lineTo(x(points[0].t), bottom)
            it.close()
        }
        drawPath(area, androidx.compose.ui.graphics.Brush.verticalGradient(listOf(line.copy(alpha = 0.18f), line.copy(alpha = 0f)), startY = padY, endY = bottom))
        drawPath(stroke, line, style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))

        // "Lowest" under the middle of the lowest step (the latest one when it came back to it), when the price moved.
        val lo = points.minOf { it.p }
        if (points.any { it.p > lo }) {
            val i = points.indexOfLast { it.p == lo }
            val end = if (i + 1 < points.size) x(points[i + 1].t) else x(range.t1)
            val mid = (x(points[i].t) + end) / 2f
            val t = measurer.measure(lowest, small)
            val left = (mid - t.size.width / 2f).coerceIn(0f, size.width - t.size.width)
            drawText(t, topLeft = Offset(left, y(lo) + 4.dp.toPx()))
        }

        // The price shown: a dot on the line; while a finger is on it, a thin line too.
        val cx = padX + frac * w
        val curT = range.t0 + (frac * span).toLong()
        if (frac < 0.995f) drawLine(line.copy(alpha = 0.45f), Offset(cx, padY), Offset(cx, y(range.yMin)), strokeWidth = 1.dp.toPx())
        drawCircle(line, 6.dp.toPx(), Offset(cx, y(priceAt(points, curT))))
        drawCircle(dotInner, 2.5.dp.toPx(), Offset(cx, y(priceAt(points, curT))))
    }
}
