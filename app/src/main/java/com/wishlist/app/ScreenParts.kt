package com.wishlist.app

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp

/*
 * Shared parts every screen uses (Stage D1, owner 4 December 2026; docs/STYLE.md "Shared parts"): the tabs as words with
 * a gliding underline (from Home, 2.316) and the one-line notice with ✕ (from Home's notices, 2.316). The screen top
 * and the big title are in ScreenTop.kt; the grey loading shapes in Waiting.kt.
 */

/**
 * Home's tabs: the words side by side, the chosen one in ink with a 3 dp underline in your colour that glides to it
 * (260 ms); the row scrolls sideways when they don't fit and keeps the chosen one in sight. Words never shrink.
 */
@Composable
internal fun UnderlineTabs(labels: List<String>, selected: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    val look = LocalLook.current
    val cs = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val scroll = rememberScrollState()
    val xs = remember(labels) { mutableStateListOf(*Array(labels.size) { 0 }) }
    val ws = remember(labels) { mutableStateListOf(*Array(labels.size) { 0 }) }
    val x by animateDpAsState(with(density) { xs.getOrElse(selected) { 0 }.toDp() }, tween(260), label = "tabLineX")
    val w by animateDpAsState(with(density) { ws.getOrElse(selected) { 0 }.toDp() }, tween(260), label = "tabLineW")
    // The chosen tab comes into sight when the row is wider than the screen.
    LaunchedEffect(selected, xs.getOrElse(selected) { 0 }) {
        val pad = with(density) { 16.dp.roundToPx() }
        val left = xs.getOrElse(selected) { 0 } + pad
        val right = left + ws.getOrElse(selected) { 0 }
        if (right + pad > scroll.value + scroll.viewportSize) scroll.animateScrollTo(right + pad - scroll.viewportSize)
        else if (left - pad < scroll.value) scroll.animateScrollTo((left - pad).coerceAtLeast(0))
    }
    // A soft fade at an edge with more tabs behind it, so the row doesn't look cut off.
    val fade = with(density) { 28.dp.toPx() }
    Box(
        modifier.fillMaxWidth()
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
            .drawWithContent {
                drawContent()
                if (scroll.value > 0) drawRect(Brush.horizontalGradient(listOf(Color.Transparent, Color.Black), 0f, fade), blendMode = BlendMode.DstIn)
                if (scroll.value < scroll.maxValue) drawRect(Brush.horizontalGradient(listOf(Color.Black, Color.Transparent), size.width - fade, size.width), blendMode = BlendMode.DstIn)
            }
            .horizontalScroll(scroll)
    ) {
        Row(Modifier.padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(24.dp)) {
            labels.forEachIndexed { i, label ->
                val on = i == selected
                Box(
                    Modifier.onGloballyPositioned { c -> xs[i] = c.positionInParent().x.toInt(); ws[i] = c.size.width }
                        .heightIn(min = 48.dp).selectable(on, role = Role.Tab, onClick = { onSelect(i) }),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        label, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false,
                        color = if (on) cs.onBackground else cs.onSurfaceVariant
                    )
                }
            }
        }
        if (w > 0.dp) Box(
            Modifier.align(Alignment.BottomStart).offset(x = 16.dp + x).width(w).height(3.dp)
                .clip(RoundedCornerShape(2.dp)).background(if (look.design == "chaos") look.line else cs.primary)
        )
    }
}

/**
 * The one-line notice: an icon, the words with the action word in colour (the line opens it), and ✕ ("Not now").
 * [tint]: the icon's and the action word's colour, null for your accent; [modifier]: where it sits on the screen.
 */
@Composable
internal fun OneLineNotice(
    icon: ImageVector, tint: Color?, text: String, action: String, onOpen: () -> Unit, modifier: Modifier = Modifier,
    onClose: () -> Unit
) {
    val look = LocalLook.current
    val cs = MaterialTheme.colorScheme
    val accent = tint ?: look.textAccent
    Row(
        modifier.fillMaxWidth()
            .lookCard(look, 1L, look.cardShape(1L, small = true))
            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
        Text(
            buildAnnotatedString {
                append(text); append(" ")
                withStyle(SpanStyle(color = accent, fontWeight = FontWeight.SemiBold)) { append(action) }
            },
            style = MaterialTheme.typography.bodyMedium, color = look.cardInk(1L),
            modifier = Modifier.weight(1f).heightIn(min = 44.dp).clickable(onClickLabel = action, role = Role.Button, onClick = onOpen)
                .padding(vertical = 10.dp)
        )
        IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
            Icon(AppIcons.Close, tr("Not now"), tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
    }
}

/**
 * One row of a long group on a page, for a LazyColumn (Price changes, Notifications, the Bin…; D3, 5 December 2026):
 * row [index] of [count] in one white group like [SheetGroup] with `onPage`, the corners round on the first and the
 * last, a thin line above every row but the first, starting after a 44 dp picture or icon ([inset]).
 */
@Composable
fun GroupItem(index: Int, count: Int, inset: androidx.compose.ui.unit.Dp = 70.dp, content: @Composable () -> Unit) {
    val look = LocalLook.current
    val top = if (index == 0) 18.dp else 0.dp
    val bottom = if (index == count - 1) 18.dp else 0.dp
    Column(
        Modifier.padding(horizontal = 16.dp).fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(top, top, bottom, bottom)).background(look.pageGroupFill())
    ) {
        if (index > 0) Box(Modifier.padding(start = inset).fillMaxWidth().height(1.dp).background(look.pageGroupLine()))
        content()
    }
}
