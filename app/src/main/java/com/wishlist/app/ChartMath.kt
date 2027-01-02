package com.wishlist.app

import kotlin.math.abs

/** One recorded price. [t] is in seconds since 1970. A point is only stored when the price actually changed. */
data class PricePoint(val t: Long, val p: Double)

/** The most points kept per wish. Older ones are dropped, except the very first. */
const val MAX_HISTORY_POINTS = 400

/** Adds a price to a history. Same price as before: nothing is added, so the history stays tiny. */
fun appendPoint(list: List<PricePoint>, t: Long, p: Double, limit: Int = MAX_HISTORY_POINTS): List<PricePoint> {
    if (list.isNotEmpty() && abs(list.last().p - p) < 0.005) return list
    // Keep time moving forward even if the phone's clock was changed.
    val time = if (list.isEmpty()) t else maxOf(t, list.last().t)
    val next = list + PricePoint(time, p)
    return if (next.size > limit) listOf(next.first()) + next.takeLast(limit - 1) else next
}
