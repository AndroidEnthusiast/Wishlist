package com.wishlist.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/**
 * Price drop for givers (owner, 30 November and 6 December 2026; `docs/decisions/five-features.md` part 3): a gift you
 * reserved on someone else's list (a friend's, a group member's, your gift exchange giftee's) got cheaper.
 *
 * - **The price comes from the friend's list**: their phone checks the shop; this phone only compares what the list
 *   says now with what it saw last time ("fresp_<code>"). No shop is asked here. Co-op lists keep their own alerts.
 * - **The same drops as own lists** ([tellDrop]): found by a price check (it has an old price), below the price when it
 *   was added. A price typed in by hand never counts; a gift seen for the first time gives nothing; none while sold out.
 * - **Only while it is reserved by you**, also after the occasion; the switch "Price drops on gifts I reserved"
 *   (App settings > Notifications, "nt_giver") is off by default; [tipDue] points it out once.
 * - **Gifts I reserved** shows "Now €X, was €Y" in red for a reserved gift below its starting price ([lines]), also with
 *   the switch off.
 *
 * Called by [FriendWatch.check]. Plain logic in [drops], checked by GiverDropsTest.
 */
object GiverDrops {
    /** What this phone saw of one reserved gift: its price, its starting price (null: none) and currency. */
    data class Seen(val price: Double, val old: Double?, val cur: String)

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)
    private fun key(code: String) = "fresp_$code"

    /**
     * Which reserved gifts got cheaper since this phone last looked (with their starting price), and what to remember
     * now. [reserved]: the ids reserved by this phone; [wishes]: the list as friends see it now.
     */
    fun drops(seen: Map<Long, Seen>, reserved: Set<Long>, wishes: List<Wish>): Pair<List<Pair<Wish, Double>>, Map<Long, Seen>> {
        val mine = wishes.filter { it.id in reserved && it.bin == 0L && !it.priv && !it.got }
        // The same rules as a Co-op list's drops (SharedPrices.drops): only checked prices, below the start, not sold out.
        val (alerts, _) = SharedPrices.drops(seen.mapValues { it.value.price }, mine)
        val next = mine.mapNotNull { w -> w.price?.let { w.id to Seen(it, w.oldPrice, w.currency) } }.toMap()
        return alerts to next
    }

    /** The red line on Gifts I reserved, or null: only below the starting price. */
    fun line(s: Seen): String? {
        val old = s.old ?: return null
        if (s.price >= old - 0.005) return null
        return tr("Now %1\$s, was %2\$s", money(s.price, s.cur), money(old, s.cur))
    }

    /** The lines of a list's reserved gifts (wish id to line), from what this phone saw last. */
    fun lines(c: Context, code: String): Map<Long, String> =
        read(c, code).mapNotNull { (id, s) -> line(s)?.let { id to it } }.toMap()

    /** What this phone saw last of the gifts reserved on list [code]: their prices. */
    fun seen(c: Context, code: String): Map<Long, Seen> = read(c, code)

    /** A Co-op gift's line, from the wish itself. */
    fun line(w: Wish): String? = w.price?.let { line(Seen(it, w.oldPrice, w.currency)) }

    /**
     * Compares list [code] with what this phone saw, tells each drop (with the switch on) and remembers the prices.
     * [place] is "Sam’s wishlist" or the list's name.
     */
    fun check(c: Context, code: String, place: String, reserved: Set<Long>, wishes: List<Wish>) {
        val (alerts, next) = drops(read(c, code), reserved, wishes)
        if (Show.on(c, "nt_giver")) for ((w, start) in alerts) {
            val now = w.price ?: continue
            Alerts.notifyGiverDrop(c, code, w, start, now, place)
        }
        if (next != read(c, code)) write(c, code, next)
    }

    fun forget(c: Context, code: String) = prefs(c).edit().remove(key(code)).apply()

    // ---- The tip, once (owner, 6 December 2026) ----

    /** True once: after the first reservation, while the switch is off. Asking marks it as shown. */
    @Synchronized
    fun tipDue(c: Context): Boolean {
        val p = prefs(c)
        if (p.getBoolean("giver_tip", false)) return false
        p.edit().putBoolean("giver_tip", true).apply()
        return !Show.on(c, "nt_giver")
    }

    private fun read(c: Context, code: String): Map<Long, Seen> = try {
        val o = JSONObject(prefs(c).getString(key(code), null) ?: "{}")
        o.keys().asSequence().associate { k ->
            val a = o.getJSONArray(k)
            k.toLong() to Seen(a.getDouble(0), if (a.isNull(1)) null else a.getDouble(1), a.optString(2))
        }
    } catch (e: org.json.JSONException) {
        emptyMap()
    } catch (e: NumberFormatException) {
        emptyMap()
    }

    private fun write(c: Context, code: String, m: Map<Long, Seen>) {
        val o = JSONObject()
        m.forEach { (k, s) -> o.put(k.toString(), JSONArray().put(s.price).put(s.old ?: JSONObject.NULL).put(s.cur)) }
        prefs(c).edit().putString(key(code), o.toString()).apply()
    }
}
