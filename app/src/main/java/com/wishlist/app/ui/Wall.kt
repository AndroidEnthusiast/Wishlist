package com.wishlist.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.wishlist.app.Wish
import com.wishlist.app.label
import com.wishlist.app.money
import com.wishlist.app.motionCard
import com.wishlist.app.priceDoubt
import com.wishlist.app.priceDropped
import com.wishlist.app.soldOut
import com.wishlist.app.tr

/** Two columns of loose photos ("Loose photos", owner 1 January 2027), each in its own shape, with [top] above them. */
@Composable
fun Wall(wishes: List<Wish>, state: LazyStaggeredGridState, modifier: Modifier = Modifier, bottom: androidx.compose.ui.unit.Dp = 120.dp, top: @Composable () -> Unit, item: @Composable (Wish, Int) -> Unit) {
    val loud = ink.chaos
    LazyVerticalStaggeredGrid(
        StaggeredGridCells.Fixed(2), modifier.fillMaxSize(), state, PaddingValues(start = 18.dp, end = 18.dp, bottom = bottom),
        verticalItemSpacing = if (loud) 18.dp else 22.dp, horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "top", span = StaggeredGridItemSpan.FullLine) { Column(Modifier.fillMaxWidth()) { top() } }
        items(wishes, key = { it.id }) { w -> Box(Modifier.animateItem()) { item(w, wishes.indexOf(w)) } }
    }
}

/** One wish: its photo, its name and its price. [under]: a button below it (reserving). [ticked]: null when not selecting. */
@Composable
fun WishCell(w: Wish, i: Int, modifier: Modifier = Modifier, press: Modifier = Modifier, faded: Boolean = false, ticked: Boolean? = null, move: Boolean = true, badge: String? = null, fresh: Boolean = false, more: String? = null, under: (@Composable ColumnScope.() -> Unit)? = null) {
    val k = ink
    val ctx = LocalContext.current
    val ratio = (PhotoShape.of(ctx, w.image) ?: if (w.image.isBlank()) 1f else 0.85f).coerceIn(0.7f, 1.35f)
    Column(modifier.fillMaxWidth().then(if (move) Modifier.motionCard(w.id) else Modifier).loudCard(k, i).padding(if (k.chaos) 9.dp else 0.dp)) {
        Column(press.fillMaxWidth().alpha(if (faded) 0.5f else 1f)) {
            Box {
                Photo(w.image, Modifier.fillMaxWidth().aspectRatio(ratio), 20.dp, i = i)
                if (ticked == true) Box(Modifier.matchParentSize().border(3.dp, if (k.chaos) Loud.hot else k.accent, RoundedCornerShape(if (k.chaos) 14.dp else 20.dp)))
                if (ticked != null) TickMark(ticked, Modifier.align(Alignment.TopEnd).padding(9.dp))
                if (fresh) Box(Modifier.align(Alignment.TopStart).padding(8.dp).clip(CircleShape).background(if (k.chaos) Loud.hot else k.accent).padding(horizontal = 10.dp, vertical = 4.dp)) { Words(tr("New"), size = 13f, weight = W7, color = if (k.chaos) Loud.ink else if (k.dark) Color(0xFF131313) else Color.White, line = 1.2f) }
                if (badge != null) Box(Modifier.align(Alignment.BottomStart).padding(8.dp).clip(CircleShape).background(k.raised).padding(horizontal = 9.dp, vertical = 4.dp)) { Words(badge, size = 14f) }
            }
            Name(w.label, Modifier.padding(top = 8.dp, start = 2.dp, end = 2.dp), size = 15f, max = 2)
            PriceWords(w, Modifier.padding(top = 1.dp, start = 2.dp, end = 2.dp), more = more)
        }
        under?.invoke(this)
    }
}

/** The ring on a photo while selecting: empty, or filled with a tick. */
@Composable
fun TickMark(on: Boolean, modifier: Modifier = Modifier) {
    val k = ink
    Box(
        modifier.size(28.dp).clip(CircleShape).background(if (on) (if (k.chaos) Loud.hot else k.accent) else Color.White.copy(alpha = 0.85f))
            .border(2.dp, if (on) Color.Transparent else if (k.chaos) Loud.ink else Color(0xFFA5A29C), CircleShape),
        contentAlignment = Alignment.Center
    ) { if (on) Pic(Icons.check, size = 18.dp, tint = if (k.chaos) Loud.ink else if (k.dark) Color(0xFF131313) else Color.White) }
}

/** "€89.95", green with the old price crossed out when it got cheaper; how many; a lock on a private wish. */
@Composable
fun PriceWords(w: Wish, modifier: Modifier = Modifier, size: Float = 14f, more: String? = null) {
    val k = ink
    val doubt = priceDoubt(w)
    val drop = priceDropped(w) && doubt == null
    val p = w.price
    if (p == null && !w.soldOut && !w.priv && w.qty < 2 && more == null) return
    androidx.compose.foundation.layout.FlowRow(modifier, horizontalArrangement = Arrangement.spacedBy(6.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        if (p != null) {
            Words(money(p, w.currency), size = size, color = if (drop) k.good else k.muted, weight = if (drop) W6 else W4)
            val o = w.oldPrice
            if (drop && o != null) androidx.compose.material3.Text(money(o, w.currency), style = k.words(size - 0.5f, color = k.muted).merge(TextStyle(textDecoration = TextDecoration.LineThrough)), modifier = Modifier.semantics { contentDescription = tr("was %s", money(o, w.currency)) })
        }
        if (w.soldOut) Words((if (p != null) "· " else "") + tr("Sold out"), size = size, color = k.muted)
        if (w.qty > 1) Words((if (p != null) "· " else "") + tr("%d wanted", w.qty), size = size, color = k.muted)
        if (more != null) Words(more, size = size, color = k.muted)
        if (w.priv) Pic(Icons.lock, size = 15.dp, tint = k.muted, label = tr("Only you see this"))
    }
}

/** What a reserve button on the wall looks like: free, yours, or someone else's. */
@Composable
fun WallButton(text: String, mine: Boolean, taken: Boolean, modifier: Modifier = Modifier, down: Boolean = false, onTap: () -> Unit) {
    val k = ink
    val fill = when { mine -> k.tint; taken -> Color.Transparent; k.chaos -> k.button; else -> k.soft }
    val on = when { mine -> k.onTint; taken -> k.muted; k.chaos -> k.onButton; else -> k.ink }
    Row(
        modifier.padding(top = 9.dp).fillMaxWidth().then(if (taken) Modifier.border(1.5.dp, k.line, round(20.dp, 12.dp)) else Modifier.block(k, round(20.dp, 12.dp), fill, 3.dp, 2.dp))
            .clip(round(20.dp, 12.dp)).tap(onTap = onTap).heightIn(min = 42.dp).padding(horizontal = 10.dp, vertical = 5.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically
    ) {
        if (mine) Pic(Icons.check, size = 17.dp, tint = on)
        Words(text, size = 14.5f, weight = W6, color = on, max = 2, line = 1.2f, align = androidx.compose.ui.text.style.TextAlign.Center, modifier = Modifier.weight(1f, fill = false))
        if (down) Pic(Icons.down, size = 15.dp, tint = on)
    }
}
