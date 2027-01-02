package com.wishlist.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.wishlist.app.animationsOff
import com.wishlist.app.label
import com.wishlist.app.tr
import kotlinx.coroutines.launch

/* Menus that unfold where you tapped (owner, 1 January 2027: "The menu that unfolds where you tap"), and questions. */

/** One row of a menu. [on]: ticked (null: not a choice). [line]: a line above it. */
class Choice(
    val label: String, val icon: Glyph? = null, val danger: Boolean = false, val on: Boolean? = null, val line: Boolean = false,
    val stay: Boolean = false, val onTap: () -> Unit
)

/** Where a menu unfolds from: put [spot] on the button; [open] shows it. */
@Stable
class FoldState {
    var open by mutableStateOf(false)
    internal var at by mutableStateOf(Rect.Zero)
    fun toggle() { open = !open }
}

@Composable fun rememberFold() = remember { FoldState() }

fun Modifier.foldsFrom(f: FoldState): Modifier = onGloballyPositioned { f.at = it.boundsInRoot() }

/** The menu of [f]: [choices] under (or above) the button it hangs on. [head]: something above them. */
@Composable
fun Fold(f: FoldState, choices: List<Choice>, width: Dp = 236.dp, head: (@Composable (close: () -> Unit) -> Unit)? = null) {
    if (f.open) FoldAt(f.at, choices, width, head) { f.open = false }
}

@Composable
fun FoldAt(at: Rect, choices: List<Choice>, width: Dp = 236.dp, head: (@Composable (close: () -> Unit) -> Unit)? = null, dim: Boolean = true, onClose: () -> Unit) = Over {
    val k = ink
    Floating(at, width, dim, onClose) { close ->
        if (head != null) head { close(null) }
        choices.forEach { c ->
            if (c.line) Box(Modifier.padding(horizontal = 13.dp, vertical = 5.dp).fillMaxWidth().height(1.dp).background(k.line))
            ChoiceRow(c) { if (c.stay) c.onTap() else close(c.onTap) }
        }
    }
}

@Composable
internal fun ChoiceRow(c: Choice, onTap: () -> Unit) {
    val k = ink
    val col = if (c.danger) k.danger else k.ink
    Row(
        Modifier.fillMaxWidth().clip(RoundedCornerShape(17.dp)).tap(sink = false, role = if (c.on != null) androidx.compose.ui.semantics.Role.RadioButton else androidx.compose.ui.semantics.Role.Button) { onTap() }
            .semantics { if (c.on != null) this[androidx.compose.ui.semantics.SemanticsProperties.Selected] = c.on }
            .heightIn(min = 50.dp).padding(horizontal = 13.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        c.icon?.let { Pic(it, tint = col) }
        Name(c.label, Modifier.weight(1f), size = 15.5f, color = col)
        if (c.on == true) Pic(Icons.check, tint = k.accent)
    }
}

/** A box floating by [at] (or in the middle when that is empty), growing out of the corner nearest to it. */
@Composable
internal fun Floating(at: Rect, width: Dp, dim: Boolean, onClose: () -> Unit, content: @Composable (close: ((() -> Unit)?) -> Unit) -> Unit) {
    val k = ink
    val still = animationsOff(LocalContext.current)
    val grow = remember { Animatable(if (still) 1f else 0f) }
    val scope = rememberCoroutineScope()
    var going by remember { mutableStateOf(false) }
    val close: ((() -> Unit)?) -> Unit = { then ->
        if (!going) { going = true; scope.launch { grow.animateTo(0f, tween(if (still) 0 else 130)); onClose(); then?.invoke() } }
    }
    LaunchedEffect(Unit) { grow.animateTo(1f, spring(0.78f, Spring.StiffnessMediumLow)) }
    BackHandler { close(null) }
    var origin by remember { mutableStateOf(TransformOrigin.Center) }
    val shape = RoundedCornerShape(if (k.chaos) 18.dp else 24.dp)
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = grow.value.coerceIn(0f, 1f) }
            .background(if (!dim) Color.Transparent else Color.Black.copy(alpha = if (k.dark || k.chaos) 0.5f else if (at == Rect.Zero) 0.42f else 0.16f))
            .semantics { onClick(tr("Close")) { close(null); true } }
            .pointerInput(Unit) { detectTapGestures { close(null) } })
        Layout({
            Box(
                Modifier.graphicsLayer {
                    val g = 0.25f + 0.75f * grow.value
                    scaleX = g; scaleY = g; alpha = (grow.value * 2f).coerceIn(0f, 1f); transformOrigin = origin
                }.then(if (k.chaos) Modifier else Modifier.shadow(18.dp, shape, ambientColor = Color.Black.copy(alpha = .35f), spotColor = Color.Black.copy(alpha = .35f)))
                    .block(k, shape, k.raised, 5.dp).pointerInput(Unit) { detectTapGestures { } }
            ) { Column(Modifier.width(width).verticalScroll(rememberScrollState()).padding(6.dp)) { content(close) } }
        }, Modifier.fillMaxSize()) { m, c ->
            val edge = 12.dp.roundToPx(); val gap = 8.dp.roundToPx(); val top = 44.dp.roundToPx()
            val p = m.first().measure(c.copy(minWidth = 0, minHeight = 0, maxWidth = c.maxWidth - 2 * edge, maxHeight = (c.maxHeight * 0.86f).toInt()))
            val w = c.maxWidth; val h = c.maxHeight
            val x: Int; val y: Int
            if (at == Rect.Zero) { x = (w - p.width) / 2; y = (h - p.height) / 2; origin = TransformOrigin.Center } else {
                val left = at.center.x < w / 2f
                val wide = at.width > p.width * 0.8f
                x = (if (wide) at.center.x.toInt() - p.width / 2 else if (left) at.left.toInt() else at.right.toInt() - p.width).coerceIn(edge, (w - edge - p.width).coerceAtLeast(edge))
                val under = at.bottom.toInt() + gap
                val fits = under + p.height <= h - edge * 3
                y = (if (fits) under else at.top.toInt() - gap - p.height).coerceIn(top, (h - edge * 2 - p.height).coerceAtLeast(top))
                origin = TransformOrigin(((at.center.x - x) / p.width).coerceIn(0f, 1f), if (y >= at.center.y) 0f else 1f)
            }
            layout(w, h) { p.place(x, y) }
        }
    }
}

/** A question: what happens, in words, about [wish] when given; [yes] does it (red), [no] leaves everything as it is. */
@Composable
fun Ask(title: String, text: String?, yes: String, no: String = tr("Cancel"), danger: Boolean = true, at: Rect = Rect.Zero, wish: com.wishlist.app.Wish? = null, onNo: () -> Unit, onYes: () -> Unit) = Over {
    Floating(at, 296.dp, true, onNo) { close ->
        Column(Modifier.padding(start = 14.dp, end = 14.dp, top = 14.dp, bottom = 6.dp)) {
            Title(title, size = 20f)
            // The gift it is about, with its photo (owner, 25 November 2026).
            if (wish != null) Row(Modifier.padding(top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                Photo(wish.image, Modifier.size(64.dp), corner = 16.dp, label = null)
                Name(wish.label, Modifier.weight(1f).padding(start = 12.dp))
            }
            if (text != null) Small(text, Modifier.padding(top = if (wish != null) 12.dp else 6.dp), size = 15f)
            BigButton(yes, Modifier.padding(top = 16.dp), danger = danger) { close(onYes) }
            PlainButton(no, Modifier.padding(top = 2.dp)) { close(null) }
        }
    }
}
