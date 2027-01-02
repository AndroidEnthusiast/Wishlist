package com.wishlist.app.ui

import androidx.compose.ui.semantics.selected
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

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import com.wishlist.app.Found
import com.wishlist.app.Import
import com.wishlist.app.money

/* The last two steps of importing: choosing from what was found, and what came in with a card to share it. */

@Composable
internal fun Check(s: ImportState) {
    val ctx = LocalContext.current
    val k = ink
    val r = s.found ?: return
    val n = r.wishes.size
    var choosing by remember { mutableStateOf(false) }
    LazyVerticalGrid(
        GridCells.Fixed(3), Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 110.dp),
        horizontalArrangement = Arrangement.spacedBy(11.dp), verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "top", span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Title(if (n == 1) tr("1 wish found") else tr("%d wishes found", n), size = 30f)
                if (n >= Import.MAX) Small(tr("These are the first %d. Import the rest from a second link.", Import.MAX), Modifier.padding(top = 6.dp), size = 15f)
                ValueLine(tr("Import to"), s.to?.let { Repo.mineName(it) } ?: tr("New wishlist"), Modifier.padding(top = 8.dp)) { choosing = true }
                if (s.to == null) Field(tr("Name of the new wishlist"), s.name, { s.name = it.take(60) })
                Small(tr("Tap a wish you don’t want to import."), Modifier.padding(top = 14.dp), size = 15f)
            }
        }
        itemsIndexed(r.wishes) { i, w -> FoundCell(w, i, i in s.chosen, if (i in s.there) tr("Already on %s", Repo.mineName(s.to ?: "")) else null) { s.tap(i) } }
    }
    if (choosing) Sheet({ choosing = false }, tr("Import to")) { sheet ->
        Column {
            RowItem(tr("New wishlist"), end = { if (s.to == null) Pic(Icons.check, tint = k.accent) }) { s.goTo(null); sheet.close() }
            Repo.mineIds.forEach { id ->
                val c = remember(id, Repo.mineVersion) { Repo.mine(ctx, id).wishes.count { it.bin == 0L } }
                RowItem(Repo.mineName(id), sub = if (c == 1) tr("1 wish") else tr("%d wishes", c), end = { if (s.to == id) Pic(Icons.check, tint = k.accent) }) { s.goTo(id); sheet.close() }
            }
        }
    }
}

@Composable
private fun FoundCell(w: Found, i: Int, on: Boolean, note: String?, onTap: () -> Unit) {
    val k = ink
    Column(Modifier.fillMaxWidth().tap(role = androidx.compose.ui.semantics.Role.Checkbox, onTap = onTap).semantics(mergeDescendants = true) { selected = on }) {
        Box {
            Photo(w.image, Modifier.fillMaxWidth().aspectRatio(.95f), 18.dp, i = i, faded = !on)
            TickMark(on, Modifier.align(Alignment.TopEnd).padding(7.dp))
        }
        Words(w.title.ifBlank { shopHost(w.url) ?: tr("Wish") }, Modifier.padding(top = 6.dp), size = 12.5f, max = 1, color = if (on) k.ink else k.muted)
        val under = note ?: w.price?.let { money(it, w.currency) }
        if (under != null) Small(under, size = 12.5f, max = 2)
    }
}

@Composable
internal fun Done(s: ImportState, onOpen: () -> Unit) {
    val app = LocalApp.current
    val r = s.found ?: return
    val id = s.to ?: return
    val site = Import.siteName(r.site)
    var shared by remember { mutableStateOf(false) }
    val ws = remember { s.picked() }
    LazyVerticalGrid(
        GridCells.Fixed(2), Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = 40.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp), verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item(key = "top", span = { GridItemSpan(maxLineSpan) }) {
            Column {
                Title(Repo.mineName(id), size = 30f)
                Small((if (s.added == 1) tr("1 wish imported.") else tr("%d wishes imported.", s.added)) + " " + tr("Missing photos and prices appear within a minute."), Modifier.padding(top = 8.dp, bottom = 16.dp), size = 16f)
                if (site.isNotEmpty() && !shared) Note(tint = true) {
                    Name(tr("Share this wishlist"))
                    Small(tr("Friends’ reservations on %s aren’t imported. If everyone uses this wishlist, nobody buys the same gift twice.", shopTitle(Shop(site, ""))), Modifier.padding(top = 4.dp, bottom = 14.dp), size = 15f, color = ink.ink)
                    Two(Modifier, { x -> BigButton(tr("Share"), x) { shared = true; app.go(Deep.ShareCard(id)) } }, { x -> BigButton(tr("Not now"), x, soft = true) { shared = true } })
                }
                else BigButton(tr("Open the wishlist"), onTap = onOpen)
            }
        }
        itemsIndexed(ws) { i, w ->
            Column {
                Photo(w.image, Modifier.fillMaxWidth().aspectRatio(1f), 20.dp, i = i)
                Name(w.title, Modifier.padding(top = 8.dp), size = 15f)
                w.price?.let { Small(money(it, w.currency)) }
            }
        }
    }
}
