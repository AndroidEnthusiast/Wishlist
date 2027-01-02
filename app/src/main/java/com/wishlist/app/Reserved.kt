package com.wishlist.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/*
 * "Gifts I reserved" (side menu, owner 6 November 2026): everything this phone reserved, on friends' wishlists (also
 * a group member's or a gift-exchange giftee's list) and on gift lists, grouped per list. Tapping a list opens it.
 * Just the list, no "Bought" tick, and no line about other phones or the browser (owner's choices).
 *  - Friends' lists: what this phone remembered when it reserved (FriendWatch, it also tells you when a reserved gift
 *    is taken off), checked online against the reservations that are really still yours.
 *  - Gift lists: the reservations of this phone online (wl_get_reservations), titles from the list's copy on the phone.
 * Offline it shows what the phone remembers.
 */

/** One list with your reservations on it. [gift]: a gift list (opens as one), otherwise a friend's list. */
data class ReservedGroup(val code: String, val name: String, val gift: Boolean, val items: List<ReservedItem>)

/** One reserved gift: its name and picture ("" when unknown), shown with its photo (owner, 25 November 2026). */
data class ReservedItem(val id: Long, val title: String, val image: String, val sold: Boolean = false, val drop: String? = null, val bought: Boolean = false, val price: Double? = null, val cur: String = "")

object ReservedGifts {
    /** A friend's list's reserved gifts with the pictures this phone remembers. */
    private fun items(c: android.content.Context, code: String, m: Map<Long, String>): List<ReservedItem> {
        val pics = FriendWatch.images(c, code)
        val sold = FriendWatch.soldOut(c, code)
        // Price drop for givers (2.334): "Now €X, was €Y" from the list's prices this phone saw last.
        val drops = GiverDrops.lines(c, code)
        // "I bought it" (2.335): only on this phone.
        val bought = Asks.bought(c, code)
        val prices = GiverDrops.seen(c, code)
        return m.map { (id, t) -> ReservedItem(id, t, pics[id].orEmpty(), id in sold, drops[id], id in bought, prices[id]?.price, prices[id]?.cur.orEmpty()) }
    }

    /** What the phone remembers, without asking the server. */
    fun remembered(c: android.content.Context): List<ReservedGroup> =
        FriendWatch.all(c).map { (code, m) ->
            ReservedGroup(code, FriendWatch.label(c, code).ifBlank { Repo.friends.firstOrNull { it.code == code }?.name.orEmpty() }, false, items(c, code, m))
        }

    /** Checked online: only what is still reserved by this phone. Lists that can't be reached keep what the phone remembers. */
    suspend fun load(c: android.content.Context): List<ReservedGroup> {
        val out = ArrayList<ReservedGroup>()
        for ((code, m) in FriendWatch.all(c)) {
            val mine = try {
                Cloud.fetchReservations(code, Repo.deviceId).filterValues { it }.keys
            } catch (e: Exception) {
                null
            }
            val items = items(c, code, if (mine == null) m else m.filterKeys { it in mine })
            if (items.isEmpty()) continue
            out += ReservedGroup(code, FriendWatch.label(c, code).ifBlank { Repo.friends.firstOrNull { it.code == code }?.name.orEmpty() }, false, items)
        }
        for (sl in Shared.lists) {
            val mine = try {
                Cloud.fetchReservations(sl.code, Repo.deviceId).filterValues { it }.keys
            } catch (e: Exception) {
                continue
            }
            if (mine.isEmpty()) continue
            val wishes = Shared.cachedWishes(c, sl.code).associateBy { it.id }
            // A gift no longer reserved by you loses its "Bought" (reserved again later: not bought yet).
            Asks.bought(c, sl.code).filter { it !in mine }.forEach { Asks.clearBought(c, sl.code, it) }
            val bought = Asks.bought(c, sl.code)
            val items = mine.mapNotNull { id -> wishes[id]?.takeIf { it.bin == 0L }?.let { ReservedItem(id, it.label, it.image, it.soldOut, GiverDrops.line(it), id in bought, it.price, it.currency) } }
            if (items.isNotEmpty()) out += ReservedGroup(sl.code, sl.name, true, items)
        }
        return out
    }
}

/**
 * The "Gifts I reserved" page (profile sheet): a route (Nav.kt, 2.156), ← or Back returns to where it was opened.
 * Quiet (Stage D3, owner 5 December 2026): the screen top with the big title, then per list a heading and its gifts
 * in one group ("Groups per list"), each with its photo; a tap opens the list. What the phone remembers shows at once
 * and is checked online without a spinner ("Nothing, update quietly"); grey rows only while there is nothing to show
 * yet. "Still buying …?" questions wait at the top as calm blocks. Gen Z chaos keeps its page (old/Reserved.kt).
 */
@Composable
fun ReservedScreen(onClose: () -> Unit, onOpen: (ReservedGroup) -> Unit) {
    val go = LocalGo.current
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var groups by remember { mutableStateOf(ReservedGifts.remembered(ctx)) }
    var loading by remember { mutableStateOf(true) }
    // "Still buying …?" questions about your reservations wait at the top (owner, 7 November 2026; Asks.kt).
    var asks by remember { mutableStateOf(Asks.waiting) }
    var tick by remember { mutableStateOf(0) }
    var nameGone by remember { mutableStateOf(false) }
    var barBottom by remember { mutableStateOf(0f) }
    LaunchedEffect(tick) {
        asks = try { Asks.refresh() } catch (e: Exception) { Asks.waiting }
        groups = ReservedGifts.load(ctx)
        loading = false
    }
    Scaffold(
        containerColor = cs.background,
        topBar = {
            Box(Modifier.onGloballyPositioned { barBottom = it.boundsInRoot().bottom }) {
                ScreenTop(
                    title = tr("Gifts I reserved"), titleShown = if (nameGone) 1f else 0f,
                    back = { IconButton(onClick = onClose) { Icon(AppIcons.ArrowBack, tr("Back")) } }
                )
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(Modifier.padding(horizontal = 16.dp)) {
                BigTitle(tr("Gifts I reserved"), reservedLine(groups), null, null, emptyList(), barBottom) { nameGone = it }
            }
            Spacer(Modifier.height(8.dp))
            asks.forEach { a ->
                androidx.compose.runtime.key(a.ask) {
                    AskBlock(a) { msg ->
                        android.widget.Toast.makeText(ctx, msg, android.widget.Toast.LENGTH_LONG).show()
                        asks = asks.filter { it.ask != a.ask }
                        tick++
                    }
                }
            }
            // Grey rows only the first time, while the phone remembers nothing yet (no spinner; Waiting.kt).
            if (groups.isEmpty() && asks.isEmpty() && loading) WaitingRows()
            // Every empty page says what to do next (owner, 7 November 2026).
            if (groups.isEmpty() && asks.isEmpty() && !loading) {
                EmptyState(
                    AppIcons.Gift,
                    tr("Nothing reserved yet. Open a friend’s wishlist, tap Reserve on a gift you’ll buy, and it shows here. They never see who reserved it."),
                    tr("Go to Friends"), { onClose(); go(Deep.FriendsAsLeft) },
                    // An open padlock: nothing locked yet (owner, 24 November 2026; Objects.kt).
                    art = { RestingPadlock() }
                )
            }
            groups.forEach { g ->
                GroupLabel(g.name.ifBlank { tr("A friend’s wishlist") })
                SheetGroup(g.items.map { item -> { ReservedRow(item) { onOpen(g) } } }, onPage = true)
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

/** The grey line under the title: how many gifts, and the promise that they never see who. */
fun reservedLine(groups: List<ReservedGroup>): String {
    val n = groups.sumOf { it.items.size }
    if (n == 0) return tr("They never see who reserved it.")
    return (if (n == 1) tr("1 gift") else tr("%d gifts", n)) + " · " + tr("They never see who reserved it.")
}

/**
 * One reserved gift in its list's group: its photo (owner, 25 November 2026: "people don't remember or read text"),
 * 44 dp so the line between rows starts just after it, and its name; a tap opens the list.
 */
@Composable
private fun ReservedRow(item: ReservedItem, onOpen: () -> Unit) {
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WishThumb(Wish(item.id, "", item.title, "", item.image, null, null, "", ""), 44.dp)
        Column(Modifier.padding(start = 12.dp)) {
            Text(
                item.title, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            // Sold out (owner, 6 December 2026): givers see it here, without a notification.
            // "I bought it" (owner, 6 December 2026): a small grey line, only you see it; then nothing else matters.
            if (item.bought) Text(tr("Bought"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            else if (item.sold) Text(tr("Sold out"), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            // Cheaper than when it was added (owner, 6 December 2026): in red, as a drop on the cards.
            else item.drop?.let { Text(it, style = MaterialTheme.typography.bodySmall.number(LocalLook.current), color = LocalLook.current.drop) }
        }
    }
}

// ("Price watch > Gifts I reserved" of 2.138 and its ReservedPrices were dropped, owner 7 November 2026.)
