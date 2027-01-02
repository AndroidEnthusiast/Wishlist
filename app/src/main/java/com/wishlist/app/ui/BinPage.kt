package com.wishlist.app.ui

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

import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import com.wishlist.app.Bin
import com.wishlist.app.BinEntry
import com.wishlist.app.GoneList
import com.wishlist.app.backInBin
import com.wishlist.app.goneLists
import com.wishlist.app.putBackOn
import com.wishlist.app.restoreList

/* The bin (owner, 2 January 2027): deleted wishlists first, then the wishes, each with how long it stays and "Put back". */

internal fun daysLeftWords(d: Int): String = when (d) { 0 -> tr("Deleted for good today"); 1 -> tr("1 day left"); else -> tr("%d days left", d) }

/** What of the bin stands on its own, and which deleted wishlists are put back whole. */
internal fun binParts(all: List<BinEntry>, gone: List<GoneList>): List<BinEntry> { val in1 = gone.flatMap { g -> g.wishes.map { it.id } }.toSet(); return all.filter { it.listCode != null || it.wish.id !in in1 } }

@Composable
internal fun BinPage(a: AppState, snack: SnackbarHostState, onBack: () -> Unit) {
    val k = ink
    val ctx = LocalContext.current
    val app = LocalApp.current
    val grid = rememberLazyStaggeredGridState()
    val gone = Repo.goneLists()
    val items = binParts(Bin.entries, gone)
    val count = items.size + gone.sumOf { it.wishes.size }
    val more = rememberFold()
    val one = rememberFold()
    var held by remember { mutableStateOf<BinEntry?>(null) }
    var forGood by remember { mutableStateOf<BinEntry?>(null) }
    var emptying by remember { mutableStateOf(false) }
    var homeless by remember { mutableStateOf<BinEntry?>(null) }
    var busy by remember { mutableStateOf<String?>(null) }
    var lit by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(Unit) { while (true) { if (Bin.focus == null) Bin.load(ctx); delay(20_000) } }
    val focus = Bin.focus
    LaunchedEffect(focus) {
        if (focus == null) return@LaunchedEffect
        Bin.load(ctx); Bin.focus = null
        val key = focus.first + ":" + focus.second
        val lists = Repo.goneLists()
        val i = binParts(Bin.entries, lists).indexOfFirst { it.key == key }
        if (i < 0) { snack.showToast(tr("That wish is no longer in the bin.")); return@LaunchedEffect }
        delay(150); grid.animateScrollToItem(i + 1 + lists.size)
        lit = key; delay(3500); lit = null
    }
    fun say(text: String, undo: (suspend () -> Unit)? = null) {
        app.scope.launch { if (snack.showToast(text, if (undo == null) null else tr("Undo")) == SnackbarResult.ActionPerformed) try { undo?.invoke() } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; snack.showToast(tr("Couldn’t do that. Check your connection.")) } }
    }
    fun putOn(e: BinEntry, to: String) { Repo.putBackOn(ctx, e.wish, to); say(tr("Put back on %s", Repo.mineName(to))) { Repo.backInBin(ctx, e.wish, to) } }
    fun put(e: BinEntry) {
        if (e.listCode == null) { if (Repo.deletedListOf(e.wish.id) != null) homeless = e else putOn(e, Repo.ownerOf(e.wish.id)); return }
        busy = e.key
        app.scope.launch {
            val ok = try { Bin.restore(ctx, e); true } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; false }
            busy = null
            if (ok) say(tr("Put back on %s", e.listName)) { Bin.rebin(ctx, e) } else say(tr("Couldn’t put it back. Check your connection."))
        }
    }
    fun putList(g: GoneList) { val id = Repo.restoreList(ctx, g); say(tr("%s is back on Home", g.name)) { Repo.deleteMine(ctx, id) } }

    Column(Modifier.fillMaxSize()) {
        Bar(onBack) { if (count > 0) IconTap(Icons.more, tr("More options"), Modifier.foldsFrom(more)) { more.open = true } }
        LazyVerticalStaggeredGrid(
            StaggeredGridCells.Fixed(2), Modifier.fillMaxSize(), grid, PaddingValues(start = 18.dp, end = 18.dp, bottom = 60.dp),
            verticalItemSpacing = if (k.chaos) 18.dp else 22.dp, horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            full("top") {
                Column {
                    Title(tr("Bin"), size = 30f)
                    if (count > 0) Small(tr("Everything in here is deleted for good after 30 days."), Modifier.padding(top = 8.dp), size = 15f)
                    if (Bin.offline) Wrong(tr("Couldn’t load what others deleted. Check your connection."))
                    if (count == 0) Empty(Icons.bin, tr("The bin is empty"), tr("Deleted wishes stay here for 30 days, so you can put them back."))
                }
            }
            gone.forEachIndexed { i, g -> full(g.id) { GoneListRow(g, i) { putList(g) } } }
            items(items, key = { it.key }) { e ->
                GoneCell(e.wish, items.indexOf(e), Modifier.animateItem().then(if (held?.key == e.key) Modifier.foldsFrom(one) else Modifier), glow = lit == e.key, onTap = { held = e; one.open = true }, under = {
                    WallButton(tr("Put back"), mine = false, taken = false) { if (busy == null) put(e) }
                }) {
                    Small(e.listName, Modifier.padding(top = 2.dp), size = 13.5f, max = 1)
                    if (e.wish.binBy.isNotBlank()) Small(tr("Deleted by %s", e.wish.binBy), size = 13.5f)
                    if (e.reserved != null) Small(if (e.reserved) tr("Reserved by you") else tr("Reserved"), size = 13.5f, color = if (k.chaos) k.ink else k.accent)
                    Small(daysLeftWords(Bin.daysLeft(e.wish)), size = 13.5f)
                }
            }
        }
    }
    Fold(more, listOf(
        Choice(tr("Put everything back"), Icons.undo) {
            app.scope.launch {
                gone.forEach { Repo.restoreList(ctx, it) }
                var bad = 0
                items.forEach { e -> try { if (e.listCode == null) Repo.putBackOn(ctx, e.wish, Repo.ownerOf(e.wish.id)) else Bin.restore(ctx, e) } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; bad++ } }
                snack.showToast(if (bad == 0) tr("Everything is put back") else tr("Some wishes couldn’t be put back. Check your connection."))
            }
        },
        Choice(tr("Empty the bin"), Icons.bin, danger = true, line = true) { emptying = true }
    ))
    held?.let { e ->
        Fold(one, listOf(
            Choice(if (e.listCode == null && Repo.deletedListOf(e.wish.id) != null) tr("Put back on a wishlist") else tr("Put back on %s", e.listName), Icons.undo) { put(e) },
            Choice(tr("Delete for good"), Icons.bin, danger = true, line = true) { forGood = e }
        ), width = 270.dp)
    }
    homeless?.let { e -> WhichList({ homeless = null }) { putOn(e, it) } }
    forGood?.let { e ->
        Ask(
            tr("Delete this wish for good?"), listOfNotNull(tr("You can’t undo this."), if (e.listCode != null) tr("It’s gone for everyone on this wishlist.") else null, if (e.reserved != null) tr("The reservation goes too.") else null).joinToString(" "),
            tr("Delete for good"), onNo = { forGood = null }
        ) {
            forGood = null
            app.scope.launch { snack.showToast(try { Bin.deleteForGood(ctx, e); tr("Deleted for good") } catch (x: Exception) { if (x is kotlinx.coroutines.CancellationException) throw x; tr("Couldn’t delete that wish. Check your connection.") }) }
        }
    }
    if (emptying) Ask(
        tr("Empty the bin?"), (if (count == 1) tr("1 wish is deleted for good.") else tr("%d wishes are deleted for good.", count)) + (if (items.any { it.listCode != null }) " " + tr("Wishes you share are gone for everyone.") else "") + " " + tr("You can’t undo this."),
        tr("Delete for good"), onNo = { emptying = false }
    ) { emptying = false; app.scope.launch { snack.showToast(if (Bin.empty(ctx)) tr("The bin is empty") else tr("Some wishes couldn’t be deleted. Check your connection.")) } }
}

/** A deleted wishlist, put back with all its wishes. */
@Composable
private fun GoneListRow(g: GoneList, i: Int, onBack: () -> Unit) {
    val k = ink
    Row(
        Modifier.fillMaxWidth().block(k, round(24.dp, 16.dp), if (k.chaos) k.card else k.soft, 5.dp).padding(12.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) { g.wishes.take(2).forEach { Thumb(it, 42.dp, 50.dp) } }
        Column(Modifier.weight(1f)) {
            Name(g.name)
            Small((if (g.wishes.size == 1) tr("1 wish") else tr("%d wishes", g.wishes.size)) + "\n" + daysLeftWords(g.wishes.minOf { Bin.daysLeft(it) }), size = 13.5f)
        }
        Pill(tr("Put back"), strong = k.chaos, over = !k.chaos, onTap = onBack)
    }
}
