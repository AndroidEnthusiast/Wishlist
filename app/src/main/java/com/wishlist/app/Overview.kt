package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/*
 * The top of Home (2.89, owner): your picture with your name under it, and three numbers next to it: wishlists,
 * wishes and top wishes. Each number opens a page: all your wishlists (your own, then group wishlists), all wishes of
 * your own lists, or only the top wishes (with a star to take a wish off again).
 */

/**
 * A wish opened from "All your wishes" or "Top wishes" (2.91), or a notification about it (2.161): the list scrolls to [target] and lets it glow softly
 * twice ([GlowBox]).
 */
object WishFocus {
    var target by mutableStateOf<Long?>(null)
    /** The wish that glows and a counter, so the same wish can glow again. */
    var glowing by mutableStateOf<Pair<Long, Int>?>(null)
        private set

    /**
     * A notification about one wish on your own list or a collab wishlist (a price change, a gift moved, …), tapped on
     * the Notifications page or as a push: its list opens on that wish (owner, 8 November 2026, 2.161). Friends'
     * lists load from the server first, so they open at the top; "Still buying …?" news has its own (AskNav).
     */
    fun forNote(listKey: String, wishId: Long, kind: String) {
        if (wishId <= 0L || kind.startsWith("ask")) return
        if (listKey.startsWith("m:") || listKey.startsWith("s:")) { target = wishId; openPage(wishId) }
    }

    /**
     * Once the wish has glowed into sight, its own page opens too (design reset part 2, owner 4 December 2026): a
     * notification about a wish or a chat's wish card. Asked for a short while only, so a wish that was gone never
     * opens later by surprise. "All your wishes" only glows (owner: it stays as it is).
     */
    private var page: Pair<Long, Long>? = null

    fun openPage(id: Long, now: Long = System.currentTimeMillis()) { page = id to now }

    /** True once for [id] when its page was asked for in the last 20 seconds. */
    fun takePage(id: Long, now: Long = System.currentTimeMillis()): Boolean {
        val p = page ?: return false
        if (p.first != id) return false
        page = null
        return now - p.second < 20_000L
    }

    fun glow(id: Long) { glowing = id to ((glowing?.second ?: 0) + 1) }

    /** The glow of [id] is over: the card goes back to how it was. */
    fun done(id: Long) { if (glowing?.first == id) glowing = null }
}
