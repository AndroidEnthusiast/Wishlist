package com.wishlist.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/*
 * "My shops" (owner, 19 December 2026; docs/decisions/shopping.md "Step 3"): the shops you saved with + in the
 * Shopping tab, plus the shops you added by their link (saved by themselves), newest first. Kept with the name and
 * address, so a shop that later leaves the shop list still shows (faded). Lives in the "wishlist" preferences, so it
 * is in the backup (Backup.kt) and comes back on a new phone. Never sent online.
 */
object MyShops {
    private const val KEY = "my_shops"

    /** Goes up on every change, so the tab redraws. */
    var version by mutableIntStateOf(0)
        private set

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)

    /** Your shops, newest first. The first time: the shops you added yourself before (Shops.added), in their order. */
    fun list(c: Context): List<Shop> {
        @Suppress("UNUSED_VARIABLE") val v = version
        val raw = prefs(c).getString(KEY, null) ?: return Shops.added(c).reversed()
        return try {
            val a = JSONArray(raw)
            (0 until a.length()).map { a.getJSONObject(it) }.map { Shop(it.optString("name"), it.optString("url")) }
                .filter { it.url.startsWith("http") && it.host.isNotEmpty() }
        } catch (e: org.json.JSONException) {
            Shops.added(c).reversed()
        }
    }

    fun has(c: Context, host: String): Boolean = host.removePrefix("www.").let { h -> list(c).any { it.host == h } }

    private fun save(c: Context, l: List<Shop>) {
        val a = JSONArray()
        l.distinctBy { it.host }.forEach { a.put(JSONObject().put("name", it.name).put("url", it.url)) }
        prefs(c).edit().putString(KEY, a.toString()).apply()
        version++
    }

    /** Saves a shop at the front (once). */
    fun add(c: Context, s: Shop) {
        if (s.host.isEmpty()) return
        save(c, listOf(s) + list(c).filter { it.host != s.host })
    }

    /** Takes a shop out. Returns where it was (for [putBack], Undo), or -1. */
    fun remove(c: Context, host: String): Int {
        val l = list(c)
        val at = l.indexOfFirst { it.host == host }
        if (at >= 0) save(c, l.filterIndexed { i, _ -> i != at })
        return at
    }

    /** Undo of [remove]: back where it was. */
    fun putBack(c: Context, s: Shop, at: Int) {
        val l = list(c).filter { it.host != s.host }.toMutableList()
        l.add(at.coerceIn(0, l.size), s)
        save(c, l)
    }
}
