package com.wishlist.app


/*
 * Sold out (owner, 30 November and 6 December 2026; docs/decisions/five-features.md part 2): a grey "Sold out" label
 * on the wish's picture, on every card (your lists, Co-op lists, a friend's list) and on its own page, in both styles;
 * the page also says "Sold out at shop.com" under the price. Only the price check sets it (StockWatch).
 */

/** The wish is marked sold out. */
val Wish.soldOut: Boolean get() = sold > 0L

/** The grey line under the price on a wish's page, or null when it isn't sold out. */
fun soldLine(w: Wish): String? {
    if (!w.soldOut) return null
    // Only a real web address names the shop (another person's link may be anything).
    val shop = shopLink(w)?.let { host(it) }.orEmpty()
    return if (shop.isNotBlank() && !shop.contains('/')) tr("Sold out at %s", shop) else tr("Sold out")
}
