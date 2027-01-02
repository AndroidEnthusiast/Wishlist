package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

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
