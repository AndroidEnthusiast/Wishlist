package com.wishlist.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wishlist.app.animationsOff
import com.wishlist.app.tr
import kotlinx.coroutines.launch

/*
 * Holding something (a wish, a message, a friend; owner, 1 January 2027): it lifts up, the rest blurs and a small menu
 * unfolds next to it. Hold, slide to a choice and let go works in one movement; letting go without sliding leaves the
 * menu open to tap in.
 */

@Stable
class HoldState {
    /** What is held (its own key), or null. */
    var key by mutableStateOf<Any?>(null)
        private set
    internal var at by mutableStateOf(Rect.Zero)
    internal var hot by mutableStateOf<Int?>(null)
    internal val rows = HashMap<Int, Rect>()
    internal var chosen by mutableStateOf<Int?>(null)
    fun lift(k: Any, from: Rect) { rows.clear(); hot = null; chosen = null; at = from; key = k }
    fun drop() { key = null; hot = null; chosen = null }
    internal fun over(p: Offset) { hot = rows.entries.firstOrNull { it.value.contains(p) }?.key }
    internal fun up() { hot?.let { chosen = it } }
}

@Composable fun rememberHold() = remember { HoldState() }

/** Tap opens, holding lifts ([key]); the finger that held may slide on to the menu. */
fun Modifier.holdable(h: HoldState, key: Any, label: String? = null, enabled: Boolean = true, onTap: () -> Unit): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    var at by remember { mutableStateOf(Rect.Zero) }
    onGloballyPositioned { at = it.boundsInRoot() }
        .pointerInput(key, h) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                while (true) {
                    val e = awaitPointerEvent(PointerEventPass.Initial)
                    val c = e.changes.firstOrNull { it.id == down.id } ?: break
                    if (h.key == key) {
                        if ((c.position - down.position).getDistance() > viewConfiguration.touchSlop) h.over(at.topLeft + c.position)
                        if (!c.pressed) { h.up(); break }
                    } else if (!c.pressed) break
                }
            }
        }
        .tap(label = label, onHold = if (!enabled) null else ({ haptic.performHapticFeedback(HapticFeedbackType.LongPress); h.lift(key, at) }), onTap = onTap)
}

/**
 * The lifted thing ([content], drawn again over the blurred page) with its menu. [top]: a row above the choices
 * (reactions). [second]: what a choice leads to in the same menu ("How did you get it?").
 */
@Composable
fun HoldMenu(h: HoldState, choices: List<Choice>, width: Dp = 268.dp, title: String? = null, top: (@Composable (close: ((() -> Unit)?) -> Unit) -> Unit)? = null, onClose: () -> Unit = {}, content: @Composable () -> Unit) {
    if (h.key == null) return
    val layers = LocalLayers.current
    DisposableEffect(Unit) { layers?.let { it.blurs++ }; onDispose { layers?.let { it.blurs-- } } }
    Over {
        val k = ink
        val still = animationsOff(LocalContext.current)
        val t = remember { Animatable(if (still) 1f else 0f) }
        val scope = rememberCoroutineScope()
        var going by remember { mutableStateOf(false) }
        fun close(then: (() -> Unit)?) {
            if (going) return
            going = true
            scope.launch { t.animateTo(0f, tween(if (still) 0 else 170)); h.drop(); onClose(); then?.invoke() }
        }
        LaunchedEffect(Unit) { t.animateTo(1f, spring(0.72f, Spring.StiffnessMediumLow)) }
        LaunchedEffect(h.chosen) { h.chosen?.let { n -> h.hot = null; h.chosen = null; choices.getOrNull(n)?.let { c -> if (c.stay) c.onTap() else close(c.onTap) } } }
        BackHandler { close(null) }
        Box(
            Modifier.fillMaxSize().graphicsLayer { alpha = t.value.coerceIn(0f, 1f) }.background(k.page.copy(alpha = if (android.os.Build.VERSION.SDK_INT >= 31) 0.5f else 0.9f))
                .semantics { onClick(tr("Close")) { close(null); true } }.pointerInput(Unit) { detectTapGestures { close(null) } }
        )
        val shape = RoundedCornerShape(if (k.chaos) 18.dp else 24.dp)
        val from = h.at
        Layout({
            Box(Modifier.graphicsLayer { clip = false }) { content() }
            Box(
                Modifier.graphicsLayer { alpha = (t.value * 1.6f).coerceIn(0f, 1f) }
                    .then(if (k.chaos) Modifier else Modifier.shadow(18.dp, shape, ambientColor = Color.Black.copy(alpha = .35f), spotColor = Color.Black.copy(alpha = .35f)))
                    .block(k, shape, k.raised, 5.dp).pointerInput(Unit) { detectTapGestures { } }
            ) {
                Column(Modifier.width(width).padding(6.dp)) {
                    top?.invoke(::close)
                    if (title != null) Small(title, Modifier.padding(start = 13.dp, top = 10.dp, bottom = 4.dp), size = 14.5f, weight = W6)
                    choices.forEachIndexed { n, c ->
                        if (c.line) Box(Modifier.padding(horizontal = 13.dp, vertical = 5.dp).fillMaxWidth().height(1.dp).background(k.line))
                        Box(
                            Modifier.onGloballyPositioned { h.rows[n] = it.boundsInRoot() }.clip(RoundedCornerShape(17.dp))
                                .background(if (h.hot == n) (if (k.chaos) Loud.lime else k.softRaised) else Color.Transparent)
                        ) { ChoiceRow(c) { if (c.stay) c.onTap() else close(c.onTap) } }
                    }
                }
            }
        }, Modifier.fillMaxSize()) { m, c ->
            val edge = 14.dp.roundToPx(); val gap = 18.dp.roundToPx(); val high = 40.dp.roundToPx()
            val menu = m[1].measure(Constraints(maxWidth = c.maxWidth - 2 * edge, maxHeight = (c.maxHeight * 0.8f).toInt()))
            val card = m[0].measure(Constraints.fixedWidth(from.width.toInt().coerceAtLeast(1)))
            val w = c.maxWidth; val floor = c.maxHeight - 28.dp.roundToPx()
            // Under the thing when it fits (moving it up when needed), otherwise above it.
            val room = floor - high - menu.height - gap
            val small = (room.toFloat() / card.height).coerceIn(0.35f, 1.05f)
            val cardH = (card.height * small).toInt()
            val need = (from.top + cardH + gap + menu.height - floor).coerceAtLeast(0f)
            val above = need > from.height * 0.9f && from.top - gap - menu.height > high
            val toY = if (above) from.top else (from.top - need).coerceAtLeast(high.toFloat())
            val left = from.center.x < w / 2f
            val wide = from.width > w * 0.7f
            val menuX = (if (wide) (if (left) from.left else from.right - menu.width) else if (left) from.left else from.right - menu.width).toInt().coerceIn(edge, (w - edge - menu.width).coerceAtLeast(edge))
            val menuY = if (above) (toY - gap - menu.height).toInt() else (toY + cardH + gap).toInt()
            layout(w, c.maxHeight) {
                card.placeWithLayer(from.left.toInt(), from.top.toInt()) {
                    translationY = (toY - from.top) * t.value
                    val s = 1f + (small - 1f) * t.value; scaleX = s; scaleY = s
                    transformOrigin = TransformOrigin(if (left) 0f else 1f, 0f)
                }
                menu.placeWithLayer(menuX, menuY) {
                    val s = 0.3f + 0.7f * t.value; scaleX = s; scaleY = s
                    transformOrigin = TransformOrigin(if (left) 0.2f else 0.8f, if (above) 1f else 0f)
                }
            }
        }
    }
}
