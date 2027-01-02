package com.wishlist.app

/* What the wish form works out from text and photos (split out of WishFormModel.kt); pure, checked by its tests. */

/**
 * A field filled twice from a page (the quick read, then the hidden browser): the second value replaces the first
 * only when nobody typed over it ([current] is still what was [shown], or empty) and the second has something.
 */
internal fun keepTyped(current: String, shown: String, found: String): String =
    if ((current == shown || current.isBlank()) && found.isNotBlank()) found else current

/** "https://…" with a dot after it: a link, not a name (the "Link or name" field). */
internal fun looksLikeLink(t: String): Boolean = Regex("^https?://\\S+\\.\\S+").containsMatchIn(t)

/**
 * The photo row's photos (owner, 16 December 2026): the wish's current photo first when it isn't one of the shop's
 * (an old photo, one from a screenshot), then the shop's own (at most 5), then the one you took or chose here
 * ([own]); each once.
 */
internal fun photoChoices(shop: List<String>, current: String, own: String): List<String> {
    val out = LinkedHashSet<String>()
    if (current.isNotBlank() && current !in shop && current != own) out.add(current)
    shop.take(5).forEach { if (it.isNotBlank()) out.add(it) }
    if (own.isNotBlank()) out.add(own)
    return out.toList()
}
