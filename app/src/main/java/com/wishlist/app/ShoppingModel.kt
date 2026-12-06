package com.wishlist.app

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * The Shopping list's state holder (ShoppingList.kt for the rules, ShoppingScreen.kt draws): the ticks, the order
 * under way ("Next (2 of 3)") and "Mark as bought" for several wishes at once. [listId]: one list (from its ⋮), or
 * null for all your lists (the side menu).
 */
@Stable
internal class ShoppingState(private val c: Context, val listId: String?) {
    /** Your wishes as the page last read them, and on which lists friends can see them. */
    var wishes by mutableStateOf<List<Wish>>(emptyList())
        private set
    private var seenByFriends: Set<Long> = emptySet()

    /** None ticked at first (owner, 6 December 2026). */
    var ticked by mutableStateOf<Set<Long>>(emptySet())
        private set

    var order by mutableStateOf<ShoppingList.Order?>(null)
        private set

    /** The wishes in "Mark as bought" now, and what is typed for each (today's price at first). */
    var marking by mutableStateOf<List<Wish>?>(null)
        private set
    val typed = mutableStateMapOf<Long, String>()

    /** The piggy bank after buying for less, as for one wish (Piggy.kt). */
    var piggy by mutableStateOf<ReceivedFlow.Piggy?>(null)
        private set

    val name: String? get() = listId?.let { Repo.mineName(it) }

    val shops: List<ShoppingList.Shop> get() = ShoppingList.group(wishes)

    /** Reads your lists again (on opening, and when they change). */
    fun load() {
        val lists = Repo.allMine(c).filter { listId == null || it.id == listId }
        wishes = lists.flatMap { it.wishes }
        seenByFriends = lists.filter { it.code != null }.flatMap { l -> l.wishes.filter { !it.priv }.map { it.id } }.toSet()
        val open = ShoppingList.open(wishes).map { it.id }.toSet()
        ticked = ticked intersect open
        // An order from before: only what is still open; nothing left, no order.
        order = ShoppingList.readOrder(c)?.let { o ->
            val ids = o.ids.filter { it in open }
            val left = o.ticked.filter { it in open }
            if (left.isEmpty()) null else o.copy(ids = ids, opened = o.opened.coerceAtMost(ids.size), ticked = left)
        }.also { if (it == null) ShoppingList.writeOrder(c, null) }
    }

    fun toggle(id: Long) { ticked = if (id in ticked) ticked - id else ticked + id }

    fun tickedIn(shop: ShoppingList.Shop): List<Wish> = shop.wishes.filter { it.id in ticked }

    /**
     * "Order at …": opens the first ticked product and remembers the rest. Returns a message to show when it can't
     * (offline, nothing opens links); without any link it goes straight to "Mark as bought".
     */
    fun startOrder(shop: ShoppingList.Shop): String? {
        val t = tickedIn(shop)
        if (t.isEmpty()) return null
        val links = ShoppingList.links(t)
        if (links.isEmpty()) { askMark(t); return null }
        if (!online()) return tr("You’re offline. Connect and try again.")
        if (!ShoppingList.openInBrowser(c, links[0].url)) return tr("Couldn’t open the shop. Is there a browser on this phone?")
        val o = ShoppingList.Order(shop.host, links.map { it.id }, 1, t.map { it.id })
        order = o; ShoppingList.writeOrder(c, o)
        return null
    }

    /** "Next (2 of 3)": the next product. */
    fun next(): String? {
        val o = order ?: return null
        if (o.done) return null
        val w = wishes.firstOrNull { it.id == o.ids[o.opened] }
        if (w == null) { save(o.copy(opened = o.opened + 1)); return null }
        if (!online()) return tr("You’re offline. Connect and try again.")
        if (!ShoppingList.openInBrowser(c, w.url)) return tr("Couldn’t open the shop. Is there a browser on this phone?")
        save(o.copy(opened = o.opened + 1))
        return null
    }

    /** "Stop" or "Not now": the order is forgotten; the ticks stay. */
    fun stopOrder() = save(null)

    /** "Mark these 3 as bought?" → Mark as bought: the sheet with today's prices. */
    fun markOrdered() {
        val o = order ?: return
        val ws = o.ticked.mapNotNull { id -> wishes.firstOrNull { it.id == id } }.distinctBy { it.id }
        save(null)
        askMark(ws)
    }

    fun askMark(ws: List<Wish>) {
        if (ws.isEmpty()) return
        typed.clear()
        ws.forEach { typed[it.id] = paidStart(it) }
        marking = ws
    }

    fun cancelMark() { marking = null }

    /** A wish friends can see is being marked (owner: "A friend may be buying this for you."). */
    val warn: Boolean get() = marking.orEmpty().any { it.id in seenByFriends }

    /** True while every typed amount can be read (empty is fine: then the starting price, as for one wish). */
    val typedOk: Boolean get() = typed.values.all { it.isBlank() || parsePaid(it) != null }

    /**
     * Marks the wishes as bought (Bought.kt, as "Mark as bought" does for one): every copy leaves your lists, the
     * original goes to Bought & received with what you paid. Returns their ids, for Undo.
     */
    fun saveMarks(): List<Long> {
        val ws = marking ?: return emptyList()
        marking = null
        val paid = ws.associate { it.id to paidOnSave(it, typed[it.id].orEmpty()) }
        for (w in ws) Repo.receiveEverywhere(c, w.id, paid[w.id])
        ticked = ticked - ws.map { it.id }.toSet()
        piggy = piggyFor(ws, paid)
        load()
        return ws.map { it.id }
    }

    fun piggyDone() { piggy = null }

    /** Undo: back on their lists, no longer bought. */
    fun undo(ids: List<Long>) {
        for (id in ids) Repo.unreceive(c, id)
        load()
    }

    private fun save(o: ShoppingList.Order?) { order = o; ShoppingList.writeOrder(c, o) }

    private fun online() = pretendOnline ?: isOnline(c)

    companion object {
        /**
         * The piggy bank for several wishes: what was saved in the currency with the most saved, all those wishes
         * together (a picture of the first). Null when nothing was saved.
         */
        fun piggyFor(ws: List<Wish>, paid: Map<Long, Double>): ReceivedFlow.Piggy? {
            val saved = ws.filter { it.savedFor(paid[it.id]) > 0.0 }
            val (cur, group) = saved.groupBy { it.currency }.maxByOrNull { (_, l) -> l.sumOf { it.savedFor(paid[it.id]) } } ?: return null
            val p = group.sumOf { paid[it.id] ?: 0.0 }
            val s = Math.round(group.sumOf { it.savedFor(paid[it.id]) } * 100) / 100.0
            // The piggy's starting price is the wish's (startPrice): all of them together.
            val w = group[0].copy(price = p + s, oldPrice = null, currency = cur)
            return ReceivedFlow.Piggy(w, p, s)
        }
    }
}
