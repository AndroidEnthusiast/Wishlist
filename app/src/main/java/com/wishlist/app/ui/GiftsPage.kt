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


/* "Reserved gifts" (owner, 2 January 2027): everything you reserved, per person, with what is still to buy. */

/** One person (or wishlist) you buy for. */
internal class GiftsFor(val name: String, val photo: String?, val face: Boolean, val gifts: List<Pair<ReservedGroup, ReservedItem>>)

internal object Gifts {
    var groups by mutableStateOf<List<ReservedGroup>?>(null)
    private var v by mutableIntStateOf(0)

    fun now(c: android.content.Context): List<ReservedGroup> { v; return groups ?: ReservedGifts.remembered(c) }
    suspend fun load(c: android.content.Context) { groups = ReservedGifts.load(c) }

    /** "I bought it", or not yet: at once on the page. */
    fun bought(c: android.content.Context, code: String, id: Long, on: Boolean) {
        if (on) Asks.setBought(c, code, id) else Asks.clearBought(c, code, id)
        groups = now(c).map { g -> if (g.code != code) g else g.copy(items = g.items.map { if (it.id == id) it.copy(bought = on) else it }) }
        v++
    }

    fun gone(c: android.content.Context, code: String, id: Long) {
        groups = now(c).map { g -> if (g.code != code) g else g.copy(items = g.items.filter { it.id != id }) }.filter { it.items.isNotEmpty() }
    }
}

/** The gifts per person: a friend's wishlists together; a wishlist you make together under its name. */
internal fun perPerson(groups: List<ReservedGroup>, friend: (String) -> Person?, photo: (String) -> String?): List<GiftsFor> =
    groups.groupBy { g -> friend(g.code)?.id ?: g.code }.values.map { gs ->
        val p = friend(gs.first().code)
        GiftsFor(p?.name?.ifBlank { null } ?: gs.first().name, p?.let { photo(it.id) }, !gs.first().gift, gs.flatMap { g -> g.items.map { g to it } }.sortedBy { it.second.bought })
    }

/** "4 still to buy · €506.63": the total only when every price is known and in one currency. */
internal fun giftsLine(items: List<ReservedItem>): String {
    val left = items.filter { !it.bought }
    if (left.isEmpty()) return tr("Everything is bought")
    val one = left.all { it.price != null } && left.map { it.cur }.distinct().size == 1
    return tr("%d still to buy", left.size) + if (one) " · " + money(left.sumOf { it.price ?: 0.0 }, left.first().cur) else ""
}

/** The row at the top of Friends, only with something reserved. */
@Composable
internal fun GiftsRow(onTap: () -> Unit) {
    val items = Gifts.now(LocalContext.current).flatMap { it.items }
    if (items.isEmpty()) return
    val left = items.filter { !it.bought }
    RowItem(tr("Reserved gifts"), sub = if (left.isEmpty()) tr("Everything is bought") else tr("%d still to buy", left.size), i = 3, lead = { RoundIcon(Icons.gift) }, end = { Few(left.map { it.image }.filter { it.isNotBlank() }) }, onTap = onTap)
}

@Composable
internal fun GiftsPage(a: AppState, snack: SnackbarHostState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    var loading by remember { mutableStateOf(Gifts.now(ctx).isEmpty()) }
    LaunchedEffect(Unit) { try { Asks.refresh() } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e }; Gifts.load(ctx); loading = false }
    val groups = Gifts.now(ctx)
    val items = groups.flatMap { it.items }
    val people = perPerson(groups, { code -> ownerOf(code) }, { id -> Friends.photos[id] ?: Groups.faces[id] })
    fun toggle(g: ReservedGroup, x: ReservedItem) {
        Gifts.bought(ctx, g.code, x.id, !x.bought)
        a.scope.launch { if (snack.showToast(if (x.bought) tr("Reserved again") else tr("Marked as bought"), tr("Undo")) == SnackbarResult.ActionPerformed) Gifts.bought(ctx, g.code, x.id, x.bought) }
    }
    Column(Modifier.fillMaxSize()) {
        Bar(onBack)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 60.dp)) {
            Title(tr("Reserved gifts"), size = 28f)
            if (items.isNotEmpty()) Small(giftsLine(items), Modifier.padding(top = 2.dp), size = 15.5f)
            Asks.waiting.forEach { q -> key(q.ask) { StillBuying(q, groups.firstOrNull { it.code == q.code }?.items?.firstOrNull { it.id == q.item }?.image, Modifier.padding(top = 16.dp)) { said -> a.scope.launch { Gifts.load(ctx); snack.showToast(said) } } } }
            if (items.isEmpty()) { if (loading) Box(Modifier.fillMaxWidth().padding(top = 90.dp), contentAlignment = Alignment.Center) { Spinner(30.dp) } else Empty(Icons.gift, tr("Nothing reserved yet"), tr("Reserve a gift on a friend’s wishlist, and it shows up here."), button = tr("Go to Friends")) { a.go(Deep.FriendsTab) } }
            var n = 0
            people.forEach { p ->
                Row(Modifier.padding(top = 24.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (p.face) Face(p.photo, p.name, 34.dp) else RoundIcon(Icons.bag, 34.dp)
                    Title(p.name, size = 18f, max = 2)
                }
                p.gifts.forEach { (g, x) -> key(g.code, x.id) { GiftRow(g, x, n++, { toggle(g, x) }, snack, a) } }
            }
        }
    }
}

/** Whose wishlist [code] is: a friend's, or someone's in one of your groups. */
internal fun ownerOf(code: String): Person? =
    Friends.state?.friends?.firstOrNull { p -> p.lists.any { it.code == code } } ?: Groups.groups.flatMap { it.members }.firstOrNull { it.list?.code == code }?.let { Person(it.id, it.name, 0) }

@Composable
private fun GiftRow(g: ReservedGroup, x: ReservedItem, i: Int, onBought: () -> Unit, snack: SnackbarHostState, a: AppState) {
    val k = ink
    val ctx = LocalContext.current
    val places = LocalPlaces.current
    val fold = rememberFold()
    val drop = x.drop
    RowItem(x.title.ifBlank { tr("Unnamed wish") }, Modifier.foldsFrom(fold), i = i, max = 2, lead = { Photo(x.image, Modifier.size(56.dp, 62.dp), 14.dp, i = i, cut = true, faded = x.bought, line = 2.dp) },
        sub = when { x.bought -> tr("Bought"); x.sold -> tr("Sold out"); drop != null -> drop; x.price != null -> money(x.price, x.cur); else -> null },
        subColor = if (drop != null && !x.bought && !x.sold) k.good else k.muted, onHold = { fold.toggle() }, label = tr("Open"),
        end = {
            Box(Modifier.size(48.dp).clip(CircleShape).tap(label = if (x.bought) tr("Not bought yet") else tr("I bought it"), role = androidx.compose.ui.semantics.Role.Checkbox, onTap = onBought)
                .semantics { contentDescription = tr("I bought it: %s", x.title); this[androidx.compose.ui.semantics.SemanticsProperties.ToggleableState] = if (x.bought) androidx.compose.ui.state.ToggleableState.On else androidx.compose.ui.state.ToggleableState.Off }, contentAlignment = Alignment.Center) { TickMark(x.bought) }
        }) {
        places.askFocus = AskFocus(g.code, x.id, false)
        if (g.gift) { WishFocus.target = x.id; a.openGroup(g.code) } else a.openListByCode(g.code)
    }
    Fold(fold, listOf(
        Choice(if (x.bought) tr("Not bought yet") else tr("I bought it"), Icons.cart, onTap = onBought),
        Choice(tr("Unreserve"), Icons.minus, line = true) {
            Gifts.gone(ctx, g.code, x.id)
            a.scope.launch {
                try {
                    Cloud.unreserve(g.code, x.id, Repo.deviceId)
                    FriendWatch.unreserved(ctx, g.code, x.id)
                    if (snack.showToast(tr("Not reserved any more"), tr("Undo")) == SnackbarResult.ActionPerformed) {
                        val ok = Cloud.reserve(g.code, x.id, Repo.deviceId)
                        if (ok && !g.gift) FriendWatch.reserved(ctx, g.code, Wish(x.id, "", x.title, "", x.image, x.price, null, x.cur, ""))
                        if (!ok) snack.showToast(tr("Someone else just reserved that one."))
                    }
                } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; snack.showToast(tr("Couldn’t do that. Check your connection.")) }
                Gifts.load(ctx)
            }
        }
    ))
}

/** "Still buying the table lamp?": someone else wants to give it too, or it was reserved a month ago. */
@Composable
internal fun StillBuying(q: AskItem, image: String?, modifier: Modifier = Modifier, done: (String) -> Unit) {
    val ctx = LocalContext.current
    val app = LocalApp.current
    var busy by remember { mutableStateOf(false) }
    fun answer(how: String) {
        busy = true
        app.scope.launch {
            try { done(if (Asks.reply(ctx, q, how)) (if (how == "yes" && !q.auto) tr("Thanks! They’ll hear you’re still buying it.") else Asks.replied(how)) else tr("This question was already answered.")) }
            catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; busy = false; done(tr("Couldn’t answer. Check your connection.")) }
        }
    }
    Note(modifier, tint = true) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            if (image != null) Photo(image, Modifier.size(52.dp, 58.dp), 13.dp, cut = true, line = 2.dp)
            Column(Modifier.weight(1f)) {
                Name(tr("Are you still buying “%s”?", q.title.ifBlank { tr("this gift") }), max = 3)
                Small((if (q.auto) tr("You reserved it a month ago.") else tr("Someone else wants to give it too.")) + " " + tr("%s to answer.", Asks.left(q.until)), Modifier.padding(top = 2.dp), color = ink.ink)
            }
        }
        Two(Modifier.padding(top = 12.dp), { m -> BigButton(tr("Yes, I am"), m, enabled = !busy) { answer("yes") } }, { m -> BigButton(tr("I bought it"), m, soft = true, enabled = !busy) { answer("bought") } })
        PlainButton(tr("No, let someone else buy it")) { if (!busy) answer("free") }
    }
}
