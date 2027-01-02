package com.wishlist.app

import androidx.compose.runtime.Composable

/* A wish as a card (see WishCards.kt): the price line with its starting price crossed out when it is cheaper now. */

/** Why a wish's price isn't confirmed ("Not checked since 5 Dec", "Choose size"), or null (PriceTrust.kt). */
@Composable
internal fun priceDoubt(w: Wish): String? {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val sizes = androidx.compose.runtime.remember(w.url, ShopSizes.version) { ShopSizes.of(ctx, w.url) }
    return PriceTrust.doubt(w, sizes, PriceTrust.since[w.id])
}
