package com.wishlist.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

/*
 * Sizes with their own price (owner, 23 November and 7 December 2026; docs/decisions/prices.md, last section): the
 * shop's sizes and prices as the last check or the add form read them, per link, kept on this phone only, so "Which
 * size?" on a wish's page opens at once, also offline (owner's pick). Only links whose sizes don't all cost the same are
 * kept; a link that reads one price again is forgotten. No screens here (ShopSizesTest).
 */
object ShopSizes {
    /** A new pretend phone in the checks. */
    @Synchronized internal fun reset() { cache = HashMap() }

    private const val KEY = "shop_sizes"
    private const val MAX = 300

    /** Changes when something is noted, so a wish's page shows "Choose size" as soon as a check found sizes. */
    var version by mutableIntStateOf(0)
        private set

    /** What a link's shop sells: its currency and every size with its price. */
    data class Sizes(val cur: String, val sizes: List<Pair<String, Double>>) {
        /** The size the shop sells under [size] (any case), or null. */
        fun find(size: String): Pair<String, Double>? = sizes.firstOrNull { it.first.equals(size.trim(), ignoreCase = true) }

        /** The lowest price ("from €103.95"). */
        val from: Double get() = sizes.minOf { it.second }
    }

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)

    /** What [of] answered per link, read once from the phone's settings (cards ask for every wish). */
    private var cache: MutableMap<String, Sizes?> = HashMap()

    private fun all(c: Context): JSONObject = try {
        JSONObject(prefs(c).getString(KEY, null) ?: "{}")
    } catch (e: org.json.JSONException) { JSONObject() }

    /** The sizes last read for [url], or null when it has none (or they all cost the same). */
    @Synchronized fun of(c: Context, url: String): Sizes? {
        val k = url.trim()
        if (k.isEmpty()) return null
        if (!cache.containsKey(k)) cache[k] = read(c, k)
        return cache[k]
    }

    private fun read(c: Context, url: String): Sizes? {
        val o = all(c).optJSONObject(url) ?: return null
        val a = o.optJSONArray("s") ?: return null
        val list = (0 until a.length()).mapNotNull { i -> a.optJSONArray(i)?.let { it.optString(0) to it.optDouble(1) } }
            .filter { it.first.isNotEmpty() && !it.second.isNaN() && it.second > 0 }
        return if (list.size < 2) null else Sizes(o.optString("c"), list)
    }

    /** What a check read on [url]: its sizes are kept; a price without sizes forgets them. */
    @Synchronized fun note(c: Context, url: String, r: PriceWatch.Reading) = put(c, url, r.sizes, r.cur, forget = !r.noPrice)

    /** What the add form read (Meta). */
    @Synchronized fun note(c: Context, url: String, m: Meta) = put(c, url, m.sizes, m.currency, forget = m.price != null)

    private fun put(c: Context, url: String, sizes: List<Pair<String, Double>>, cur: String, forget: Boolean) {
        val key = url.trim()
        if (key.isEmpty()) return
        val o = all(c)
        if (sizes.size < 2) {
            if (!forget || !o.has(key)) return
            o.remove(key)
        } else {
            o.remove(key)
            // Past MAX links the oldest go first (a JSONObject keeps the order things were put in).
            while (o.length() >= MAX) o.remove(o.keys().next())
            o.put(key, JSONObject().put("c", cur).put("s", JSONArray(sizes.map { JSONArray().put(it.first).put(it.second) })))
        }
        prefs(c).edit().putString(KEY, o.toString()).apply()
        cache = HashMap()
        version++
    }
}
