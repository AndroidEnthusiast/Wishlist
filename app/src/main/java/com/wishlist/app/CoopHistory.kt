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
}
