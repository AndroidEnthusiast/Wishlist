package com.wishlist.app

/**
 * When a price check may believe a wish is sold out, or back (owner, 30 November 2026 and 6 December 2026;
 * `docs/decisions/five-features.md` part 2). The same care as prices ([PriceWatch]):
 *
 * 1. **Only the shop's own product data** says it ([Meta.soldOut]: the whole product, never one size or colour, never
 *    words on the page). Unsure changes nothing.
 * 2. **Twice.** A reading that differs from the wish only counts when a second reading agrees: later in the same check,
 *    or at the next one (own lists keep the waiting reading in [PriceWatchRow.stockCand]; Co-op lists read twice in
 *    one check, like their prices).
 * 3. **Selling out is quiet** (owner: no notification); coming back is told as "Back in stock", **at most once a week**
 *    per wish ([tellBack]), and only with the switch on (App settings > Notifications, "Back in stock").
 * 4. **While sold out, price drops and price alerts are not told** ([PriceCheck], [SharedPrices]); the price still
 *    updates, and "Back in stock" says it.
 *
 * Plain logic, checked by StockWatchTest.
 */
object StockWatch {
    enum class Verdict {
        /** Nothing changes on the wish. */
        NOTHING,
        /** The reading differs and nothing agreed with it yet: read again (now or at the next check). */
        AGAIN,
        /** Two readings agree: the whole product is sold out (quiet). */
        SOLD_OUT,
        /** Two readings agree: it can be bought again. */
        BACK
    }

    /** What to do, and the reading that waits for a second one (null: none). */
    data class Judged(val verdict: Verdict, val cand: Boolean?)

    /** At most one "Back in stock" per wish in this time (owner, 6 December 2026). */
    const val BACK_EVERY = 7L * 24 * 60 * 60 * 1000

    /**
     * [soldNow]: the wish is marked sold out. [cand]: a reading waiting for a second one (true = sold out). [read]: what
     * the shop's data says now (null = unsure).
     */
    fun judge(soldNow: Boolean, cand: Boolean?, read: Boolean?): Judged = when {
        // Unsure: nothing changes, a waiting reading keeps waiting.
        read == null -> Judged(Verdict.NOTHING, cand)
        // What the wish already shows: all is well, nothing waits.
        read == soldNow -> Judged(Verdict.NOTHING, null)
        // The first reading of a change waits for a second that agrees.
        cand != read -> Judged(Verdict.AGAIN, read)
        read -> Judged(Verdict.SOLD_OUT, null)
        else -> Judged(Verdict.BACK, null)
    }

    /** "Back in stock" may be told: never before, or the last time was a week or more ago. */
    fun tellBack(lastAt: Long, now: Long): Boolean = lastAt == 0L || now - lastAt >= BACK_EVERY

    /** The stock notes as kept in [PriceWatchRow.stockCand]. */
    fun candOf(v: Int?): Boolean? = v?.let { it == 1 }
    fun candTo(b: Boolean?): Int? = b?.let { if (it) 1 else 0 }
}
