package com.wishlist.app


/**
 * Historic low (owner, 30 November 2026, `docs/decisions/five-features.md` 1): a wish on your own list whose price is
 * the lowest since it was added. Only after 14 days of watching and with at least one higher price before, so a new
 * wish never gets it. Price history exists for your own lists only (Co-op lists have none, Rule 4).
 */
object HistoricLow {
    const val WATCH_DAYS = 14

    /** True when [price] is the lowest of [points] (seconds, price), watched [WATCH_DAYS] days, once higher. */
    fun isLow(points: List<PricePoint>, price: Double?, nowSec: Long = System.currentTimeMillis() / 1000): Boolean {
        if (price == null || price <= 0.0 || points.isEmpty()) return false
        val first = points.minOf { it.t }
        if (nowSec - first < WATCH_DAYS * 86_400L) return false
        // The last point is today's price: a list price that disagrees (typed in by hand) doesn't count.
        if (Math.abs(points.maxBy { it.t }.p - price) > 0.005) return false
        return points.any { it.p > price + 0.005 } && points.all { it.p >= price - 0.005 }
    }

    /** For a wish of yours, from its price history on this phone. */
    fun of(w: Wish): Boolean = isLow(History.of(w.id), w.price)
}
