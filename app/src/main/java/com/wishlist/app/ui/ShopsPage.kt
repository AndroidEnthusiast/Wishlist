package com.wishlist.app.ui

import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.focus.FocusRequester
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
import androidx.compose.ui.unit.dp
import com.wishlist.app.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import coil.compose.AsyncImage
import coil.request.ImageRequest

/* Shops (owner, 2 January 2027): everything on one page: search, your shops, all shops with their kinds. What it shows and does is ShopTabModel. */

@Composable
internal fun ShopsPage(a: AppState, snack: SnackbarHostState) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val m = remember { ShopTabModel(ctx, scope, snack) }
    var searching by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { m.start() }
    val stop = { searching = false; m.query = "" }
    BackHandler { if (searching) stop() else a.goHome() }
    val v = ShopCatalog.version + ShopOwnLogo.version + Shops.version + MyShops.version
    val hold = rememberHold()
    if (searching) ShopSearch(m, v, hold, stop) else AllOnOne(a, m, v, hold) { searching = true }
    (hold.key as? HeldShop)?.let { s ->
        val t = s.tile
        HoldMenu(hold, listOfNotNull(
            Choice(if (t.saved) tr("Remove from My shops") else tr("Save to My shops"), Icons.bookmark) { m.toggle(t) },
            if (t.broken) Choice(tr("Open in Chrome"), Icons.open) { m.openInChrome(t.shop) } else null,
            if (t.own) Choice(tr("Change logo"), Icons.photo) { m.logoFor = t.shop } else null
        )) { ShopTileDown(t) }
    }
    m.open?.let { s ->
        ShopInside(s, m.searched, onClose = { m.close() }, onFound = { u, meta -> a.addTarget = null; a.prefillMeta = meta; a.fromShop = true; a.prefill = u; a.adding = true })
    }
    if (m.adding) AddShop(m) { m.adding = false; stop() }
    m.sheetFor?.let { NotWorking(m, it) }
    LogoPick(m)
}

private class HeldShop(val tile: ShopTileData, val at: String) {
    override fun equals(other: Any?) = other is HeldShop && other.at == at && other.tile.shop.host == tile.shop.host
    override fun hashCode() = at.hashCode() * 31 + tile.shop.host.hashCode()
}

private fun LazyGridScope.wide(key: String, content: @Composable () -> Unit) = item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun AllOnOne(a: AppState, m: ShopTabModel, v: Int, hold: HoldState, onSearch: () -> Unit) {
    val k = ink
    val state = rememberLazyGridState()
    val scope = rememberCoroutineScope()
    val mine = remember(v) { m.mine() }
    // Names that start with a number come last, as in the letters.
    val tiles = remember(v, m.kind) { m.grid().partition { m.letterOf(it) != "#" }.let { it.first + it.second } }
    val kinds = remember(v) { m.kinds() }
    val heads = if (mine.isEmpty()) 3 else 5 + mine.size
    // A new kind while the kinds are at the top: the page starts at its first shop again.
    LaunchedEffect(m.kind) { if (state.firstVisibleItemIndex >= heads) state.scrollToItem(heads - 1) }
    Box(Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            GridCells.Fixed(4), Modifier.fillMaxSize(), state, contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = UnderBar),
            horizontalArrangement = Arrangement.spacedBy(13.dp), verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            wide("top") {
                Column {
                    TabTop(a)
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Title(tr("Shops"), Modifier.weight(1f), size = 28f)
                        Pill(tr("Add a shop"), icon = Icons.plus) { m.addNew() }
                    }
                }
            }
            wide("search") {
                Row(
                    Modifier.fillMaxWidth().block(k, round(25.dp, 16.dp), if (k.chaos) k.card else k.soft, 4.dp).tap(label = tr("Search"), onTap = onSearch).heightIn(min = 50.dp).padding(horizontal = 16.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) { Pic(Icons.search, size = 20.dp, tint = k.muted); Words(tr("Search shops or products"), size = 16f, color = k.muted, max = 1) }
            }
            if (mine.isNotEmpty()) {
                wide("minehead") { Title(tr("My shops"), Modifier.padding(top = 8.dp), size = 20f) }
                items(mine, key = { "m" + it.shop.host }) { t -> HoldTile(t, "m", hold, m) }
                wide("allhead") { Title(tr("All shops"), Modifier.padding(top = 8.dp), size = 20f) }
            }
            wide("kinds") {
                Chips(listOf(tr("All")) + kinds.map { it.name }, kinds.indexOfFirst { it.id == m.kind } + 1, Modifier.layoutWide(20.dp)) { n -> m.kind = kinds.getOrNull(n - 1)?.id }
            }
            items(tiles, key = { "s" + it.shop.host }) { t -> HoldTile(t, "s", hold, m) }
        }
        if (m.kind == null && tiles.size > 24) Letters(tiles, m, state.isScrollInProgress && state.firstVisibleItemIndex >= heads - 4, Modifier.align(Alignment.CenterEnd)) { i -> scope.launch { state.scrollToItem(heads + i) } }
    }
}

@Composable
private fun HoldTile(t: ShopTileData, at: String, hold: HoldState, m: ShopTabModel) {
    val key = HeldShop(t, at)
    ShopTileDown(t, Modifier.graphicsLayer { alpha = if (hold.key == key) 0f else 1f }.holdable(hold, key, tr("Open %s", t.shop.name)) { m.tap(t) })
}

/** A shop: its logo with its name under it. */
@Composable
internal fun ShopTileDown(t: ShopTileData, modifier: Modifier = Modifier) {
    val k = ink
    Column(modifier.fillMaxWidth().semantics(mergeDescendants = true) { if (t.saved) stateDescription = tr("In My shops") }, horizontalAlignment = Alignment.CenterHorizontally) {
        ShopLogo(t, Modifier.fillMaxWidth().aspectRatio(1f).graphicsLayer { alpha = if (t.broken) 0.35f else 1f })
        Words(t.shop.name, Modifier.fillMaxWidth().padding(top = 6.dp), size = 12.5f, weight = if (k.chaos) W7 else W6, max = 1, align = TextAlign.Center)
        if (t.broken) Small(tr("Not working"), Modifier.fillMaxWidth(), size = 11.5f, align = TextAlign.Center)
    }
}

/** The logo filling its tile; until it is on this phone, the shop's name in the shop's own colour. */
@Composable
internal fun ShopLogo(t: ShopTileData, modifier: Modifier = Modifier) = BoxWithConstraints(modifier) {
    val k = ink
    val shape = RoundedCornerShape(if (k.chaos) maxWidth * 0.16f else maxWidth * 0.24f)
    val bg = if (t.logo == null && t.fill == null) (if (k.chaos) Loud.all[Math.floorMod(t.shop.name.hashCode(), 4)] else k.tint) else nameTileColour(t.shop.name, t.fill)
    val text = if (t.logo == null && t.fill == null) (if (k.chaos) Loud.ink else k.accent) else if (bg.luminance() > 0.55f) Color(0xFF191918) else Color.White
    val small = maxWidth < 50.dp
    val px = with(androidx.compose.ui.platform.LocalDensity.current) { maxWidth.roundToPx() }
    val size = maxWidth.value
    Box(
        Modifier.fillMaxSize().clip(shape).background(bg).insideLine(if (k.chaos) (if (small) 2.dp else 3.dp) else 1.dp, if (k.chaos) k.ink else Color.Black.copy(alpha = if (k.dark) 0f else .1f), shape),
        contentAlignment = Alignment.Center
    ) {
        if (t.logo != null) AsyncImage(
            ImageRequest.Builder(LocalContext.current).data(t.logo).size(px).memoryCacheKey(t.logo.path + "@" + t.logo.lastModified() + "@" + px).crossfade(false).build(),
            null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop
        )
        else if (small) Words(shopInitials(t.shop.name), size = size * .36f, weight = W7, color = text, max = 1)
        else androidx.compose.foundation.text.BasicText(
            t.shop.name, Modifier.padding(5.dp), style = k.words(12f, W7).copy(color = text, textAlign = TextAlign.Center), maxLines = if (' ' in t.shop.name.trim()) 3 else 1, softWrap = ' ' in t.shop.name.trim(),
            autoSize = with(androidx.compose.ui.platform.LocalDensity.current) { androidx.compose.foundation.text.TextAutoSize.StepBased(7.dp.toSp(), (size * .2f).dp.toSp()) }
        )
    }
}

/** A to Z along the edge while you scroll; tap or slide to go to a letter. */
@Composable
private fun Letters(tiles: List<ShopTileData>, m: ShopTabModel, moving: Boolean, modifier: Modifier, onJump: (Int) -> Unit) {
    val k = ink
    val starts = remember(tiles) { LinkedHashMap<String, Int>().also { s -> tiles.forEachIndexed { i, t -> s.getOrPut(m.letterOf(t)) { i } } } }
    val letters = remember(starts) { starts.keys.sortedBy { if (it == "#") "~" else it } }
    var at by remember { mutableStateOf<String?>(null) }
    var tall by remember { mutableIntStateOf(1) }
    var here by remember { mutableStateOf(false) }
    LaunchedEffect(moving, at) { if (moving || at != null) here = true else { delay(1400); here = false } }
    val shown by animateFloatAsState(if (here) 1f else 0f, label = "letters")
    fun jump(y: Float) { letters.getOrNull(((y / tall) * letters.size).toInt().coerceIn(0, letters.lastIndex))?.let { if (it != at) { at = it; onJump(starts[it] ?: 0) } } }
    if (shown == 0f && !here) return
    Row(modifier.graphicsLayer { alpha = shown }.padding(top = 110.dp, bottom = UnderBar), verticalAlignment = Alignment.CenterVertically) {
        at?.let { Box(Modifier.padding(end = 16.dp).size(64.dp).block(k, round(32.dp, 14.dp), if (k.chaos) Loud.lime else k.ink, 4.dp), contentAlignment = Alignment.Center) { Words(it, size = 28f, weight = W7, color = if (k.chaos) Loud.ink else k.page) } }
        Column(
            Modifier.width(26.dp).fillMaxHeight().onSizeChanged { tall = maxOf(1, it.height) }.semantics { contentDescription = tr("Go to a letter") }
                .pointerInput(letters) { detectVerticalDragGestures({ jump(it.y) }, { at = null }, { at = null }) { c, _ -> jump(c.position.y) } }
                .pointerInput(letters) { detectTapGestures(onPress = { jump(it.y); tryAwaitRelease(); at = null }) },
            verticalArrangement = Arrangement.SpaceEvenly, horizontalAlignment = Alignment.CenterHorizontally
        ) {
            val fits = (tall / with(androidx.compose.ui.platform.LocalDensity.current) { 15.dp.toPx() * fontScale.coerceAtLeast(1f) }).toInt().coerceAtLeast(1)
            val step = ((letters.size + fits - 1) / fits).coerceAtLeast(1)
            letters.filterIndexed { i, _ -> i % step == 0 }.forEach { Words(it, size = 10.5f, weight = W7, color = if (k.chaos) k.ink else k.accent, line = 1f) }
        }
    }
}

/** Searching: what you opened before, then the shops that match and where to look for a product. */
@Composable
private fun ShopSearch(m: ShopTabModel, v: Int, hold: HoldState, onCancel: () -> Unit) {
    val k = ink
    val focus = remember { FocusRequester() }
    val found = remember(v, m.query) { m.results().take(5) }
    val recent = remember(v) { m.recent() }
    val q = m.query.trim()
    FocusSoon(focus)
    Column(Modifier.fillMaxSize().imePadding()) {
        Row(Modifier.fillMaxWidth().padding(start = 20.dp, end = 12.dp, top = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Search(m.query, { m.query = it.take(200) }, tr("Shop or product"), Modifier.weight(1f), focus)
            Words(tr("Cancel"), Modifier.tap(onTap = onCancel).heightIn(min = 48.dp).padding(horizontal = 10.dp, vertical = 13.dp), size = 15.5f, weight = W6, max = 1)
        }
        LazyVerticalGrid(
            GridCells.Fixed(4), Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = UnderBar),
            horizontalArrangement = Arrangement.spacedBy(13.dp)
        ) {
            if (q.isEmpty()) {
                if (recent.isEmpty()) wide("hint") { Small(tr("Type the name of a shop, or something you’re looking for."), Modifier.padding(vertical = 26.dp), size = 16f) }
                else {
                    wide("recent") { Title(tr("Recently opened"), Modifier.padding(top = 26.dp, bottom = 12.dp), size = 20f) }
                    items(recent, key = { "r" + it.shop.host }) { t -> Box(Modifier.padding(bottom = 16.dp)) { HoldTile(t, "r", hold, m) } }
                    wide("clear") { PlainButton(tr("Clear recently opened"), color = k.muted) { m.clearRecent() } }
                }
                return@LazyVerticalGrid
            }
            if (found.isNotEmpty()) wide("shops") { Title(tr("Shops"), Modifier.padding(top = 24.dp, bottom = 4.dp), size = 20f) }
            found.forEach { t -> wide("f" + t.shop.host) { ShopRow(t.shop.name, { ShopLogo(t, it) }) { m.tap(t) } } }
            wide("at") { Title(tr("Search for “%s” at", q), Modifier.padding(top = 24.dp, bottom = 4.dp), size = 20f) }
            Shops.searchShops.forEachIndexed { i, s ->
                wide("q$i") { val t = rememberTile(s.shop); ShopRow(shopTitle(s.shop), { if (Shops.isSearch(s.shop.host)) RowIcon(Icons.search, it) else ShopLogo(t, it) }) { m.searchAt(i) } }
            }
            wide("lost") { Title(tr("Can’t find your shop?"), Modifier.padding(top = 24.dp, bottom = 4.dp), size = 20f) }
            wide("add") { ShopRow(tr("Add a shop with its web address"), { RowIcon(Icons.plus, it) }) { m.addByLink() } }
        }
    }
}

/** The name as it stands in a line: "Bol.com" rather than "bol.com". */
internal fun shopTitle(s: Shop): String = if (s.name == "bol.com") "Bol.com" else s.name

@Composable
internal fun RowIcon(g: Glyph, modifier: Modifier) { val k = ink; Box(modifier.block(k, round(10.dp, 8.dp), if (k.chaos) Loud.sky else k.soft, 0.dp, 2.dp), contentAlignment = Alignment.Center) { Pic(g, size = 20.dp, tint = if (k.chaos) Loud.ink else k.ink) } }

@Composable
internal fun ShopRow(name: String, mark: @Composable (Modifier) -> Unit, onTap: () -> Unit) =
    RowItem(name, i = name.length, max = 2, minHeight = 60.dp, lead = { mark(Modifier.size(42.dp)) }, end = { Pic(Icons.next, size = 18.dp, tint = ink.muted) }, onTap = onTap)
