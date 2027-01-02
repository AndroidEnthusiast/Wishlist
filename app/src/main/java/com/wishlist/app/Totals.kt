package com.wishlist.app

// What wishes add up to (Home's Total value, a list's cover). No screens here, so it is checked by plain JUnit
// (app/src/test/.../TotalsTest.kt).

/**
 * What all wishes with a price on a list add up to, for example "€245.50". Wishes in different currencies are added
 * up per currency ("€120.00 + $30.00"). Null when no wish has a price.
 */
fun totalValue(wishes: List<Wish>): String? {
    val sums = listSums(wishes)
    if (sums.isEmpty()) return null
    return sums.sortedByDescending { it.second }.joinToString(" + ") { (cur, sum) -> money(sum, cur) }
}

/** A list's total per currency, as its summary adds it up (every wish with a price). */
internal fun listSums(wishes: List<Wish>): List<Pair<String, Double>> = wishes.filter { it.price != null }.groupBy { it.currency }
    .map { (cur, ws) -> cur to ws.sumOf { it.price ?: 0.0 } }
