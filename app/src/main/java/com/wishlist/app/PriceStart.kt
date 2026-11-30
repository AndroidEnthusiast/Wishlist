package com.wishlist.app

import android.content.Context

// The starting price of a wish (owner, 30 November 2026, docs/decisions/prices.md "Since added"): the crossed-out
// price on a card and the "was" of a price drop notification are the price when the wish was added, not the price
// before the last change. It is kept in the wish's existing old price (`oldPrice`, "old"), on your own lists and Co-op
// lists alike, so no new field: a price check sets it only on the first change and never overwrites it after that.
// Typing a price by hand starts again (WishFormModel clears it).

/** The price a wish started from: its kept old price, or (no change yet) its price now. */
fun startPrice(w: Wish): Double? = w.oldPrice ?: w.price

/**
 * True when a price check's new price [now] (it was [was]) is told as a drop: it went down, and it ends below the
 * starting price [start] (owner: a drop that is still dearer than when you added it is not told). Every such drop is
 * told, a bounce back down included (owner: "notify every drop").
 */
fun tellDrop(was: Double, now: Double, start: Double): Boolean = now < was - 0.005 && now < start - 0.005

/**
 * Once, at the update (owner, 30 November 2026): wishes on your own lists get the price they were added at as their
 * starting price, the first point of their price history (kept on this phone since the wish was added). Before, the
 * old price was the price before the last change. A wish without a history keeps the old price it has. Co-op wishes
 * keep their old price as their start (owner: no history there). Lists online are updated as after any change.
 */
fun Repo.startPricesOnce(c: Context): Unit = synchronized(this) {
    val p = prefs(c)
    if (p.getBoolean("start_prices_2311", false)) return
    for (id in mineIds) if (mine(c, id).wishes.any { firstPriceStart(it) != it }) updateMine(c, id) { ws -> ws.map(::firstPriceStart) }
    p.edit().putBoolean("start_prices_2311", true).apply()
}

/** [w] with the first price of its history as its starting price (unchanged without a history or a price). */
internal fun firstPriceStart(w: Wish): Wish {
    if (w.price == null) return w
    val first = History.of(w.id).minByOrNull { it.t }?.p ?: return w
    // The same as the price now: no old price is needed (the start is the price itself).
    val start = if (kotlin.math.abs(first - w.price) < 0.005) null else first
    return if (w.oldPrice == start) w else w.copy(oldPrice = start)
}
