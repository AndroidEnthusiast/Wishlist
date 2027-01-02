package com.wishlist.app

import android.content.Context
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/*
 * The welcome on the very first start (owner, 2.95): three short steps, each with Skip.
 *  1. Your name (and a photo, optional).  2. The name of your first wishlist.  3. How friends reserve gifts.
 * The questions about notifications and background checks come after it (MainActivity).
 * Someone who already used the app (a name, wishes or more lists) never sees it.
 */
object Welcome {
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)

    fun needed(c: Context): Boolean {
        val p = prefs(c)
        if (p.getBoolean("welcomed", false)) return false
        val used = Shared.lastName.isNotBlank() || Repo.myWishes.isNotEmpty() || Repo.mineIds.size > 1 || Shared.lists.isNotEmpty()
        if (used) {
            p.edit().putBoolean("welcomed", true).apply()
            return false
        }
        return true
    }

    fun done(c: Context) = prefs(c).edit().putBoolean("welcomed", true).apply()
}
