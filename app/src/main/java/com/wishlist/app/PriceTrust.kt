package com.wishlist.app

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONObject

/*
 * A price checker that is never wrong silently (owner, 7 December 2026; docs/decisions/prices.md, last section): a
 * price the checks couldn't confirm for more than a day stays on the wish, but greyed, with "Not checked since 5 Dec";
 * a price that depends on the size, with no size chosen, says "Choose size". On cards and the wish's page.
 * Your own lists: from the price notes (PriceWatchRow.failSince / okAt), kept here after every check so cards don't
 * read the database. Co-op lists: from the wish's shared "chk" (when a phone last read its price). Friends' lists:
 * nothing (their phone checks them). Checks: PriceTrustTest.
 */
object PriceTrust {
    private const val KEY = "price_doubt"

    /** Your own wishes whose price couldn't be confirmed: wish id → since when it was last confirmed (or first failed). */
    var since by mutableStateOf<Map<Long, Long>>(emptyMap())
        private set
    private var loaded = false

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)

    fun load(c: Context) {
        if (loaded) return
        loaded = true
        since = try {
            val o = JSONObject(prefs(c).getString(KEY, null) ?: "{}")
            o.keys().asSequence().mapNotNull { k -> k.toLongOrNull()?.let { it to o.optLong(k) } }.toMap()
        } catch (e: org.json.JSONException) { emptyMap() }
    }

    /** A new pretend phone in the checks. */
    internal fun reset() { loaded = false; since = emptyMap() }

    /** After a check: the wishes whose notes say reading has failed for more than a day ([rows]: the notes). */
    fun update(c: Context, rows: List<PriceWatchRow>, now: Long = System.currentTimeMillis()) {
        load(c)
        val m = rows.filter { doubtful(it, now) }.associate { it.wishId to (if (it.okAt > 0L) it.okAt else it.failSince) }
        if (m == since) return
        since = m
        prefs(c).edit().putString(KEY, JSONObject(m.mapKeys { it.key.toString() }).toString()).apply()
    }

    /** True when the notes say this price hasn't been read for more than a day. */
    internal fun doubtful(r: PriceWatchRow, now: Long): Boolean =
        r.failSince != 0L && now - r.failSince >= PriceWatch.FAIL_SHOWS_AFTER

    /**
     * What to say under a wish's price, or null when it is confirmed (or nothing is known). [sizes]: what the shop
     * sells per size (ShopSizes), [mine]: since when your own wish's price is unconfirmed (from [since]).
     */
    fun doubt(w: Wish, sizes: ShopSizes.Sizes?, mine: Long?, now: Long = System.currentTimeMillis()): String? {
        if (w.url.isBlank() || w.price == null) return null
        if (sizes != null && (w.size.isBlank() || sizes.find(w.size) == null)) return tr("Choose size")
        if (mine != null) return tr("Not checked since %s", day(mine))
        // A Co-op wish: no phone on the list has read its price for more than a day.
        if (w.checked > 0L && now - w.checked >= PriceWatch.FAIL_SHOWS_AFTER) return tr("Not checked since %s", day(w.checked))
        return null
    }

    // "4 Dec" never breaks in two on a narrow card.
    private fun day(ms: Long): String = java.text.SimpleDateFormat("d MMM", java.util.Locale.UK).format(java.util.Date(ms)).replace(" ", "\u00a0")
}
