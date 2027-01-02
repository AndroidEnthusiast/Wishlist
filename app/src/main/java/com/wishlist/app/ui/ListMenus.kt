package com.wishlist.app.ui

import android.content.Context
import com.wishlist.app.DeleteFlow
import com.wishlist.app.ListModel
import com.wishlist.app.ListOrder
import com.wishlist.app.MoveFlow
import com.wishlist.app.Wish
import com.wishlist.app.catLabel
import com.wishlist.app.tr

/* The words of the wishlist's menus: one place, so every screen says and draws the same thing the same way. */

/** The orders a wishlist can have, as they are saved and as they are called. */
internal val ORDERS = listOf("new" to "Newest first", "low" to "Lowest price", "high" to "Highest price", "drop" to "Biggest price drop", ListOrder.MINE to "My own order")

/** The order that shows: "most wanted first" is gone, so it reads as newest first. */
internal fun orderOf(saved: String) = if (ORDERS.any { it.first == saved }) saved else "new"

internal fun orderChoices(now: String, set: (String) -> Unit, change: () -> Unit): List<Choice> =
    ORDERS.map { (k, n) -> Choice(tr(n), on = k == now) { set(k) } } + Choice(tr("Change the order"), Icons.order, line = true, onTap = change)

internal fun categoryChoices(now: String, cats: List<String>, set: (String) -> Unit): List<Choice> =
    (listOf("All") + cats).map { c -> Choice(if (c == "All") tr("All") else catLabel(c), on = c == now) { set(c) } }

/** Holding a wish on your own wishlist, or (not [own]) on one you make together. */
internal fun holdChoices(ctx: Context, w: Wish, own: Boolean, m: ListModel, share: (Wish) -> Unit, got: () -> Unit): List<Choice> = listOfNotNull(
    Choice(tr("Select"), Icons.select) { m.startSelecting(); m.picked = setOf(w.id) },
    Choice(tr("Edit"), Icons.edit) { m.editing = w },
    Choice(tr("Share"), Icons.share) { share(w) },
    Choice(tr("Move or copy"), Icons.move) { MoveFlow.ask(setOf(w.id)) },
    if (own) Choice(tr("Mark as bought or received"), Icons.received, stay = true, onTap = got) else null,
    Choice(tr("Delete"), Icons.bin, danger = true, line = true) { DeleteFlow.request(ctx, w) }
)
