package com.wishlist.app

import java.net.URI

/** Longest note for friends (shown at the top of the shared list). */
const val ABOUT_MAX = 300

/** The ways to order the wishes: key to the name shown in the menu. "new" is the normal order. */
val SORT_OPTIONS: List<Pair<String, String>> = listOf(
    "new" to "Newest first",
    "star" to "Wishes you love first",
    "low" to "Price: low to high",
    "high" to "Price: high to low",
    "drop" to "Biggest price drop"
    // "Name A–Z" was removed in 2.127 (owner); a saved "az" opens as Newest first.
)

/** Short names for the sort button when a sort is active. */
fun sortShortName(mode: String): String = when (mode) {
    "star" -> "Loved first"
    ListOrder.MINE -> "My order"
    "low" -> "Price: low"
    "high" -> "Price: high"
    "drop" -> "Price drop"
    else -> "Newest"
}

/**
 * Orders [list] by [mode]. Equal wishes keep their order. Wishes without a price go last in the price orders. Owned
 * wishes always go to the bottom (owner, 2.113), so the ones still wanted come first.
 */
fun sortWishes(list: List<Wish>, mode: String): List<Wish> = sortByMode(list, mode).sortedBy { it.got }

private fun sortByMode(list: List<Wish>, mode: String): List<Wish> = when (mode) {
    "star" -> list.sortedByDescending { it.star && !it.got }
    "low" -> list.sortedWith(compareBy<Wish>({ it.price == null }, { it.price }))
    "high" -> list.sortedWith(compareBy<Wish>({ it.price == null }, { -(it.price ?: 0.0) }))
    // The biggest percentage first; wishes that didn't get cheaper after them, newest first.
    "drop" -> list.sortedWith(compareBy<Wish>({ -dropShare(it) }, { -it.id }))
    "az" -> list.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.title })
    else -> list.sortedByDescending { it.id }
}

/** How much cheaper than the starting price, 0..1 (0: not cheaper). */
internal fun dropShare(w: Wish): Double {
    val p = w.price; val o = w.oldPrice
    return if (p != null && o != null && o > p + 0.005) 1 - p / o else 0.0
}

private fun hostOfUrl(url: String): String = try {
    URI(url.trim()).host?.removePrefix("www.") ?: ""
} catch (e: Exception) {
    ""
}

/** True when every word of [query] appears in the wish's title, description, note, category or shop name. */
fun matchesQuery(w: Wish, query: String): Boolean {
    val words = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
    if (words.isEmpty()) return true
    val text = listOf(w.title, w.category, hostOfUrl(w.url)).joinToString(" ").lowercase()
    return words.all { it in text }
}
