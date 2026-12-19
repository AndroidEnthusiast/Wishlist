package com.wishlist.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/*
 * The Shopping tab (owner, 19 December 2026; docs/decisions/shopping.md "Step 3"), Quiet only (Gen Z chaos keeps
 * My shops, ShopsScreen.kt). Only draws; ShopTabModel holds what it shows and does. Two tabs, "All shops | My shops",
 * with the underline that glides and a swipe between them, as on Home (STYLE.md: the same thing works the same
 * everywhere). All shops is ShopTabGrid.kt; the tiles are in ShopTabParts.kt.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ShopTabScreen(snack: SnackbarHostState, onProfile: () -> Unit, onFound: (String, Meta?) -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()
    val m = remember { ShopTabModel(ctx, scope, snack) }
    m.onFound = onFound
    LaunchedEffect(Unit) { m.start() }
    val pager = rememberPagerState { 2 }
    // The model's tab and the pager follow each other (a swipe, a tap on a tab, "Browse all shops", a shop added).
    LaunchedEffect(m.tab) { if (pager.currentPage != m.tab) pager.animateScrollToPage(m.tab) }
    LaunchedEffect(pager.currentPage) { m.tab = pager.currentPage }
    BackHandler(enabled = m.query.isNotEmpty() || m.tab == 1) { if (m.query.isNotEmpty()) m.query = "" else m.tab = 0 }
    Scaffold(
        containerColor = cs.background,
        topBar = {
            ShopsTop(tr("Shopping")) {
                // The second way to add a shop by its link (owner: "a + sign somewhere else"), on My shops only, so
                // it can't be mixed up with the + on the tiles.
                if (m.tab == 1) IconButton(onClick = { m.addNew() }) { Icon(AppIcons.Add, tr("Add a shop by its link")) }
                ProfileButton(onProfile)
            }
        },
        snackbarHost = { AppSnackbarHost(snack) }
    ) { pad ->
        // Redraws when the list, a state, a logo or your shops change.
        val v = ShopCatalog.version + ShopOwnLogo.version + Shops.version + MyShops.version
        Column(Modifier.padding(pad).fillMaxSize()) {
            UnderlineTabs(listOf(tr("All shops"), tr("My shops")), pager.targetPage, { i -> scope.launch { pager.animateScrollToPage(i) } })
            HorizontalPager(pager, verticalAlignment = Alignment.Top, modifier = Modifier.fillMaxSize(), key = { it }) { p ->
                if (p == 0) AllShops(m, v) else MyShopsPage(m, v)
            }
        }
    }
    m.open?.let { s -> ShopBrowser(s, onClose = { m.close() }, onFound = onFound, search = m.searched) }
    if (m.adding) AddShopDialog(
        start = m.addStart, inTab = true, onAdd = { n, a -> m.addShop(n, a) }, onAddLogo = { n, a, l -> m.addShop(n, a, l) },
        onClose = { m.adding = false; m.addStart = "" }
    )
    m.sheetFor?.let { t -> ShopSheet(m, t) }
    m.logoFor?.let { s -> ShopLogoPick(onPicked = { m.logoChosen(s, it) }, onCancel = { m.logoFor = null }) }
}

/** My shops: your shops as a grid, newest first, then "Add a shop"; empty: a tip and "Browse all shops". */
@Composable
private fun MyShopsPage(m: ShopTabModel, v: Int) {
    val mine = remember(v) { m.mine() }
    LazyVerticalGrid(
        GridCells.Fixed(4), Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (mine.isEmpty()) {
            item(span = { GridItemSpan(maxLineSpan) }, key = "empty") {
                EmptyState(AppIcons.Bookmark, tr("Open a shop you like and tap the bookmark to keep it here."), tr("Browse all shops"), onAction = { m.tab = 0 })
            }
            return@LazyVerticalGrid
        }
        items(mine, key = { "m" + it.shop.host }) { t ->
            GridShop(t, { m.tap(it) }, { m.sheetFor = it })
        }
        item(key = "add") { AddShopTile { m.addNew() } }
    }
}

/**
 * A shop's sheet, from holding its tile (owner, 19 December 2026): Save to My shops, or Remove from My shops (red;
 * Undo after); a shop that doesn't work now explains itself and offers "Open in Chrome"; your own shop "Change logo".
 */
@Composable
private fun ShopSheet(m: ShopTabModel, t: ShopTileData) {
    DropdownMenu(true, onDismissRequest = { m.sheetFor = null }) {
        if (t.broken) Text(
            tr("%s isn’t working in the app right now. It comes back here by itself once it works again.", t.shop.name),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(16.dp)
        )
        if (!t.saved) DropdownMenuItem(
            text = { Text(tr("Save to My shops")) }, onClick = { m.sheetFor = null; m.toggle(t) }, leadingIcon = { Icon(AppIcons.Bookmark, null) }
        )
        if (t.broken) DropdownMenuItem(text = { Text(tr("Open in Chrome")) }, onClick = { m.openInChrome(t.shop) }, leadingIcon = { Icon(AppIcons.OpenOutside, null) })
        if (t.own) DropdownMenuItem(
            text = { Text(tr("Change logo")) }, onClick = { m.sheetFor = null; m.logoFor = t.shop }, leadingIcon = { Icon(AppIcons.Gallery, null) }
        )
        if (t.saved) DropdownMenuItem(
            text = { Text(tr("Remove from My shops")) }, onClick = { m.sheetFor = null; m.toggle(t) },
            leadingIcon = { Icon(AppIcons.Delete, null) }, danger = true
        )
    }
}
