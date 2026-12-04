package com.wishlist.app

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/*
 * Home's top (design reset, part 4; owner 4 December 2026, docs/decisions/design-reset.md): under the wordmark one grey
 * line "8 wishes · €388.39" with the value level's small tag at its end (a tap opens the levels page), then the tabs as
 * plain words with an underline that glides to the chosen one; the row scrolls sideways when they don't fit.
 */

/** The wishes Home counts: on your own lists, not in the bin, not received; a wish on two lists counts once. */
internal fun homeWishes(lists: List<MineData>): List<Wish> =
    lists.flatMap { it.wishes }.filter { it.bin == 0L && it.recv == 0L }.distinctBy { it.id }

/** "8 wishes · €388.39"; only the count when nothing has a price; "No wishes yet" when there are none. */
internal fun homeLine(all: List<Wish>): String {
    if (all.isEmpty()) return tr("No wishes yet")
    val count = if (all.size == 1) tr("1 wish") else tr("%d wishes", all.size)
    if (homeSums(all).isEmpty()) return count
    return "$count · ${homeTotal(all)}"
}

/** The grey line and the level's tag; the whole line opens the levels page (owner, 27 November 2026: serendipity). */
@Composable
internal fun HomeLine(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val go = LocalGo.current
    val cs = MaterialTheme.colorScheme
    val mine = remember(Repo.mineVersion, Repo.myWishes, Repo.mineIds) { Repo.allMine(ctx) }
    val all = remember(mine) { homeWishes(mine) }
    val level = ValueLevels.ofHome(all)
    // Reaching Iconic unlocks its prize (Iconic.kt).
    LaunchedEffect(level) { Iconic.seen(ctx, level, homeSums(all).firstOrNull()?.first.orEmpty()) }
    Row(
        modifier.clip(RoundedCornerShape(8.dp))
            .clickable(onClickLabel = tr("Value levels"), role = Role.Button) { go(Deep.Levels) }
            .heightIn(min = 40.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(homeLine(all), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f, fill = false))
        if (level != null) ValueLevelTag(level, small = true, modifier = Modifier.padding(bottom = 4.dp))
    }
}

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
