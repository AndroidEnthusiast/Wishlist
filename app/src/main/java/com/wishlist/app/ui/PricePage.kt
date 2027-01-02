package com.wishlist.app.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wishlist.app.DropAlerts
import com.wishlist.app.History
import com.wishlist.app.PriceDialogState
import com.wishlist.app.PricePoint
import com.wishlist.app.TargetState
import com.wishlist.app.Targets
import com.wishlist.app.Wish
import com.wishlist.app.money
import com.wishlist.app.tr
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** A wish's price over time and when to tell you it got cheaper (owner, 2 January 2027). */
@Composable
internal fun PricePage(w: Wish, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val st = remember(w.id) { PriceDialogState(ctx, w) }
    LaunchedEffect(w.id, w.price) { st.loadChecked() }
    val saved = History.of(w.id)
    val points = remember(saved, w.price) {
        val p = w.price
        if (saved.isEmpty() && p != null) listOf(PricePoint(w.id / 1000, p)) else saved
    }
    if (st.askReport) Ask(
        tr("Is this price wrong?"), tr("You can send the shop’s page as your phone sees it, so we can find out what went wrong. Nothing about you or your wishlists is sent."),
        tr("Send"), danger = false, onNo = { st.askReport = false }
    ) { st.report() }
    Sheet(onClose, tr("Price history")) {
        if (points.isEmpty()) Small(tr("No price yet. Add a price to this wish and its history starts there."), size = 15f)
        else PriceLine(points, w)
        if (w.price != null && w.url.isNotBlank()) Cheaper(w)
        Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Small(st.checkedLine.orEmpty(), Modifier.weight(1f))
            if (w.url.isNotBlank()) Words(if (st.reporting) tr("Sending…") else tr("Wrong price?"), Modifier.tap(enabled = !st.reporting) { st.askReport = true }.heightIn(min = 48.dp).padding(vertical = 13.dp), size = 15f, weight = W6)
        }
    }
}

private fun day(t: Long, long: Boolean = false) = SimpleDateFormat(if (long) "d MMMM" else "d MMM", Locale.UK).format(Date(t * 1000))
private fun short(p: Double, cur: String) = money(p, cur).removeSuffix(".00")

/** The line: a step at every change; prices and dates only where it got cheaper. A finger on it shows that day. */
@Composable
private fun PriceLine(points: List<PricePoint>, w: Wish) {
    val k = ink
    val now = remember { System.currentTimeMillis() / 1000 }
    val first = points.first()
    val last = points.last()
    val t0 = first.t
    val span = (now - t0).coerceAtLeast(86_400L).toDouble()
    val lo = points.minOf { it.p }; val hi = points.maxOf { it.p }
    var at by remember { mutableStateOf<Float?>(null) }
    val shown = at?.let { f -> points.lastOrNull { it.t <= t0 + span * f } } ?: last
    Row(Modifier.padding(top = 2.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Title(money(shown.p, w.currency), size = 30f)
        Small(if (at != null) day((t0 + span * at!!).toLong(), true) else if (points.size > 1 && last.p <= lo) tr("Lowest so far") else tr("Today"), Modifier.padding(bottom = 4.dp), size = 15f)
    }
    val diff = shown.p - first.p
    Words(
        when {
            points.size < 2 -> tr("The same since you added it on %s", day(t0, true))
            diff < -0.005 -> tr("%s cheaper than when you added it", short(-diff, w.currency))
            diff > 0.005 -> tr("%s more than when you added it", short(diff, w.currency))
            else -> tr("The same as when you added it")
        }, Modifier.padding(top = 2.dp, bottom = 12.dp), color = if (diff < -0.005) k.good else k.muted
    )
    if (points.size < 2) return
    val drops = points.filterIndexed { i, p -> i > 0 && p.p < points[i - 1].p }
    val line = if (k.chaos) Loud.hot else k.accent
    val said = tr("Price over time, from %1\$s to %2\$s", money(first.p, w.currency), money(last.p, w.currency))
    BoxWithConstraints(Modifier.fillMaxWidth().height(182.dp).semantics { contentDescription = said }) {
        val axis = 58.dp
        val wide = maxWidth - axis
        fun y(p: Double): Float = if (hi - lo < 0.005) 75f else (12 + (hi - p) / (hi - lo) * 124).toFloat()
        fun x(t: Long): Float = ((t - t0) / span).toFloat().coerceIn(0f, 1f)
        val ys = ArrayList<Pair<Float, String>>(); val xs = ArrayList<Pair<Float, String>>()
        for (d in drops.asReversed() + first) {
            val yy = y(d.p); if (ys.all { kotlin.math.abs(it.first - yy) > 19f }) ys.add(yy to short(d.p, w.currency))
            if (d !== first || drops.isEmpty()) { val xx = x(d.t) * wide.value; if (xs.all { kotlin.math.abs(it.first - xx) > 56f }) xs.add(xx to day(d.t)) }
        }
        ys.forEach { (v, s) -> Small(s, Modifier.offset(y = (v - 10).dp).width(axis - 6.dp), size = 13f, max = 1) }
        xs.forEach { (v, s) -> Small(s, Modifier.offset(x = axis + (v - 20f).coerceIn(-4f, (wide.value - 46f).coerceAtLeast(0f)).dp, y = 158.dp), size = 13f, max = 1) }
        Canvas(Modifier.offset(x = axis).width(wide).height(150.dp).pointerInput(points) {
            awaitEachGesture {
                val d = awaitFirstDown()
                at = (d.position.x / size.width).coerceIn(0f, 1f); d.consume()
                while (true) {
                    val c = awaitPointerEvent().changes.firstOrNull { it.id == d.id } ?: break
                    if (!c.pressed) break
                    at = (c.position.x / size.width).coerceIn(0f, 1f); c.consume()
                }
                at = null
            }
        }) {
            val p = Path()
            points.forEachIndexed { i, q ->
                val px = x(q.t) * size.width; val py = y(q.p).dp.toPx()
                if (i == 0) p.moveTo(px, py) else { p.lineTo(px, y(points[i - 1].p).dp.toPx()); p.lineTo(px, py) }
            }
            p.lineTo(size.width, y(last.p).dp.toPx())
            val area = Path().apply { addPath(p); lineTo(size.width, size.height); lineTo(0f, size.height); close() }
            drawPath(area, line.copy(alpha = 0.12f))
            drawPath(p, line, style = Stroke(3.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round))
            at?.let { f ->
                val px = f * size.width
                drawLine(k.muted, Offset(px, 0f), Offset(px, size.height), 1.dp.toPx())
                drawCircle(k.card, 8.dp.toPx(), Offset(px, y(shown.p).dp.toPx())); drawCircle(line, 5.5.dp.toPx(), Offset(px, y(shown.p).dp.toPx()))
            }
        }
    }
}

/** "Tell me when it gets cheaper": any drop, or only from a target price. */
@Composable
private fun Cheaper(w: Wish) {
    val ctx = LocalContext.current
    var on by remember(w.id) { mutableStateOf(DropAlerts.on(ctx, w.id)) }
    var typing by remember(w.id) { mutableStateOf(false) }
    val t = remember(w.id) { TargetState(ctx, w) }
    val target = Targets.all[w.id]
    val f = remember { FocusRequester() }
    Gap(8.dp)
    SwitchLine(tr("Tell me when it gets cheaper"), on) { on = it; typing = false; DropAlerts.set(ctx, w, it); if (!it) t.remove() }
    if (!on) return
    Segments(listOf(tr("Any drop"), if (target != null && !typing) tr("Target price %s", short(target, w.currency)) else tr("Target price")), if (typing || target != null) 1 else 0, Modifier.padding(top = 4.dp)) { i ->
        if (i == 0) { t.remove(); typing = false } else typing = true
    }
    if (typing) {
        FocusSoon(f)
        Field(tr("Target price"), t.text, { t.text = it.take(10); t.err = null }, Modifier.padding(top = 12.dp), hint = tr("For example %s", short(Math.round((w.price ?: 0.0) * 0.85).toDouble(), w.currency)), error = t.err, type = KeyboardType.Decimal, focus = f, onDone = { if (t.save()) typing = false })
        BigButton(tr("Save"), Modifier.padding(top = 10.dp), soft = true) { if (t.save()) typing = false }
    }
}
