package com.wishlist.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * What you see and which notifications you get (owner, 2.101): App settings > Display and Notifications (the price badge and descriptions are always shown since 18 November 2026).
 * For all your lists, only on this phone. Price drops keep their own setting in [Repo] (notifyDrops;
 * rise notifications were removed on 30 November 2026).
 *
 * The switches are read straight from the preferences too ([on]), because the background checks can run before the
 * app's screens have loaded them.
 */
object Show {
    /** Key, default. Everything is on by default (birthdays too since 2.322, owner 4 December 2026), except nt_giver. */
    private val DEFAULTS = mapOf(
        "show_summary" to true,  // the Wishes / Total value tiles at the top of a list
        "home_summary" to true,  // Home: your photo on the left with Wishes, Wishlists and Total value (18 November 2026)
        "home_swipe" to true,    // Home: My wishlists | Shared, swipeable under the divider (18 November 2026)
        "nt_bin" to true,        // a gift you reserved was moved to the bin
        "nt_gone" to true,       // a gift you reserved was taken off a list
        "nt_req" to true,        // friend requests
        "nt_ok" to true,         // your friend request was accepted
        "nt_bday" to true,       // friends' birthdays: on since 2.322 (owner); a switch turned off before stays off
        "nt_msg" to true,        // new messages
        "nt_group" to true,      // wishlist groups (2.108): invites, "No thanks", removed from a group
        "nt_react" to true,      // reactions on your wishes (2.142): one summary a day at most, in the evening
        "nt_stock" to true,      // "Back in stock" (owner, 6 December 2026): on, with its own switch
        "nt_giver" to false,     // "Price drops on gifts I reserved" (owner, 30 November 2026): off by default
        "one_tap_delete" to false, // App settings: delete wishes without "Delete wish?" first (owner, 27 November 2026)
        "value_levels" to true,  // App settings > Display: the level on your own Total value (owner, 27 November 2026)
        "ic_ring" to true,       // App settings > Iconic: the holo ring round your photo (Iconic.kt)
        "ic_card" to true,       // App settings > Iconic: the holo share card and your lists' holo edge for friends
        "ic_glow" to true        // App settings > Iconic: your reactions glow
    )

    /**
     * App settings › Display went in the design reset's part 3 (owner, 4 December 2026: good defaults instead): these
     * are always their default now, whatever was saved before.
     */
    val FIXED = setOf("show_summary", "home_summary", "home_swipe", "value_levels")

    private val state = HashMap<String, androidx.compose.runtime.MutableState<Boolean>>()
    private var loaded = false

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)

    fun load(c: Context) {
        if (loaded) return
        loaded = true
        val p = prefs(c)
        DEFAULTS.forEach { (k, d) -> state.getOrPut(k) { mutableStateOf(d) }.value = p.getBoolean(k, d) }
    }

    /**
     * For screens (follows changes). Call [load] first; before that, the default. Gen Z chaos keeps App settings ›
     * Display (2.312, Chaos.kt), so only there the saved [FIXED] switches count.
     */
    operator fun get(key: String): Boolean =
        if (key in FIXED && !chaosApp) DEFAULTS[key] ?: true else state.getOrPut(key) { mutableStateOf(DEFAULTS[key] ?: true) }.value

    fun set(c: Context, key: String, on: Boolean) {
        load(c)
        state.getOrPut(key) { mutableStateOf(on) }.value = on
        prefs(c).edit().putBoolean(key, on).apply()
    }

    /** For the background checks and alerts. */
    fun on(c: Context, key: String): Boolean = if (key in FIXED && !chaosApp) DEFAULTS[key] ?: true else prefs(c).getBoolean(key, DEFAULTS[key] ?: true)

    /** Which notification switch covers a kind on the Notifications page (null: none, always shown). */
    fun keyFor(kind: String): String? = when (kind) {
        // Reserved gifts, "friend request accepted" and wishlist groups always show (owner, 2.126: no switches).
        "friend_req" -> "nt_req"
        "birthday" -> "nt_bday"
        "reacts" -> "nt_react"
        "stock" -> "nt_stock"
        "giver_drop" -> "nt_giver"
        else -> null
    }
}
