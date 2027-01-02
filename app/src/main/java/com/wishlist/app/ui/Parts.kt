package com.wishlist.app.ui

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import com.wishlist.app.tr

/* Rows, choices and bars of the overhaul. */

/** The top of a page that opened from another: back at the left, [actions] at the right. */
@Composable
fun Bar(onBack: (() -> Unit)?, modifier: Modifier = Modifier, title: String? = null, close: Boolean = false, actions: @Composable RowScope.() -> Unit = {}) {
    Row(modifier.fillMaxWidth().height(58.dp).padding(start = 8.dp, end = 8.dp, top = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        if (onBack != null) IconTap(if (close) Icons.down else Icons.back, if (close) tr("Close") else tr("Back"), onTap = onBack)
        if (title != null) Name(title, Modifier.weight(1f).padding(horizontal = 6.dp), size = 18f, max = 1) else Spacer(Modifier.weight(1f))
        actions()
    }
}

/** One row: something at the start, a name with a line under it, something at the end. Chaos: a tilted card. */
@Composable
fun RowItem(
    name: String, modifier: Modifier = Modifier, sub: String? = null, subColor: Color = Color.Unspecified, i: Int = 0, max: Int = 1,
    lead: (@Composable () -> Unit)? = null, end: (@Composable RowScope.() -> Unit)? = null, under: (@Composable ColumnScope.() -> Unit)? = null,
    onHold: (() -> Unit)? = null, minHeight: Dp = 74.dp, label: String? = null, onTap: (() -> Unit)?
) {
    val k = ink
    Row(
        modifier.fillMaxWidth().padding(bottom = if (k.chaos) 15.dp else 0.dp).loudCard(k, i).clip(RoundedCornerShape(20.dp))
            .then(if (onTap != null) Modifier.tap(label = label, onHold = onHold, onTap = onTap) else Modifier)
            .heightIn(min = minHeight).padding(vertical = 9.dp, horizontal = if (k.chaos) 12.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        lead?.invoke()
        Column(Modifier.weight(1f)) {
            Name(name, max = max)
            if (!sub.isNullOrEmpty()) Small(sub, Modifier.padding(top = 2.dp), color = subColor, max = 2)
            under?.invoke(this)
        }
        end?.invoke(this)
    }
}

/** A line with a name at the left and its value at the right (settings and forms). */
@Composable
fun ValueLine(name: String, value: String? = null, modifier: Modifier = Modifier, danger: Boolean = false, icon: Glyph? = null, note: String? = null, more: Boolean = true, strong: Boolean = false, onTap: () -> Unit) {
    val k = ink
    val card = k.chaos && LocalSheet.current == null
    Row(
        modifier.fillMaxWidth().padding(bottom = if (card) 9.dp else 0.dp).then(if (card) Modifier.block(k, RoundedCornerShape(14.dp), k.card, 0.dp) else Modifier.clip(RoundedCornerShape(14.dp)))
            .tap(sink = false, onTap = onTap).heightIn(min = 54.dp).padding(vertical = 8.dp, horizontal = if (card) 12.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        icon?.let { Pic(it, tint = if (danger) k.danger else k.ink) }
        Column(Modifier.weight(1f)) {
            Name(name, size = 15.5f, color = if (danger) k.danger else k.ink)
            if (note != null) Small(note, size = 13.5f)
        }
        if (value != null) Small(if (more) "$value ›" else value, Modifier.widthIn(max = 190.dp), size = 14.5f, max = 1, align = TextAlign.End, color = if (strong) k.accent else k.muted, weight = if (strong) W6 else W4)
        else if (more && !danger) Small("›", size = 17f)
    }
}

/** A name with a switch. */
@Composable
fun SwitchLine(name: String, on: Boolean, modifier: Modifier = Modifier, icon: Glyph? = null, note: String? = null, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    val k = ink
    val card = k.chaos && LocalSheet.current == null
    Row(
        modifier.fillMaxWidth().padding(bottom = if (card) 9.dp else 0.dp).then(if (card) Modifier.block(k, RoundedCornerShape(14.dp), k.card, 0.dp) else Modifier.clip(RoundedCornerShape(14.dp)))
            .tap(sink = false, role = Role.Switch, enabled = enabled) { onChange(!on) }.semantics { toggleableState = ToggleableState(on) }
            .heightIn(min = 54.dp).padding(vertical = 8.dp, horizontal = if (card) 12.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        icon?.let { Pic(it) }
        Column(Modifier.weight(1f)) {
            Name(name, size = 15.5f)
            if (note != null) Small(note, size = 13.5f)
        }
        Knob(on)
    }
}

/** The switch itself. */
@Composable
fun Knob(on: Boolean) {
    val k = ink
    val x by animateDpAsState(if (on) 19.dp else 0.dp, label = "switch")
    if (k.chaos) Box(Modifier.size(50.dp, 30.dp).clip(CircleShape).background(if (on) Loud.lime else k.card).insideLine(2.5.dp, k.ink, CircleShape).padding(5.5.dp)) {
        Box(Modifier.offset(x = x).size(19.dp).clip(CircleShape).background(if (on) Loud.ink else k.ink))
    } else Box(Modifier.size(48.dp, 29.dp).clip(CircleShape).background(if (on) k.accent else k.edge).padding(3.dp)) {
        Box(Modifier.offset(x = x).size(23.dp).clip(CircleShape).background(if (on && k.dark) k.page else Color.White))
    }
}

/** Two or three choices next to each other in one track. */
@Composable
fun Segments(labels: List<String>, chosen: Int, modifier: Modifier = Modifier, onPick: (Int) -> Unit) {
    val k = ink
    Row(modifier.fillMaxWidth().block(k, round(24.dp, 15.dp), if (LocalSheet.current != null && !k.chaos) k.softRaised else k.soft, 0.dp).padding(if (k.chaos) 5.dp else 4.dp), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
        labels.forEachIndexed { n, t ->
            val on = n == chosen
            Box(
                Modifier.weight(if (t.length > 11) 1.5f else 1f).clip(RoundedCornerShape(if (k.chaos) 10.dp else 21.dp))
                    .background(if (!on) Color.Transparent else if (k.chaos) Loud.lime else if (k.dark) Color(0xFF454342) else k.card)
                    .tap(role = Role.Tab, sink = false) { onPick(n) }.semantics { this[androidx.compose.ui.semantics.SemanticsProperties.Selected] = on }
                    .heightIn(min = 46.dp).padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) { Words(t, size = 14f, weight = W6, color = if (on && k.chaos) Loud.ink else k.ink, max = 1, align = TextAlign.Center) }
        }
    }
}

/** Choices as pills in a row that scrolls sideways. */
@Composable
fun Chips(labels: List<String>, chosen: Int, modifier: Modifier = Modifier, edge: Dp = 20.dp, onPick: (Int) -> Unit) {
    val k = ink
    Row(modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = edge), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { n, t -> Chip(t, n == chosen) { onPick(n) } }
    }
}

/** One pill of a row of choices: the chosen one is filled. */
@Composable
fun Chip(text: String, on: Boolean, modifier: Modifier = Modifier, lead: (@Composable () -> Unit)? = null, onTap: () -> Unit) {
    val k = ink
    Row(
        modifier.tap(role = Role.Tab, onTap = onTap).semantics { this[androidx.compose.ui.semantics.SemanticsProperties.Selected] = on }.padding(vertical = 2.dp)
            .block(k, round(22.dp, 12.dp), if (on) (if (k.chaos) Loud.lime else k.ink) else k.soft, if (on) 3.dp else 0.dp, 2.dp)
            .heightIn(min = 44.dp).padding(horizontal = 17.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        lead?.invoke()
        Words(text, size = 15f, weight = if (k.chaos) W7 else W6, color = if (on) (if (k.chaos) Loud.ink else k.page) else k.ink, max = 1)
    }
}

/** One of a few answers, each on its own line with a round button in front. */
@Composable
fun Answers(labels: List<String>, chosen: Int, modifier: Modifier = Modifier, icons: List<Glyph>? = null, onPick: (Int) -> Unit) {
    val k = ink
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        labels.forEachIndexed { n, t ->
            val on = n == chosen
            val shape = round(18.dp)
            Row(
                Modifier.fillMaxWidth().clip(shape).background(if (on) k.tint else Color.Transparent).insideLine(if (on || k.chaos) 2.dp else 1.5.dp, if (on) k.accent else k.line, shape)
                    .tap(role = Role.RadioButton, sink = false) { onPick(n) }.semantics { this[androidx.compose.ui.semantics.SemanticsProperties.Selected] = on }
                    .heightIn(min = 52.dp).padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                val dot = if (on && k.chaos) Loud.ink else if (on) k.accent else k.edge
                Box(Modifier.size(22.dp).insideLine(if (on) 7.dp else 2.dp, dot, CircleShape))
                icons?.getOrNull(n)?.let { Pic(it, size = 20.dp) }
                Name(t, Modifier.weight(1f), size = 15.5f, color = if (on && k.chaos) Loud.ink else k.ink)
            }
        }
    }
}

/** One fewer, a number, one more. */
@Composable
fun Stepper(name: String, value: Int, from: Int, to: Int, modifier: Modifier = Modifier, onChange: (Int) -> Unit) {
    Row(modifier.fillMaxWidth().heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Name(name, Modifier.weight(1f), size = 15.5f)
        StepButton("−", tr("One fewer"), value > from) { onChange(value - 1) }
        Name("$value", Modifier.widthIn(min = 32.dp), align = TextAlign.Center)
        StepButton("+", tr("One more"), value < to) { onChange(value + 1) }
    }
}

@Composable
private fun StepButton(sign: String, label: String, enabled: Boolean, onTap: () -> Unit) {
    val k = ink
    Box(
        Modifier.size(48.dp).padding(2.dp).clip(CircleShape).background(if (LocalSheet.current != null) k.softRaised else k.soft)
            .then(if (k.chaos) Modifier.insideLine(2.dp, k.ink, CircleShape) else Modifier).tap(label = label, enabled = enabled, onTap = onTap),
        contentAlignment = Alignment.Center
    ) { Words(sign, size = 20f, color = if (enabled) k.ink else k.muted.copy(alpha = 0.5f), line = 1f) }
}

/** A heading above a part of a page. */
@Composable
fun Head(text: String, modifier: Modifier = Modifier, size: Float = 18f) = Title(text, modifier.padding(top = 24.dp, bottom = 6.dp), size = size)

/** A soft box that says something, with its buttons. */
@Composable
fun Note(modifier: Modifier = Modifier, tint: Boolean = false, i: Int = 0, content: @Composable ColumnScope.() -> Unit) {
    val k = ink
    Column(
        modifier.fillMaxWidth().then(if (k.chaos) Modifier.rotate(k.tilt(i + 2)) else Modifier)
            .block(k, RoundedCornerShape(if (k.chaos) 18.dp else 24.dp), if (k.chaos && tint && !k.dark) Loud.sky else if (tint && !k.chaos) k.tint else if (k.chaos) k.card else if (LocalSheet.current != null) k.softRaised else k.soft, 5.dp)
            .padding(17.dp), content = content
    )
}

/** An empty page: an icon (or [faces]), what it is, what to do. */
@Composable
fun Empty(icon: Glyph?, title: String, text: String, modifier: Modifier = Modifier, button: String? = null, top: (@Composable () -> Unit)? = null, onTap: () -> Unit = {}) {
    val k = ink
    Column(
        modifier.fillMaxWidth().padding(top = if (k.chaos) 30.dp else 72.dp).loudCard(k, 2).padding(horizontal = 20.dp, vertical = if (k.chaos) 28.dp else 0.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (top != null) top() else if (icon != null) Box(Modifier.size(88.dp).block(k, CircleShape, if (k.chaos) Loud.lime else k.soft, 5.dp), contentAlignment = Alignment.Center) {
            Pic(icon, size = 34.dp, tint = if (k.chaos) Loud.ink else k.ink)
        }
        Title(title, Modifier.padding(top = 20.dp), size = 22f, align = TextAlign.Center)
        Small(text, Modifier.padding(top = 6.dp).widthIn(max = 290.dp), size = 15.5f, align = TextAlign.Center)
        if (button != null) Box(Modifier.padding(top = 20.dp).widthIn(max = 280.dp)) { BigButton(button, onTap = onTap) }
    }
}

/** What floats over the page gets a soft shadow (the calm style only; chaos has its hard one). */
fun Modifier.floats(k: Ink, shape: androidx.compose.ui.graphics.Shape, depth: Dp = 14.dp): Modifier =
    if (k.chaos) this else shadow(depth, shape, ambientColor = Color.Black.copy(alpha = .3f), spotColor = Color.Black.copy(alpha = .3f))

@Composable fun Gap(h: Dp) = Spacer(Modifier.height(h))
@Composable fun GapW(w: Dp) = Spacer(Modifier.width(w))
