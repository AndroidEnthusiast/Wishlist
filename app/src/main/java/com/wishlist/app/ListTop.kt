package com.wishlist.app


/*
 * A list's top (design reset, part 3; owner 4 December 2026, docs/decisions/design-reset.md): the bar ← … Search,
 * Share, ⋮ (List settings, Select wishes, Price changes, Shopping list), with the list's name fading into it once the big name has
 * scrolled away; Search turns the bar into a search field with the keyboard up. Under the cover photo (when chosen):
 * the big name, one grey line "5 wishes · €276.39" (tap: Price changes) and the occasion on its own grey line.
 */

/** The grey line: "5 wishes · €276.39"; only the count when no wish has a price; "No wishes yet" on an empty list. */
fun listLine(wishes: List<Wish>): String {
    val ws = wishes.filter { it.bin == 0L }
    if (ws.isEmpty()) return tr("No wishes yet")
    val count = if (ws.size == 1) tr("1 wish") else tr("%d wishes", ws.size)
    val total = totalValue(ws) ?: return count
    return "$count · $total"
}
