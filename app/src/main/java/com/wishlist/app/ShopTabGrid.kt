package com.wishlist.app

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/*
 * All shops (owner, 19 December 2026; docs/decisions/shopping.md "Step 3"): one lazy grid, so 580 shops scroll as
 * smoothly as a few (owner: "smooth and pure app experience"): only the tiles on screen are built, each logo decoded
 * at its tile's size, every tile with a stable key. Top to bottom: search; "Logos download on Wi-Fi" while logos are
 * missing; Recently opened; the category chips; the shops A–Z. While "All" is chosen and nothing is typed, a letter
 * strip on the right jumps to a letter, with the big letter bubble under your finger. Only draws.
 */
@Composable
internal fun AllShops(m: ShopTabModel, v: Int) {
    val state = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val typing = m.query.isNotBlank()
    val tiles = remember(v, m.kind) { m.grid() }
    val recent = remember(v) { m.recent() }
    val missing = remember(v) { m.missingLogos() }
    val found = remember(v, m.query) { m.results() }
    val strip = !typing && m.kind == null && tiles.size > 24
    // The rows above the shops, in order: the grid's first shop comes after them (for the letter strip's jumps).
    val heads = 1 + (if (m.offline) 1 else 0) + (if (!typing && missing > 0) 1 else 0) + (if (!typing && recent.isNotEmpty()) 1 else 0) + (if (!typing) 1 else 0)
    val chipsAt = heads - 1
    // Choosing a category keeps the chips where they are when the grid had scrolled past them (no jump to the top).
    var lastKind by remember { mutableStateOf(m.kind) }
    LaunchedEffect(m.kind) {
        if (m.kind != lastKind && state.firstVisibleItemIndex > chipsAt) state.scrollToItem(chipsAt)
        lastKind = m.kind
    }
    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            GridCells.Fixed(4), Modifier.fillMaxSize(), state = state,
            contentPadding = PaddingValues(start = 12.dp, end = if (strip) 28.dp else 12.dp, bottom = 32.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            wide("search") { SearchBox(m) }
            if (m.offline) wide("offline") {
                EmptyState(AppIcons.Search, tr("You’re offline. Search again when you’re connected."), tr("Try again"), onAction = { m.search(m.query) })
            }
            if (typing) results(m, found)
            else {
                if (missing > 0) wide("logos") { LogosLine(m.downloading) { m.downloadNow() } }
                if (recent.isNotEmpty()) wide("recent") { RecentRow(recent, { m.tap(it) }, { m.clearRecent() }) }
                wide("chips") { KindChips(m) }
                items(tiles, key = { "s" + it.shop.host }) { t ->
                    Box(Modifier.animateItem()) { GridShop(t, { m.tap(it) }, { m.sheetFor = it }, mark = true) }
                }
            }
        }
        if (strip) LetterStrip(tiles, heads, m, onJump = { i -> scope.launch { state.scrollToItem(i) } })
    }
}

private fun LazyGridScope.wide(key: String, content: @Composable () -> Unit) =
    item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

/** What is typed: the matching shops at once (as tiles, + too), then today's product search; never a dead end. */
private fun LazyGridScope.results(m: ShopTabModel, found: List<ShopTileData>) {
    val q = m.query.trim()
    items(found.take(40), key = { "r" + it.shop.host }) { t -> GridShop(t, { m.tap(it) }, { m.sheetFor = it }, mark = true) }
    if (found.isEmpty()) wide("none") {
        Text(
            tr("No shop called “%s” in the list.", q), style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
        )
    }
    wide("inshops") { SheetRow({ Icon(AppIcons.Search, null) }, tr("Search for “%s” in shops", q), { m.search(q) }) }
    if (found.isEmpty()) {
        wide("web") { SheetRow({ Icon(AppIcons.OpenOutside, null) }, tr("Search the web for “%s”", q), { m.searchWeb(q) }) }
        wide("bylink") { SheetRow({ Icon(AppIcons.Add, null) }, tr("Add it by its link"), { m.addByLink() }) }
    }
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
        modifier = Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 12.dp, bottom = 4.dp)
    )
}

/** The category chips, swiped sideways: "All" first, then each kind; a tap filters the grid at once. */
@Composable
private fun KindChips(m: ShopTabModel) {
    val kinds = remember(ShopCatalog.version) { m.kinds() }
    Row(
        Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterChip(m.kind == null, { m.kind = null }, { Text(tr("All")) })
        kinds.forEach { k -> FilterChip(m.kind == k.id, { m.kind = if (m.kind == k.id) null else k.id }, { Text(k.name) }) }
    }
}

/** The letter strip: tap or drag; the big bubble shows the letter while your finger is on it. */
@Composable
private fun LetterStrip(tiles: List<ShopTileData>, heads: Int, m: ShopTabModel, onJump: (Int) -> Unit) {
    // Where each letter starts in the grid (heads come first).
    val starts = remember(tiles) {
        val s = LinkedHashMap<String, Int>()
        tiles.forEachIndexed { i, t -> s.getOrPut(m.letterOf(t)) { i } }
        s
    }
    val letters = remember(starts) { starts.keys.sortedBy { if (it == "#") "~" else it } }
    var bubble by remember { mutableStateOf<String?>(null) }
    var h by remember { mutableIntStateOf(1) }
    fun jump(y: Float) {
        if (letters.isEmpty()) return
        val l = letters[((y / h) * letters.size).toInt().coerceIn(0, letters.lastIndex)]
        if (l != bubble) { bubble = l; onJump(heads + (starts[l] ?: 0)) }
    }
    Box(Modifier.fillMaxSize()) {
        Column(
            Modifier.align(Alignment.CenterEnd).width(28.dp).fillMaxHeight(0.8f).onSizeChanged { h = maxOf(1, it.height) }
                .semantics { contentDescription = tr("Jump to a letter") }
                .pointerInput(letters) {
                    detectVerticalDragGestures(onDragStart = { jump(it.y) }, onDragEnd = { bubble = null }, onDragCancel = { bubble = null }) { ch, _ -> jump(ch.position.y) }
                }
                .pointerInput(letters) { detectTapGestures(onPress = { jump(it.y); tryAwaitRelease(); bubble = null }) },
            verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // With big text not every letter fits: show every second (or third) one, like the phone's contacts app;
            // a drag still reaches every letter and the bubble names it.
            val style = MaterialTheme.typography.labelSmall
            val lineH = rememberTextMeasurer().measure("W", style).size.height.coerceAtLeast(1)
            val step = (letters.size + (h / lineH).coerceAtLeast(1) - 1) / (h / lineH).coerceAtLeast(1)
            letters.filterIndexed { i, _ -> i % step.coerceAtLeast(1) == 0 }.forEach {
                Text(it, style = style, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
        bubble?.let { l ->
            Box(
                Modifier.align(Alignment.Center).size(88.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) { Text(l, style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.onPrimary, fontWeight = FontWeight.Bold) }
        }
    }
}
