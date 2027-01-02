package com.wishlist.app

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/*
 * The words and buttons of a wish's own page (design reset, part 2; owner 4 December 2026, docs/decisions/look.md):
 * the shop, the name, the price (red when it dropped, the old price crossed out), a red tag, the reactions, the details
 * that are filled in, Price history › (your own wish), and at the bottom "Open in shop" (your own wish: filled) or
 * Reserve + "Open in shop" (outlined) on a friend's or a Co-op wish. No link: your own wish has no bottom button (Edit
 * is in ⋮); a friend's or Co-op wish shows only Reserve.
 */

/**
 * The details shown, in order, only when filled in (owner, 4 December 2026): Size, How many, and Added by on a Co-op
 * list ([coop]). Not the category or the date. Note and Note for givers are gone (owner, 6 December 2026): the shop's
 * own text, "About this product", is the wish's description.
 */
fun wishPageDetails(w: Wish, coop: Boolean): List<Pair<String, String>> = buildList {
    if (w.size.isNotBlank()) add(tr("Size") to w.size.trim())
    if (w.qty > 1) add(tr("How many") to w.qty.toString())
    if (coop && w.by.isNotBlank()) add(tr("Added by") to w.by.trim())
}

/** The shop link the page opens: only http(s) (Rule: links from other people's lists). */
fun shopLink(w: Wish): String? = w.url.trim().takeIf { it.startsWith("https://", true) || it.startsWith("http://", true) }
