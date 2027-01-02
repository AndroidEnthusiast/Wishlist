package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

// A wish on a list: the three card styles (Rows, Two per row, Large), its price line and labels. Moved out of
// MainActivity.kt in 2.163.

// Split in the rebuild (owner, 19 November 2026): the cards are CompactCard.kt (Two per row), WishCard.kt (Large
// cards) and RowCard.kt (Rows), with WishCardParts.kt and WishPriceLine.kt; this file keeps what they share.
/**
 * True when the wish is cheaper now than its starting price: the price when it was added (owner, 30 November 2026;
 * `oldPrice` keeps that price, see [startPrice]). Only then a card shows the crossed-out price and "−20%"; a price at
 * or above the starting price shows plainly (no rises on cards).
 */
fun priceDropped(w: Wish): Boolean {
    val p = w.price
    val o = w.oldPrice
    return p != null && o != null && o > p + 0.005
}

internal fun host(url: String): String = try {
    java.net.URI(url).host.removePrefix("www.")
} catch (e: Exception) {
    url
}

/** Reserving a wish on a shared list. [state]: true = reserved on this phone, false = by someone else, null = still free. */
class Reserving(
    val state: Boolean?, val label: String? = null,
    // How many are reserved of a "2×" wish (null: one wanted, or not known yet).
    val counts: ResCount? = null,
    val set: (Boolean) -> Unit
)
