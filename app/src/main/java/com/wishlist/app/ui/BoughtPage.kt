package com.wishlist.app.ui

import androidx.compose.ui.graphics.Color
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wishlist.app.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridScope
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import com.wishlist.app.binnedOf
import com.wishlist.app.bought
import com.wishlist.app.boughtLine
import com.wishlist.app.money
import com.wishlist.app.receivedItems
import com.wishlist.app.savedFor
import com.wishlist.app.savedSums
import com.wishlist.app.unreceive
import java.time.Instant
import java.time.ZoneId
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString

/* Bought and received (owner, 2 January 2027): loose photos by year, what you saved, and a wish you can put back. */

internal fun boughtYear(w: Wish): Int = Instant.ofEpochMilli(w.recv).atZone(ZoneId.systemDefault()).year

/** "€12.21", or "€12.21 and £4.00" when you bought in more than one currency; null when nothing was saved. */
internal fun savedWords(ws: List<Wish>): String? = savedSums(ws).map { money(it.second, it.first) }.takeIf { it.isNotEmpty() }?.let { joinNames(it) }

/** [text] with [part] of it in heavier green. */
private fun boldPart(text: String, part: String, color: Color) = buildAnnotatedString {
    val i = text.indexOf(part)
    append(text); if (i >= 0) addStyle(SpanStyle(color = color, fontWeight = W6), i, i + part.length)
}

/** "Bought for €49.99", "Bought" or "Received as a gift". */
internal fun howGot(w: Wish): String = when { !w.bought -> tr("Received as a gift"); w.paid == null -> tr("Bought"); else -> tr("Bought for %s", money(w.paid, w.currency)) }

@Composable
internal fun BoughtPage(snack: SnackbarHostState, onBack: () -> Unit) {
    val k = ink
    val ctx = LocalContext.current
    val app = LocalApp.current
    var show by remember { mutableIntStateOf(0) }
    var open by remember { mutableStateOf<Long?>(null) }
    var paying by remember { mutableStateOf<Wish?>(null) }
    val all = receivedItems(Repo.myBin, "all")
    val list = receivedItems(Repo.myBin, listOf("all", "bought", "received")[show])
    Column(Modifier.fillMaxSize()) {
        Bar(onBack)
        LazyVerticalStaggeredGrid(
            StaggeredGridCells.Fixed(2), Modifier.fillMaxSize(), rememberLazyStaggeredGridState(), PaddingValues(start = 18.dp, end = 18.dp, bottom = 60.dp),
            verticalItemSpacing = if (k.chaos) 18.dp else 22.dp, horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            full("top") {
                Column {
                    Title(tr("Bought and received"), size = 30f)
                    savedWords(all)?.let { s -> Words(boldPart(tr("You saved %s by waiting for a lower price.", s), s, k.good), Modifier.padding(top = 8.dp), size = 15f, color = k.muted) }
                    if (all.isEmpty()) Empty(Icons.received, tr("Nothing here yet"), tr("Hold a wish on your wishlist and tap “Mark as bought or received”. Then it moves here."))
                    else Chips(listOf(tr("All"), tr("Bought"), tr("Received")), show, Modifier.layoutWide(18.dp).padding(top = 14.dp), edge = 18.dp) { show = it }
                }
            }
            if (all.isNotEmpty() && list.isEmpty()) full("none") { Small(if (show == 1) tr("You haven’t marked a wish as bought.") else tr("You haven’t marked a wish as received."), size = 15.5f) }
            list.groupBy { boughtYear(it) }.forEach { (year, ws) ->
                full("y$year") { Title("$year", Modifier.padding(top = 4.dp), size = 20f) }
                items(ws, key = { it.id }) { w -> GotCell(w, ws.indexOf(w), Modifier.animateItem()) { open = w.id } }
            }
        }
    }
    all.firstOrNull { it.id == open }?.let { w -> OneGot(w, onPay = { paying = w }, onClose = { open = null }, snack) }
    paying?.let { w ->
        PaidSheet(listOf(w), onClose = { paying = null }) { p ->
            val paid = p[w.id] ?: return@PaidSheet
            Repo.putReceived(ctx, w.copy(paid = paid, self = true))
            app.scope.launch { if (snack.showToast(tr("Price saved"), tr("Undo")) == SnackbarResult.ActionPerformed) Repo.putReceived(ctx, w) }
        }
    }
}

internal fun LazyStaggeredGridScope.full(key: String, content: @Composable () -> Unit) = item(key = key, span = StaggeredGridItemSpan.FullLine) { content() }

/** A wish that is no longer on a wishlist: its photo and name, with [lines] under it. */
@Composable
internal fun GoneCell(w: Wish, i: Int, modifier: Modifier = Modifier, glow: Boolean = false, onTap: () -> Unit, under: (@Composable () -> Unit)? = null, lines: @Composable () -> Unit) {
    val k = ink
    val ratio = (PhotoShape.of(LocalContext.current, w.image) ?: if (w.image.isBlank()) 1f else 0.85f).coerceIn(0.7f, 1.35f)
    Column(modifier.fillMaxWidth().loudCard(k, i).then(if (glow) Modifier.clip(RoundedCornerShape(20.dp)).background(k.tint) else Modifier).padding(if (k.chaos) 9.dp else 0.dp)) {
        Column(Modifier.fillMaxWidth().tap(label = tr("Options"), onTap = onTap)) {
            Photo(w.image, Modifier.fillMaxWidth().aspectRatio(ratio), 20.dp, i = i)
            Name(w.label, Modifier.padding(top = 8.dp, start = 2.dp, end = 2.dp), size = 15f, max = 2)
            Column(Modifier.padding(horizontal = 2.dp)) { lines() }
        }
        under?.invoke()
    }
}

@Composable
private fun GotCell(w: Wish, i: Int, modifier: Modifier, onTap: () -> Unit) = GoneCell(w, i, modifier, onTap = onTap) {
    Small(howGot(w), Modifier.padding(top = 2.dp), size = 13.5f)
    if (w.bought && w.savedFor() > 0.0) Small(tr("%s saved", money(w.savedFor(), w.currency)), size = 13.5f, color = ink.good)
}

/** One of them: when, for how much, and what you can do with it. */
@Composable
private fun OneGot(w: Wish, onPay: () -> Unit, onClose: () -> Unit, snack: SnackbarHostState) {
    val ctx = LocalContext.current
    val app = LocalApp.current
    var where by remember { mutableStateOf(false) }
    val lost = Repo.deletedListOf(w.id) != null
    fun back(to: String) {
        Repo.putBackOn(ctx, w, to)
        app.scope.launch { if (snack.showToast(tr("Put back on %s", Repo.mineName(to)), tr("Undo")) == SnackbarResult.ActionPerformed) Repo.backInBin(ctx, w, to) }
    }
    if (where) { WhichList(onClose) { back(it) }; return }
    Sheet(onClose) { sheet ->
        Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(15.dp), verticalAlignment = Alignment.CenterVertically) {
            Thumb(w, 92.dp, 104.dp, 20.dp)
            Column {
                Title(w.label, size = 20f)
                Small(howGot(w) + "\n" + dayWords(Instant.ofEpochMilli(w.recv).atZone(ZoneId.systemDefault()).toLocalDate()), Modifier.padding(top = 3.dp), size = 14.5f)
                if (w.bought && w.savedFor() > 0.0) Small(tr("%s saved", money(w.savedFor(), w.currency)), size = 14.5f, color = ink.good)
            }
        }
        Column(Modifier) {
            ValueLine(if (lost) tr("Put back on a wishlist") else tr("Put back on %s", Repo.binListName(w.id)), icon = Icons.undo, more = lost) { if (lost) where = true else { sheet.close(); back(Repo.ownerOf(w.id)) } }
            if (w.bought) ValueLine(tr("Change what you paid"), icon = Icons.coin) { sheet.close(); onPay() }
            ValueLine(tr("Delete"), icon = Icons.bin, danger = true, more = false) {
                sheet.close(); Repo.receivedToBin(ctx, w.id)
                app.scope.launch { if (snack.showToast(tr("Moved to the bin"), tr("Undo")) == SnackbarResult.ActionPerformed) Repo.putReceived(ctx, w) }
            }
        }
    }
}

/** Which wishlist a wish goes back to when its own wishlist was deleted. */
@Composable
internal fun WhichList(onClose: () -> Unit, onPick: (String) -> Unit) = Sheet(onClose, tr("Which wishlist should it go on?")) { sheet ->
    val ctx = LocalContext.current
    Column(Modifier) {
        Small(tr("The wishlist it was on is deleted."), size = 15f)
        Repo.mineIds.forEach { id ->
            val n = remember(id, Repo.mineVersion) { Repo.mine(ctx, id).wishes.count { it.bin == 0L } }
            RowItem(Repo.mineName(id), sub = if (n == 1) tr("1 wish") else tr("%d wishes", n)) { sheet.close(); onPick(id) }
        }
    }
}
