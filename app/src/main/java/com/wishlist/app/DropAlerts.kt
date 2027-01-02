package com.wishlist.app

import android.content.Context

/**
 * "Tell me when it gets cheaper" per wish (owner, 2 January 2027; Price history): any drop (the start), only the target
 * price ([Targets]) or nothing. Kept on this phone: the ids it is off for.
 */
object DropAlerts {
    private const val KEY = "drop_off"
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)
    private fun off(c: Context) = prefs(c).getString(KEY, "").orEmpty().split(',').mapNotNull { it.toLongOrNull() }

    /** Anything at all is told about wish [id]. */
    fun on(c: Context, id: Long): Boolean = id !in off(c)

    /** Every drop is told: on, and no target price chosen. */
    fun any(c: Context, id: Long): Boolean = on(c, id) && Targets.of(id) == null

    /** Switches it on or off; off also forgets the target price. */
    fun set(c: Context, w: Wish, on: Boolean) {
        val rest = off(c) - w.id
        prefs(c).edit().putString(KEY, (if (on) rest else rest + w.id).takeLast(2000).joinToString(",")).apply()
        if (!on) Targets.set(c, w, null)
    }
}
