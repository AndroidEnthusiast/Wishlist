package com.wishlist.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

import com.wishlist.app.tr
import kotlinx.coroutines.delay

/* Places to type in the overhaul. */

/** The typing itself: words in [style], [hint] while empty; the cursor starts behind what is already there. */
@Composable
fun Typing(
    value: String, onValue: (String) -> Unit, hint: String, style: TextStyle, modifier: Modifier = Modifier, label: String = hint, lines: Int = 1,
    type: KeyboardType = KeyboardType.Text, action: ImeAction = if (lines > 1) ImeAction.Default else ImeAction.Done, caps: KeyboardCapitalization = KeyboardCapitalization.Sentences,
    focus: FocusRequester? = null, source: MutableInteractionSource = remember { MutableInteractionSource() }, shown: VisualTransformation = VisualTransformation.None,
    enabled: Boolean = true, onDone: (() -> Unit)? = null
) {
    val k = ink
    // Our own copy keeps the cursor; text that changed from outside replaces it.
    var mine by remember { mutableStateOf(TextFieldValue(value, TextRange(value.length))) }
    if (mine.text != value) mine = TextFieldValue(value, TextRange(value.length))
    BasicTextField(
        mine, { mine = it; if (it.text != value) onValue(it.text) },
        modifier.then(if (focus != null) Modifier.focusRequester(focus) else Modifier).semantics { contentDescription = label },
        textStyle = style, singleLine = lines == 1, maxLines = lines, cursorBrush = SolidColor(k.accent), interactionSource = source, enabled = enabled,
        keyboardOptions = KeyboardOptions(capitalization = if (type == KeyboardType.Text) caps else KeyboardCapitalization.None, keyboardType = type, imeAction = action),
        keyboardActions = KeyboardActions(onAny = { if (onDone != null) onDone() else defaultKeyboardAction(ImeAction.Done) }), visualTransformation = shown,
        decorationBox = { inner -> Box { if (value.isEmpty()) androidx.compose.material3.Text(hint, style = style.copy(color = k.muted, fontWeight = W4), maxLines = if (lines > 1) 3 else 1); inner() } }
    )
}

/** Asks for the keyboard once the sheet has come up. */
@Composable
fun FocusSoon(f: FocusRequester, on: Boolean = true) { if (on) LaunchedEffect(Unit) { delay(320); try { f.requestFocus() } catch (_: IllegalStateException) {} } }

/** A soft box to type in, with buttons at its end. */
@Composable
fun Box1(
    value: String, onValue: (String) -> Unit, hint: String, modifier: Modifier = Modifier, label: String = hint, lines: Int = 1, minHeight: Dp = 54.dp,
    type: KeyboardType = KeyboardType.Text, action: ImeAction = if (lines > 1) ImeAction.Default else ImeAction.Done, caps: KeyboardCapitalization = KeyboardCapitalization.Sentences,
    focus: FocusRequester? = null, lead: Glyph? = null, shown: VisualTransformation = VisualTransformation.None, onDone: (() -> Unit)? = null, end: (@Composable RowScope.() -> Unit)? = null
) {
    val k = ink
    val src = remember { MutableInteractionSource() }
    val here by src.collectIsFocusedAsState()
    val shape = round(22.dp, 16.dp)
    Row(
        modifier.fillMaxWidth().clip(shape).background(if (k.chaos) k.card else if (LocalSheet.current != null) k.softRaised else k.soft)
            .insideLine(if (k.chaos) 3.dp else if (here) 2.dp else 0.dp, if (k.chaos) (if (here) Loud.hot else k.ink) else k.accent, shape)
            .heightIn(min = minHeight).padding(start = 17.dp, end = if (end == null) 17.dp else 6.dp),
        verticalAlignment = if (lines > 1) Alignment.Top else Alignment.CenterVertically
    ) {
        if (lead != null) { Pic(lead, size = 20.dp, tint = k.muted); GapW(10.dp) }
        Typing(value, onValue, hint, k.words(16f), Modifier.weight(1f).padding(vertical = 15.dp), label, lines, type, action, caps, focus, src, shown, onDone = onDone)
        end?.invoke(this)
    }
}

/** A box with its name above it, and what is wrong under it. */
@Composable
fun Field(name: String, value: String, onValue: (String) -> Unit, modifier: Modifier = Modifier, hint: String = "", error: String? = null, lines: Int = 1, type: KeyboardType = KeyboardType.Text, caps: KeyboardCapitalization = KeyboardCapitalization.Sentences, focus: FocusRequester? = null, onDone: (() -> Unit)? = null, end: (@Composable RowScope.() -> Unit)? = null) {
    Column(modifier.fillMaxWidth()) {
        Name(name, Modifier.padding(bottom = 6.dp), size = 14.5f)
        Box1(value, onValue, hint, label = name, lines = lines, type = type, caps = caps, focus = focus, onDone = onDone, end = end)
        if (!error.isNullOrEmpty()) Wrong(error)
    }
}

/** What is wrong, in red, read out at once. */
@Composable
fun Wrong(text: String, modifier: Modifier = Modifier) = Small(text, modifier.padding(top = 6.dp).semantics { liveRegion = LiveRegionMode.Polite }, color = ink.danger, size = 14.5f)

/** A big name to type, on a line of its own (a new wishlist, a group). */
@Composable
fun BigField(value: String, onValue: (String) -> Unit, hint: String, modifier: Modifier = Modifier, size: Float = 24f, error: String? = null, focus: FocusRequester? = null, lines: Int = 1, onDone: (() -> Unit)? = null) {
    val k = ink
    val src = remember { MutableInteractionSource() }
    val here by src.collectIsFocusedAsState()
    Column(modifier.fillMaxWidth()) {
        Box(Modifier.fillMaxWidth().drawBehind {
            val w = 2.dp.toPx(); drawLine(if (error != null) k.danger else if (here) k.accent else k.edge, Offset(0f, this.size.height - w / 2), Offset(this.size.width, this.size.height - w / 2), w)
        }.heightIn(min = 54.dp).padding(vertical = 10.dp), contentAlignment = Alignment.CenterStart) {
            Typing(value, onValue, hint, k.words(size, W7, line = 1.2f), Modifier.fillMaxWidth(), lines = lines, focus = focus, source = src, onDone = onDone, action = ImeAction.Done)
        }
        if (!error.isNullOrEmpty()) Wrong(error)
    }
}

/** A search box with its magnifier and a ✕ when there is something in it. */
@Composable
fun Search(value: String, onValue: (String) -> Unit, hint: String, modifier: Modifier = Modifier, focus: FocusRequester? = null, type: KeyboardType = KeyboardType.Text, onDone: (() -> Unit)? = null) =
    Box1(value, onValue, hint, modifier, minHeight = 50.dp, lead = Icons.search, focus = focus, type = type, action = ImeAction.Search, caps = KeyboardCapitalization.None, onDone = onDone) {
        if (value.isNotEmpty()) IconTap(Icons.close, tr("Clear"), size = 18.dp) { onValue("") }
    }
