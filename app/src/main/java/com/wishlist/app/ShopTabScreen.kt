package com.wishlist.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

/*
 * The shopping tab (owner, 17 December 2026; docs/decisions/shopping.md "Step 2"), Quiet only (Gen Z chaos keeps
 * My shops, ShopsScreen.kt). Only draws; ShopTabModel holds what it shows and does. The kind and A–Z pages are in
 * ShopTabPages.kt, the tiles and shelves in ShopTabParts.kt.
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
    BackHandler(enabled = m.query.isNotEmpty()) { m.query = "" }
    Scaffold(
        containerColor = cs.background,
        topBar = {
            ShopsTop(tr("Shopping")) { ProfileButton(onProfile) }
        },
        snackbarHost = { AppSnackbarHost(snack) }
    ) { pad ->
        // Redraws when the list, a state or a logo changes.
        val v = ShopCatalog.version + ShopOwnLogo.version + Shops.version
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState()).padding(bottom = 32.dp)) {
            SearchBox(m)
            if (m.offline) EmptyState(AppIcons.Search, tr("You’re offline. Search again when you’re connected."), tr("Try again"), onAction = { m.search(m.query) })
            if (m.query.isNotBlank()) Results(m)
            else Browse(m, v)
        }
    }
    // A shop opened from a full page opens over that page (ShopTabPages.kt).
    if (m.page == null) m.open?.let { s -> ShopBrowser(s, onClose = { m.close() }, onFound = onFound, search = m.searched) }
    m.page?.let { p -> ShopTabPage(m, p) }
    if (m.adding) AddShopDialog(start = m.addStart, inTab = true, onAdd = { n, a -> m.addShop(n, a) }, onClose = { m.adding = false; m.addStart = "" })
}

@Composable
private fun SearchBox(m: ShopTabModel) {
    val focus = LocalFocusManager.current
    OutlinedTextField(
        m.query, { m.query = it.take(200); m.offline = false }, singleLine = true,
        placeholder = { Text(tr("Search shops or products")) },
        leadingIcon = { Icon(AppIcons.Search, null) },
        trailingIcon = if (m.query.isNotEmpty()) ({ IconButton(onClick = { m.query = "" }) { Icon(AppIcons.Close, tr("Clear search")) } }) else null,
        shape = RoundedCornerShape(28.dp),
        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = androidx.compose.foundation.text.KeyboardActions(onSearch = { if (m.query.isNotBlank()) { focus.clearFocus(); m.search(m.query) } }),
        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 8.dp)
    )
}

/** What is typed: the matching shops at once, then today's product search; never a dead end (owner). */
@Composable
private fun Results(m: ShopTabModel) {
    val q = m.query.trim()
    val found = m.results()
    Column(Modifier.fillMaxWidth()) {
        found.take(30).forEach { ShopRow(it, { s -> m.openShop(s) }, if (it.own) tr("Added by you") else null) }
        if (found.isEmpty()) Text(
            tr("No shop called “%s” in the list.", q), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        SheetRow({ Icon(AppIcons.Search, null) }, tr("Search for “%s” in shops", q), { m.search(q) })
        if (found.isEmpty()) {
            SheetRow({ Icon(AppIcons.OpenOutside, null) }, tr("Search the web for “%s”", q), { m.searchWeb(q) })
            SheetRow({ Icon(AppIcons.Add, null) }, tr("Add it by its link"), { m.addByLink() })
        }
    }
}

/** Shelves: Recently opened or Popular first, Added by you, then the kinds; All shops A–Z last. */
@Composable
private fun Browse(m: ShopTabModel, v: Int) {
    val recent = remember(v) { m.recent() }
    val popular = remember(v) { m.popular() }
    val added = remember(v) { m.added() }
    val missing = remember(v) { m.missingLogos() }
    val open: (Shop) -> Unit = { m.openShop(it) }
    if (missing > 0) LogosLine(m.downloading) { m.downloadNow() }
    if (recent.isNotEmpty()) Shelf(tr("Recently opened"), recent, open, tr("Clear"), { m.clearRecent() }, onLong = { m.removeOwn(it) },
        onAdd = if (added.isEmpty()) ({ m.adding = true }) else null)
    Shelf(tr("Popular"), popular, open, onAdd = if (recent.isEmpty() && added.isEmpty()) ({ m.adding = true }) else null)
    if (added.isNotEmpty()) Shelf(tr("Added by you"), added, open, onLong = { m.removeOwn(it) }, onAdd = { m.adding = true })
    m.kinds().forEach { k ->
        val tiles = remember(v, k.id) { m.ofKind(k.id) }
        if (tiles.isNotEmpty()) Shelf(k.name, tiles.take(15), open, tr("See all"), { m.page = k.id })
    }
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)) {
        FilledTonalButton({ m.page = "az" }, Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
            Text(tr("All shops A–Z (%d)", remember(v) { m.shopCount() }))
        }
    }
}
