package com.wishlist.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/**
 * A new wishlist of your own (the New wishlist form, NewWishlist.kt): made with its name and description, its occasion,
 * the wishes copied in from your other lists, and the visibility chosen in App settings (owner, 7 November 2026;
 * default: anyone with the link). Its id.
 */
internal fun createOwnWishlist(c: Context, name: String, notes: String, picked: List<Wish>, who: Who? = null): String {
    val id = Repo.createMine(c, name, notes)
    Repo.copyInto(c, id, picked)
    // Who can see it, as chosen in the form (owner, 21 November 2026).
    ListVisibility.startShared(c, id, who)
    return id
}
