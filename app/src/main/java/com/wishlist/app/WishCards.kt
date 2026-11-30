package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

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

/** "−20%": how much cheaper than the starting price. */
fun dropText(w: Wish): String {
    val p = w.price ?: return ""
    val o = w.oldPrice ?: return ""
    return "−${Math.round((1 - p / o) * 100)}%"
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

/**
 * The Reserve button of a card (owner, 12 November 2026; since 23 November 2026 one button for every state):
 * [reserveState], or null when it is owned or not a list you reserve on.
 */
fun reserveButton(w: Wish, reserve: Reserving?): String? = if (reserve == null) null else reserveState(w, reserve.counts, reserve.state)

/**
 * "2×" (owner, 2.128), or "". "Exactly this" / "Similar is fine" is no longer shown anywhere (owner, 16 November
 * 2026: removed from the form and the cards); the saved value stays in the data, so old app versions keep working.
 */
fun wishTags(w: Wish): String = if (w.qty > 1) "${w.qty}×" else ""

/** The label for a reservation on a shared list, or null when the wish is still free. */
fun reservedLabel(r: Boolean?): String? = when (r) {
    true -> tr("Reserved by you")
    false -> tr("Reserved")
    else -> null
}
