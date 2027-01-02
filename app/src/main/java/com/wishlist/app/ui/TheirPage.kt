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

import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState

/*
 * Someone else's wishes (owner, 2 January 2027: "the person leads"): a friend, someone in a group, the person you drew,
 * or a wishlist opened with a link. All their wishes at once; their wishlists are buttons above them.
 */

/** Whose page it is. [id]: their profile when they are your friend (new wishes are marked then). */
internal class Them(val name: String, val photo: String? = null, val id: String? = null, val bio: String = "")

/** One of their wishlists; [fetch]: how it is loaded (null: with its link). */
internal class TheirList(val code: String, val name: String, val fetch: (suspend () -> RemoteList?)? = null)

internal val THEIR_ORDERS = listOf("new" to "Newest first", ListOrder.MINE to "Their own order", "low" to "Lowest price", "high" to "Highest price")

/** One of their wishes and the wishlist it is on. */
internal class Theirs(val w: Wish, val st: FriendListState, val code: String)

/** What shows: [chosen] wishlist (null: all), searched, without reserved ones when [hide], in order; new ones first. */
internal fun theirWishes(all: List<Theirs>, chosen: String?, query: String, order: String, hide: Boolean, fresh: Set<Long>, taken: (Theirs) -> Boolean): List<Theirs> {
    val some = all.filter { (chosen == null || it.code == chosen) && matchesQuery(it.w, query) && !(hide && taken(it)) }.distinctBy { it.w.id }
    val byId = some.associateBy { it.w.id }
    val sorted = if (order == ListOrder.MINE) some else sortWishes(some.map { it.w }, order).map { byId.getValue(it.id) }
    return if (order == "new") sorted.sortedBy { if (it.w.got) 2 else if (it.w.id in fresh) 0 else 1 } else sorted.sortedBy { it.w.got }
}

@Composable
internal fun TheirPage(
    who: Them, lists: List<TheirList>, snack: SnackbarHostState, onBack: () -> Unit, more: List<Choice>, moreHead: (@Composable () -> Unit)? = null,
    chosen: String? = null, reactions: Boolean = true, over: ((Wish) -> Boolean)? = null, chat: Boolean = true,
    beside: (@Composable () -> Unit)? = null, top: @Composable () -> Unit = {}
) {
    val ctx = LocalContext.current
    val go = LocalGo.current
    val scope = rememberCoroutineScope()
    val states = lists.associate { l -> l.code to key(l.code) { remember { FriendListState(ctx, Friend(l.code, l.name), snack, scope, who.id).apply { FriendCache.loaded[l.code]?.let { remote = it; state = "ok" } } } } }
    lists.forEach { l -> key(l.code) {
        val st = states.getValue(l.code)
        LaunchedEffect(l.code, st.tick) { Live.follow(Live.listTopic(l.code), 20_000) { st.refresh(l.fetch) } }
        ReactionsLoader(if (reactions) l.code else null)
        LaunchedEffect(st.remote) { st.remote?.let { FriendCache.loaded = FriendCache.loaded + (l.code to it) } }
    } }
    var pick by remember(lists.map { it.code }, chosen) { mutableStateOf(chosen?.takeIf { c -> lists.any { it.code == c } }) }
    var searching by remember { mutableStateOf(false) }
    var query by remember { mutableStateOf("") }
    var picked by remember { mutableStateOf<String?>(null) }
    var hide by remember { mutableStateOf(false) }
    val stop = { searching = false; query = "" }
    BackHandler(searching) { stop() }

    fun left(t: Theirs) = reserveState(t.w, ResCounts.of(t.code, t.w.id), t.st.res[t.w.id])
    val all = lists.flatMap { l -> val st = states.getValue(l.code); st.remote?.takeIf { st.state != "gone" }?.wishes.orEmpty().filter { it.bin == 0L && it.id != ABOUT_ITEM_ID }.map { Theirs(it, st, l.code) } }
    val fresh = states.values.flatMap { it.fresh }.toSet()
    // Their own order, when they made one, until you choose another (owner, 2 January 2027).
    val ordered = lists.any { l -> (pick == null || pick == l.code) && states.getValue(l.code).remote?.ordered == true }
    val order = picked?.takeIf { it != ListOrder.MINE || ordered } ?: if (ordered) ListOrder.MINE else "new"
    val shown = theirWishes(all, pick, query, order, hide, fresh) { left(it) == "taken" || it.w.got }
    val grid = rememberLazyStaggeredGridState()
    val hold = rememberHold()
    var emojis by remember { mutableStateOf<Theirs?>(null) }
    val first = who.name.ifBlank { null }

    Focus(shown, all, states, grid, { pick = null; stop(); hide = false }, snack)
    Column(Modifier.fillMaxSize()) {
        if (searching) {
            val f = remember { androidx.compose.ui.focus.FocusRequester() }
            FocusSoon(f)
            Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 18.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
                IconTap(Icons.back, tr("Stop searching"), onTap = stop)
                Search(query, { query = it }, if (first != null) tr("Search %s’s wishes", first) else tr("Search these wishes"), Modifier.weight(1f), f)
            }
        } else {
            val menu = rememberFold()
            Bar(onBack) {
                if (all.isNotEmpty()) IconTap(Icons.search, tr("Search these wishes")) { searching = true }
                if (more.isNotEmpty()) IconTap(Icons.more, tr("More options"), Modifier.foldsFrom(menu)) { menu.toggle() }
            }
            Fold(menu, more, head = moreHead?.let { h -> { _ -> h() } })
        }
        Wall(shown.map { it.w }, grid, top = {
            WhoTop(who, beside)
            top()
            Lists(lists, states, pick) { pick = it }
            Tools(all.size, order, ordered, hide, { picked = it }) { hide = !hide }
            Nothing(lists, states, all, shown, who, query, pick, onBack) { stop(); hide = false; pick = null }
        }) { w, i ->
            val t = shown.firstOrNull { it.w.id == w.id } ?: return@Wall
            val deco = if (reactions) WishDeco(t.code, canReact = true) else null
            val open = rememberWishOpener(w.id) { friendPageSource(t.code, w.id, t.st, deco, first) }
            ReserveCell(
                w, i, t.code, t.st.res[w.id], Modifier.holdable(hold, w.id, tr("Open")) { open?.invoke() }, first,
                onReserve = { on -> t.st.toggle(w, on) }, onCount = { n -> t.st.reserveCount(w, n) }, onAsk = { t.st.askBought = w },
                fresh = w.id in fresh, more = if (over?.invoke(w) == true) tr("· Over the budget") else null
            )
        }
    }
    hold.key?.let { key ->
        val t = all.firstOrNull { it.w.id == key }
        if (t == null) hold.drop() else HoldMenu(hold, listOfNotNull(
            Choice(tr("Add to my wishlist"), Icons.plus) { AddToMine.ask(t.w) },
            if (chat && who.id != null) Choice(tr("Ask %s about this", first ?: tr("your friend")), Icons.chat) { go(Deep.Chat(who.id, ChatWish.of(t.w, t.code))) } else null,
            Choice(tr("Share"), Icons.share) { sharing = t.w }
        ), top = if (!reactions) null else { close ->
            ReactRow(Reactions.of(t.code, t.w.id).firstOrNull { it.mine }?.emoji, onMore = { close { emojis = t } }) { e -> close { react(ctx, t, e, snack, scope) } }
        }) { WishCell(t.w, shown.indexOf(t).coerceAtLeast(0), move = false) }
    }
    emojis?.let { t -> EmojiSheet({ emojis = null }) { e -> react(ctx, t, e, snack, scope) } }
    states.forEach { (code, st) -> key(code) {
        st.askBought?.let { w -> AskStill(code, w, first, snack) { st.askBought = null } }
        st.reserveNow?.let { w -> FreeAgain(w, { st.reserveNow = null }) { st.toggle(w, true) } }
        st.askFor?.let { w -> HowMany(w, ResCounts.free(code, w), ResCounts.of(code, w.id)?.my ?: 1, { st.askFor = null }) { n -> st.askFor = null; st.reserveCount(w, n) } }
    } }
}

private fun react(ctx: android.content.Context, t: Theirs, e: String, snack: SnackbarHostState, scope: kotlinx.coroutines.CoroutineScope) {
    scope.launch { Reactions.set(ctx, t.code, t.w.id, e)?.let { snack.showToast(it) } }
}

/** Their face and name, what they say about themselves, and [beside] them the button (Chat). */
@Composable
private fun WhoTop(who: Them, beside: (@Composable () -> Unit)?) {
    Row(Modifier.fillMaxWidth().padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
        Face(who.photo, who.name, 60.dp)
        Title(who.name.ifBlank { tr("Someone") }, Modifier.weight(1f), size = 26f, max = 2)
        beside?.invoke()
    }
    if (who.bio.isNotBlank()) Words(who.bio, Modifier.padding(top = 10.dp), size = 15.5f)
}

/** Their wishlists as buttons, All first; just one: its name and how many wishes. */
@Composable
private fun Lists(lists: List<TheirList>, states: Map<String, FriendListState>, pick: String?, onPick: (String?) -> Unit) {
    if (lists.size > 1) Chips(listOf(tr("All")) + lists.map { it.name }, lists.indexOfFirst { it.code == pick } + 1, Modifier.padding(top = 18.dp).layoutWide(18.dp), 18.dp) { n -> onPick(lists.getOrNull(n - 1)?.code) }
    else lists.firstOrNull()?.let { l ->
        val n = states[l.code]?.remote?.wishes?.count { it.bin == 0L && it.id != ABOUT_ITEM_ID }
        Row(Modifier.padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Title(l.name, Modifier.alignByBaseline().weight(1f, fill = false), size = 20f, max = 2)
            if (n != null && n > 0) Small(wishesLabel(n), Modifier.alignByBaseline(), size = 15f)
        }
    }
}




@Composable
private fun Tools(n: Int, order: String, ordered: Boolean, hide: Boolean, onOrder: (String) -> Unit, onHide: () -> Unit) {
    if (n == 0) return
    val f = rememberFold()
    Row(Modifier.padding(top = 4.dp)) {
        OrderWord(tr(THEIR_ORDERS.first { it.first == order }.second) + if (hide) " · " + tr("Not reserved") else "", Modifier.foldsFrom(f)) { f.toggle() }
    }
    Fold(f, THEIR_ORDERS.filter { ordered || it.first != ListOrder.MINE }.map { (k, t) -> Choice(tr(t), on = k == order) { onOrder(k) } } + Choice(tr("Hide reserved wishes"), on = hide, line = true, onTap = onHide), 250.dp)
}

/** When there are no wishes to show: why, and what to do. */
@Composable
private fun Nothing(lists: List<TheirList>, states: Map<String, FriendListState>, all: List<Theirs>, shown: List<Theirs>, who: Them, query: String, pick: String?, onBack: () -> Unit, showAll: () -> Unit) {
    if (shown.isNotEmpty()) return
    val name = who.name.ifBlank { tr("your friend") }
    val now = if (pick != null) listOfNotNull(states[pick]) else states.values.toList()
    when {
        lists.isEmpty() -> Empty(Icons.bag, tr("No wishlists yet"), tr("%s hasn’t added a wishlist yet.", name))
        query.isNotBlank() -> Empty(Icons.search, tr("Nothing found for “%s”", query.trim()), tr("Check the spelling, or try another word."), button = tr("Clear the search"), onTap = showAll)
        all.isNotEmpty() && (pick == null || all.any { it.code == pick }) -> Empty(Icons.gift, tr("Everything here is reserved"), tr("Look again later, or show the reserved wishes too."), button = tr("Show all wishes"), onTap = showAll)
        now.any { it.state == "loading" } -> Box(Modifier.fillMaxWidth().padding(top = 90.dp), contentAlignment = Alignment.Center) { Spinner(30.dp) }
        now.all { it.state == "gone" } -> Empty(Icons.link, tr("This wishlist is no longer shared"), tr("Ask %s for a new link if you’d like to see it again.", name), button = tr("Back"), onTap = onBack)
        now.any { it.state == "offline" } -> Empty(Icons.offline, tr("Couldn’t load these wishes"), tr("Check your connection and try again."), button = tr("Try again")) { now.forEach { it.tick++ } }
        else -> Empty(Icons.gift, tr("No wishes yet"), tr("%s hasn’t added anything to this wishlist.", name))
    }
}

/** A tapped notification, chat or reserved gift: that wish, in sight; "free again" offers to reserve it. */
@Composable
private fun Focus(shown: List<Theirs>, all: List<Theirs>, states: Map<String, FriendListState>, grid: androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState, showAll: () -> Unit, snack: SnackbarHostState) {
    val places = LocalPlaces.current
    val ask = places.askFocus
    LaunchedEffect(ask, states.values.map { it.state }, all.size) {
        val (code, id, reserve) = ask ?: return@LaunchedEffect
        val st = states[code] ?: return@LaunchedEffect
        if (st.remote == null) return@LaunchedEffect
        places.askFocus = null
        val w = st.remote?.wishes?.firstOrNull { it.id == id && it.bin == 0L }
        if (w == null) { snack.showToast(tr("This wish is no longer on the wishlist")); return@LaunchedEffect }
        WishFocus.target = id
        if (reserve && st.res[id] == null && !w.got) st.reserveNow = w
    }
    LaunchedEffect(WishFocus.target, shown.map { it.w.id }) {
        val t = WishFocus.target ?: return@LaunchedEffect
        val i = shown.indexOfFirst { it.w.id == t }
        if (i < 0) { if (all.any { it.w.id == t }) showAll() else if (states.isNotEmpty() && states.values.none { it.state == "loading" }) WishFocus.target = null; return@LaunchedEffect }
        delay(150); grid.animateScrollToItem(i + 1); WishFocus.glow(t); WishFocus.target = null
    }
}
