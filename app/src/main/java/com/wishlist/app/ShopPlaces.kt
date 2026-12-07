package com.wishlist.app

import android.content.Context
import org.json.JSONObject

/*
 * Learn each shop (owner, 7 December 2026, "never wrong silently"; docs/decisions/prices.md, last section): for every
 * shop, the place on its pages where a price was confirmed by the cross-check (Meta.check "ok": the price printed
 * right after the product's name agreed), kept on this phone. A later reading of that shop is doubted when the
 * cross-check says it differs, or when it can't cross-check and the price came from the page's words although the shop
 * normally gives it in its own data (PriceWatch.OWN_DATA). A doubted price never changes a wish and isn't filled in by
 * the add form; after a day it is marked "Not checked since …" (PriceTrust). Checks: ShopPlacesTest.
 */
object ShopPlaces {
    private const val KEY = "shop_places"
    private const val MAX = 400

    /** A new pretend phone in the checks. */
    @Synchronized internal fun reset() { cache = null }

    private var cache: JSONObject? = null

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)

    private fun all(c: Context): JSONObject = cache ?: (try {
        JSONObject(prefs(c).getString(KEY, null) ?: "{}")
    } catch (e: org.json.JSONException) { JSONObject() }).also { cache = it }

    /** The shop of a link ("zalando.nl"), or "". */
    fun hostOf(url: String): String = try {
        java.net.URI(url.trim()).host.orEmpty().lowercase().removePrefix("www.")
    } catch (e: java.net.URISyntaxException) { "" }

    /** The place this shop's prices were last confirmed at ("data", "shown", …), or "". */
    @Synchronized fun of(c: Context, url: String): String = hostOf(url).let { if (it.isEmpty()) "" else all(c).optString(it) }

    /**
     * True when the price read from [url] can't be believed (see above). Learns the place when the cross-check agreed.
     * A page without a price is never doubted (there is nothing to believe).
     */
    @Synchronized fun doubtful(c: Context, url: String, m: Meta): Boolean {
        if (m.price == null || m.blocked) return false
        if (m.check == "differs") return true
        val host = hostOf(url)
        if (host.isEmpty()) return false
        val o = all(c)
        if (m.check == "ok") {
            if (o.optString(host) != m.src && m.src.isNotEmpty()) {
                o.remove(host)
                while (o.length() >= MAX) o.remove(o.keys().next())
                o.put(host, m.src)
                prefs(c).edit().putString(KEY, o.toString()).apply()
            }
            return false
        }
        val learnt = o.optString(host)
        return learnt in PriceWatch.OWN_DATA && m.src !in PriceWatch.OWN_DATA
    }
}
