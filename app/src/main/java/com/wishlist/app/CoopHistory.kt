package com.wishlist.app

import android.content.Context

/**
 * Price history and your own price alert on Co-op wishlists (owner, 6 December 2026: "a similar pricing history as my
 * lists, to avoid patchwork"; kept on each phone, the alert just for you). Every time this phone sees a Co-op list's
 * wishes (opening or refreshing it, and the background price check), it notes each price that changed, the same way
 * your own lists do (History), and tells you when one came down to your alert (Targets). It starts from the day this
 * phone first sees the wish, so someone who joins later sees a shorter history: the owner accepted that.
 */
object CoopHistory {
    fun note(c: Context, code: String, wishes: List<Wish>) {
        for (w in wishes) {
            if (w.bin != 0L) continue
            val p = w.price ?: continue
            History.record(c, w.id, p)
            // A sold-out wish's price means nothing (as on your own lists, PriceWorker).
            if (w.sold == 0L) Targets.check(c, "s:$code", w)
        }
    }

    /**
     * Wishes [ids] of Co-op list [code] are gone from this phone (deleted for good, or the list was left or deleted):
     * their price history and your price alert go too (TODO "Known gaps", fixed 7 December 2026). Not for a wish that
     * is still on one of your own lists (a copy keeps its id) or on another Co-op list on this phone.
     */
    fun forget(c: Context, code: String, ids: Collection<Long>) {
        if (ids.isEmpty()) return
        val kept = HashSet<Long>()
        Repo.allMine(c).forEach { m -> m.wishes.forEach { kept.add(it.id) } }
        Repo.myBin.forEach { kept.add(it.id) }
        for (l in Shared.lists) {
            if (l.code == code) continue
            kept.addAll(Shared.knownIds(c, l.code))
        }
        for (id in ids) if (id !in kept) {
            History.remove(c, id)
            Targets.remove(c, id)
        }
    }
}
