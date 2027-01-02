package com.wishlist.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wishlist.app.AppState
import com.wishlist.app.mine
import com.wishlist.app.AskDialog
import com.wishlist.app.DeleteFlow
import com.wishlist.app.ListModel
import com.wishlist.app.ListOrder
import com.wishlist.app.Live
import com.wishlist.app.LiveRefresh
import com.wishlist.app.LocalPlaces
import com.wishlist.app.LocalWishDeco
import com.wishlist.app.MoveFlow
import com.wishlist.app.MyLists
import com.wishlist.app.Occasions
import com.wishlist.app.PriceRefresh
import com.wishlist.app.ReactionsLoader
import com.wishlist.app.Repo
import com.wishlist.app.ResCounts
import com.wishlist.app.ReserveNowDialog
import com.wishlist.app.SelectingFlag
import com.wishlist.app.Shared
import com.wishlist.app.Wish
import com.wishlist.app.WishDeco
import com.wishlist.app.WishFocus
import com.wishlist.app.catLabel
import com.wishlist.app.keptOrder
import com.wishlist.app.listLine
import com.wishlist.app.listPageSource
import com.wishlist.app.rememberWishOpener
import com.wishlist.app.showToast
import com.wishlist.app.shownCategory
import com.wishlist.app.shownWishes
import com.wishlist.app.sortWishes
import com.wishlist.app.touchRecent
import com.wishlist.app.tr
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/** An open wishlist, yours or one you make together: loose photos; holding one lifts it with its menu. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ListPage(a: AppState, snack: SnackbarHostState) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val places = LocalPlaces.current
    val m = remember { ListModel(ctx) }
    val together = Shared.active != null
    val code = Shared.active.orEmpty()
    LaunchedEffect(Repo.openMine, Shared.active) { m.picked = emptySet(); Repo.touchRecent(ctx, Shared.active?.let { "s:$it" } ?: ("m:" + Repo.openMine)) }
    LiveRefresh(Shared.active?.let { Live.listTopic(it) }, together, 20_000) { while (Shared.busy()) delay(300); Shared.refresh(ctx) }
    LaunchedEffect(Shared.notice) { val n = Shared.notice; if (n.isNotEmpty()) { Shared.clearNotice(); snack.showToast(n) } }
    SelectingFlag(m.selecting)
    BackHandler(m.searching) { m.stopSearch() }
    BackHandler(m.selecting) { m.picked = emptySet() }

    val listKey = ListOrder.openKey()
    val order = orderOf(ListOrder.sortFor(ctx, listKey))
    val source = if (together) Repo.wishes.map { it.copy(star = false, got = false) } else Repo.wishes
    val cats = Repo.cats.filter { c -> source.any { it.category == c } }
    val cat = shownCategory(m.cat, cats)
    SideEffect { places.listCat = if (cat == "All") "" else cat; places.listCatOf = Shared.active ?: Repo.openMine }
    val list = shownWishes(source, cat, m.query, order, ListOrder.order(ctx, listKey))
    val grid = rememberLazyStaggeredGridState()
    FocusOnWish(list, grid, m, cat, snack)

    val pull = rememberPullToRefreshState()
    var refreshing by remember { mutableStateOf(false) }
    if (refreshing) LaunchedEffect(Unit) {
        val job = PriceRefresh.start(ctx, Shared.active) { msg -> snack.showToast(msg) }
        val done = withTimeoutOrNull(2500) { job.join() } != null
        refreshing = false
        if (!done) snack.showToast(tr("Checking prices…"))
    }
    val rx = if (together) code else Repo.mine(ctx, Repo.openMine).code
    ReactionsLoader(rx)
    val deco = rx?.let { c -> WishDeco(c, canReact = together, onBadge = if (!together) null else ({ w -> m.askBought = w })) }
    AskFocused(m, together)
    val hold = rememberHold()
    var gotStep by remember { mutableStateOf(false) }
    var arranging by remember { mutableStateOf(false) }
    var gotMany by remember { mutableStateOf<List<Wish>?>(null) }

    Column(Modifier.fillMaxSize()) {
        if (m.selecting) SelectBar(m.picked.size, all = list.isNotEmpty() && m.picked.size == list.size, onStop = { m.picked = emptySet() }) { if (m.picked.size == list.size) m.none() else m.picked = list.map { it.id }.toSet() }
        else ListBar(a, m)
        Box(Modifier.weight(1f).pullToRefresh(refreshing, pull, enabled = !m.selecting) { refreshing = true }) {
            if (together && Shared.gone) GoneList()
            else CompositionLocalProvider(LocalWishDeco provides deco) {
                Wall(list, grid, bottom = if (m.selecting) 150.dp else 120.dp, top = {
                    ListTop(a, m, source, cats, cat, order, listKey, list.isEmpty()) { arranging = true }
                }) { w, i ->
                    val open = rememberWishOpener(w.id) { listPageSource(ctx, w.id, together, m, deco, null) }
                    val on = w.id in m.picked
                    if (m.selecting) WishCell(w, i, press = Modifier.tap(label = if (on) tr("Untick") else tr("Tick")) { m.toggle(w) }, ticked = on)
                    else Together(w, i, together, m, Modifier.holdable(hold, w.id, tr("Open")) { open?.invoke() })
                }
            }
            if (!m.selecting && !(together && Shared.gone)) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
                Fade(Modifier.height(96.dp))
                FloatingButton(tr("Add a wish"), Icons.plus, Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = 20.dp)) { a.addWish(if (together) code else MyLists.saveKey(Repo.openMine, false)) }
            }
            if (m.selecting) SelectActions(m.picked.isNotEmpty(), !together, Modifier.align(Alignment.BottomCenter),
                onGot = { gotMany = list.filter { it.id in m.picked } },
                onMove = { copy -> val ids = m.picked; m.picked = emptySet(); MoveFlow.ask(ids); MoveFlow.choose(copy) },
                onDelete = { DeleteFlow.requestMany(ctx, Repo.wishes.filter { it.id in m.picked }) { m.picked = emptySet() } })
            if (pull.distanceFraction > 0f || refreshing) PullToRefreshDefaults.Indicator(pull, refreshing, Modifier.align(Alignment.TopCenter))
        }
    }

    hold.key?.let { key ->
        val w = source.firstOrNull { it.id == key }
        if (w == null) hold.drop() else HoldMenu(
            hold, if (gotStep) gotChoices(ctx, listOf(w)) else holdChoices(ctx, w, !together, m, { sharing = it }) { gotStep = true },
            title = if (gotStep) tr("How did you get it?") else null, onClose = { gotStep = false }
        ) { WishCell(w, list.indexOf(w).coerceAtLeast(0), move = false) }
    }
    gotMany?.let { ws -> GotSheet(ws, onClose = { gotMany = null }) { m.picked = emptySet() } }
    if (arranging) ArrangePage(shownWishes(source, "All", "", ListOrder.MINE, ListOrder.order(ctx, listKey)), onBack = { arranging = false }) { ids ->
        arranging = false
        val was = ListOrder.order(ctx, listKey) to order
        ListOrder.save(ctx, listKey, keptOrder(ids, ids, sortWishes(source, "new").map { it.id }))
        scope.launch {
            if (snack.showToast(tr("Order saved"), tr("Undo")) == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                ListOrder.save(ctx, listKey, was.first); ListOrder.setSort(ctx, listKey, was.second)
            }
        }
    }
    m.askBought?.let { w -> AskDialog(code, w, Occasions.ofOpen(ctx), onClose = { m.askBought = null }) { s -> scope.launch { snack.showToast(s) } } }
    m.reserveNow?.let { w -> ReserveNowDialog(w, onReserve = { m.reserve(w, true) }, onClose = { m.reserveNow = null }) }
    m.editing?.let { w -> androidx.compose.runtime.key(w.id) { EditWish(w) { m.editing = null } } }
    m.historyId?.let { id -> Repo.wishes.firstOrNull { it.id == id } }?.let { w -> PricePage(w) { m.historyId = null } }
}

/** The wish whose share sheet is open. One for the app, so the wish page and the wall open the same one. */
internal var sharing by mutableStateOf<Wish?>(null)

@Composable
private fun ListBar(a: AppState, m: ListModel) {
    if (m.searching) {
        val f = remember { FocusRequester() }
        FocusSoon(f)
        Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 18.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTap(Icons.back, tr("Stop searching")) { m.stopSearch() }
            Search(m.query, { m.query = it }, tr("Search %s", Repo.listName), Modifier.weight(1f), f)
        }
        return
    }
    val menu = rememberFold()
    Bar({ a.goHome() }) {
        IconTap(Icons.search, tr("Search this wishlist")) { m.searching = true }
        IconTap(Icons.more, tr("More options"), Modifier.foldsFrom(menu)) { menu.toggle() }
    }
    Fold(menu, listOf(
        Choice(tr("Wishlist settings"), Icons.settings) { a.listSettings = true },
        Choice(tr("Select wishes"), Icons.select) { m.startSelecting() }
    ))
}

/** The name, who is in it or Share, how many wishes, the order and the category. */
@Composable
private fun ListTop(a: AppState, m: ListModel, all: List<Wish>, cats: List<String>, cat: String, order: String, listKey: String, empty: Boolean, arrange: () -> Unit) {
    val ctx = LocalContext.current
    val together = Shared.active != null
    Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Title(Repo.listName, Modifier.weight(1f).padding(top = 6.dp), size = 26f, max = 4)
        if (together) PeoplePill(Shared.active.orEmpty()) { a.inviteDlg = true }
        else Pill(tr("Share"), icon = Icons.share) { com.wishlist.app.NameGate.ensureListName { a.shareCard = Repo.openMine } }
    }
    Small(listLine(all), Modifier.padding(top = 2.dp))
    if (all.isEmpty()) {
        Cover(emptyList(), Modifier.padding(top = 22.dp), height = 200.dp, plus = true)
        Name(tr("Add your first wish"), Modifier.padding(top = 20.dp), size = 17f)
        Small(tr("Tap the button below. Or share something you love from any shop to Wishlist."), Modifier.padding(top = 3.dp), size = 15f)
        return
    }
    val o = rememberFold(); val c = rememberFold()
    Row(Modifier.padding(top = 6.dp, bottom = 2.dp), horizontalArrangement = Arrangement.spacedBy(20.dp)) {
        OrderWord(tr(ORDERS.first { it.first == order }.second), Modifier.foldsFrom(o)) { o.toggle() }
        if (cats.isNotEmpty()) OrderWord(if (cat == "All") tr("All") else catLabel(cat), Modifier.foldsFrom(c)) { c.toggle() }
    }
    Fold(o, orderChoices(order, { m.setSort(listKey, it) }, arrange), 246.dp)
    Fold(c, categoryChoices(cat, cats) { m.cat = it })
    if (empty) Empty(
        Icons.search, if (m.query.isNotBlank()) tr("Nothing found for “%s”", m.query.trim()) else tr("Nothing here"), tr("Try another word or category."),
        button = tr("Show all wishes")
    ) { m.stopSearch(); m.cat = "All" }
}

/** "Newest first ⌄": a word that opens its menu. */
@Composable
internal fun OrderWord(text: String, modifier: Modifier = Modifier, onTap: () -> Unit) {
    val k = ink
    Row(modifier.tap(onTap = onTap).height(44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Words(text, size = 14.5f, color = k.muted, weight = W6); Pic(Icons.down, size = 15.dp, tint = k.muted)
    }
}

/** A wish on the wall; on a wishlist you make together with its Reserve button. */
@Composable
private fun Together(w: Wish, i: Int, together: Boolean, m: ListModel, press: Modifier) {
    if (!together) { WishCell(w, i, press = press); return }
    val code = Shared.active.orEmpty()
    ReserveCell(w, i, code, Shared.reserved[w.id], press, onReserve = { on -> m.reserve(w, on) }, onAsk = { m.askBought = w })
}

/** Scrolls to the wish a notification or a chat is about and opens it. */
@Composable
private fun FocusOnWish(list: List<Wish>, grid: androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState, m: ListModel, cat: String, snack: SnackbarHostState) {
    val scope = rememberCoroutineScope()
    LaunchedEffect(WishFocus.target, cat, m.query, list.map { it.id }) {
        val t = WishFocus.target ?: return@LaunchedEffect
        val i = list.indexOfFirst { it.id == t }
        if (i < 0) {
            if (cat != "All" || m.query.isNotEmpty()) { m.cat = "All"; m.stopSearch() } else {
                if (Shared.active != null) delay(6000)
                WishFocus.target = null
                scope.launch { snack.showToast(tr("This wish is no longer on the wishlist")) }
            }
            return@LaunchedEffect
        }
        delay(150); grid.animateScrollToItem(i + 1); WishFocus.glow(t); WishFocus.target = null
    }
}

/** A tapped "X is free again": that wish, with "Reserve it now?". */
@Composable
private fun AskFocused(m: ListModel, together: Boolean) {
    val places = LocalPlaces.current
    LaunchedEffect(places.askFocus, Shared.active, Shared.reserved) {
        val (code, id, reserve) = places.askFocus ?: return@LaunchedEffect
        if (!together || code != Shared.active) return@LaunchedEffect
        val w = Repo.wishes.firstOrNull { it.id == id && it.bin == 0L } ?: return@LaunchedEffect
        places.askFocus = null
        WishFocus.target = id
        if (reserve && Shared.reserved[id] == null) m.reserveNow = w
    }
}
