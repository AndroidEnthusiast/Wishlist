package com.wishlist.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wishlist.app.*

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridItemInfo
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.zIndex
import kotlinx.coroutines.delay

/** "Change the order": hold and drag a wish, or tap it for the top or the end. Nothing is saved before Done. */
@Composable
internal fun ArrangePage(wishes: List<Wish>, onBack: () -> Unit, onDone: (List<Long>) -> Unit) = PageOver(onBack) {
    val k = ink
    val by = remember { wishes.associateBy { it.id } }
    var ids by remember { mutableStateOf(wishes.map { it.id }) }
    val grid = rememberLazyGridState()
    val buzz = LocalHapticFeedback.current
    var held by remember { mutableStateOf<Long?>(null) }
    var finger by remember { mutableStateOf(Offset.Zero) }
    var grip by remember { mutableStateOf(Offset.Zero) }
    var tapped by remember { mutableStateOf<Long?>(null) }
    val fold = rememberFold()
    fun at(p: Offset): LazyGridItemInfo? = grid.layoutInfo.visibleItemsInfo.firstOrNull { i -> p.x >= i.offset.x && p.x <= i.offset.x + i.size.width && p.y >= i.offset.y && p.y <= i.offset.y + i.size.height }
    fun settle() {
        val id = held ?: return
        val over = at(finger)?.key as? Long ?: return
        if (over != id) { ids = moveInOrder(ids, id, over); buzz.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
    }
    // Near the top or the bottom edge the page scrolls along.
    LaunchedEffect(held) {
        while (held != null) {
            val h = grid.layoutInfo.viewportSize.height
            val step = if (finger.y < 130f) -18f else if (finger.y > h - 170f) 18f else 0f
            if (step != 0f) { grid.scrollBy(step); settle() }
            delay(16)
        }
    }
    Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.statusBars)) {
        Bar(onBack, title = tr("Change the order"), close = true) {
            Words(tr("Done"), Modifier.tap { onDone(ids) }.heightIn(min = 44.dp).padding(horizontal = 14.dp, vertical = 11.dp), size = 16f, weight = W7, color = if (k.chaos) k.ink else k.accent)
        }
        Small(tr("Hold a wish and drag it, or tap it to send it to the top or the end."), Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp), size = 15f)
        LazyVerticalGrid(
            GridCells.Fixed(3),
            Modifier.weight(1f).pointerInput(Unit) {
                detectDragGesturesAfterLongPress(
                    onDragStart = { p -> at(p)?.let { i -> held = i.key as? Long; finger = p; grip = p - Offset(i.offset.x.toFloat(), i.offset.y.toFloat()); buzz.performHapticFeedback(HapticFeedbackType.LongPress) } },
                    onDragEnd = { held = null }, onDragCancel = { held = null }
                ) { c, d -> if (held != null) { c.consume(); finger += d; settle() } }
            },
            grid, PaddingValues(start = 20.dp, end = 20.dp, bottom = 90.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            itemsIndexed(ids, key = { _, id -> id }) { n, id ->
                val w = by[id] ?: return@itemsIndexed
                val up = held == id
                Box(
                    (if (up) Modifier.zIndex(2f) else Modifier.animateItem())
                        .graphicsLayer {
                            if (up) grid.layoutInfo.visibleItemsInfo.firstOrNull { it.key == id }?.let { i ->
                                translationX = finger.x - grip.x - i.offset.x; translationY = finger.y - grip.y - i.offset.y; scaleX = 1.06f; scaleY = 1.06f
                            }
                        }
                        .then(if (tapped == id) Modifier.foldsFrom(fold) else Modifier)
                        .tap(label = tr("Move to the top or the end")) { tapped = id; fold.toggle() }
                        .semantics { contentDescription = tr("%1\$s, number %2\$d", w.label, n + 1) }
                ) {
                    Photo(w.image, Modifier.fillMaxWidth().height(122.dp), 18.dp, i = n)
                    Box(Modifier.align(Alignment.TopStart).padding(7.dp).heightIn(min = 24.dp).widthIn(min = 24.dp).block(k, round(12.dp, 8.dp), k.raised, 0.dp, 2.dp).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) { Words("${n + 1}", size = 12.5f, weight = W7) }
                }
            }
        }
    }
    Fold(fold, listOf(
        Choice(tr("Move to the top"), Icons.up) { tapped?.let { t -> ids = listOf(t) + (ids - t) } },
        Choice(tr("Move to the end"), Icons.down) { tapped?.let { t -> ids = (ids - t) + t } }
    ))
}
