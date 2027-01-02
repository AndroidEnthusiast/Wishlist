package com.wishlist.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * Which notifications you get (owner, 2.101): App settings > Notifications.
 * For all your wishlists, only on this phone. Price drops keep their own setting in [Repo] (notifyDrops;
 * rise notifications were removed on 30 November 2026).
 *
 * The switches are read straight from the preferences too ([on]), because the background checks can run before the
 * app's screens have loaded them.
 */
object Show {
    /** Key, default. Everything is on by default, except nt_giver. */
    private val DEFAULTS = mapOf(
        "nt_req" to true,        // friend requests
        "nt_msg" to true,        // new messages
        "nt_react" to true,      // reactions on your wishes (2.142): one summary a day at most, in the evening
        "nt_stock" to true,      // "Back in stock" (owner, 6 December 2026): on, with its own switch
        "nt_giver" to false,     // "Price drops on gifts I reserved" (owner, 30 November 2026): off by default
    )

    private val state = HashMap<String, androidx.compose.runtime.MutableState<Boolean>>()
    private var loaded = false

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)

    fun load(c: Context) {
        if (loaded) return
        loaded = true
        val p = prefs(c)
        DEFAULTS.forEach { (k, d) -> state.getOrPut(k) { mutableStateOf(d) }.value = p.getBoolean(k, d) }
    }

    /** For screens (follows changes). Call [load] first; before that, the default. */
    operator fun get(key: String): Boolean =
        state.getOrPut(key) { mutableStateOf(DEFAULTS[key] ?: true) }.value

    fun set(c: Context, key: String, on: Boolean) {
        load(c)
        state.getOrPut(key) { mutableStateOf(on) }.value = on
        prefs(c).edit().putBoolean(key, on).apply()
    }

    /** For the background checks and alerts. */
    fun on(c: Context, key: String): Boolean = prefs(c).getBoolean(key, DEFAULTS[key] ?: true)

    /** Which notification switch covers a kind on the Notifications page (null: none, always shown). */
    fun keyFor(kind: String): String? = when (kind) {
        // Reserved gifts, "friend request accepted" and wishlist groups always show (owner, 2.126: no switches).
        "friend_req" -> "nt_req"
        "reacts" -> "nt_react"
        "stock" -> "nt_stock"
        "giver_drop" -> "nt_giver"
        else -> null
    }
}
