package com.wishlist.app

import android.content.Context
import org.json.JSONObject
import kotlin.math.abs

/**
 * Price-drop checks for shared wishlists, run by [PriceWorker] next to the check of My wishlist.
 *
 * The phones on a shared list share the work: a phone that asks a shop for a price writes the time online ("chk", with
 * the new price and old price when it changed; only those fields, so nobody's edit is undone), and the other phones
 * skip that wish until it is due again. So each shop is asked about once per check time, not once per phone. Each phone then compares the prices online with the
 * prices it saw last time (kept on the phone, "shp_<code>"), so every person on the list gets the alert once, also
 * when another phone found the drop first. A price someone typed in by hand has no old price and gives no alert.
 */
object SharedPrices {

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)
    private fun seenKey(code: String) = "shp_$code"

    /**
     * Checks every shared list (the background check), or only the one with code [only] (pulling down on the list).
     * A wish another phone checked recently is skipped: within this phone's check interval in the background, within
     * 15 minutes when pulling down. Returns how many prices dropped.
     */
    suspend fun check(c: Context, only: String? = null, force: Long? = null): Int {
        var dropped = 0
        val fresh = if (only != null) 15L * 60 * 1000 else Repo.intervalHours * 60L * 60 * 1000 * 9 / 10
        for (l in Shared.lists.toList()) {
            if (only != null && l.code != only) continue
            val r = try {
                Cloud.shGet(l.key)
            } catch (e: Exception) {
                null
            } ?: continue
            // Wishes in the bin get no price checks and no alerts.
            var wishes = r.list.wishes.filter { it.bin == 0L }
            // A different price waits for a second reading that agrees (2.178, PriceWatch rule 1).
            val again = ArrayList<Pair<Wish, Double>>()
            // Wishes in [again] whose confirmed price is in another currency: the currency they move to.
            val moves = HashMap<Long, String>()
            // Sold out or back (StockWatch): also only when a second reading agrees, in this check.
            val stockAgain = ArrayList<Pair<Wish, Boolean>>()
            for (w0 in wishes.toList()) {
                if (w0.url.isBlank()) continue
                // [force]: the wish someone just reported as wrong (owner, 13 December 2026) is read now.
                if (w0.id != force && System.currentTimeMillis() - w0.checked < fresh) continue
                // A shop that couldn't be read is not marked: another phone may have more luck.
                val r = PriceCheck.reader(c, w0.url, w0.price != null, w0.size) ?: continue
                // The shop's sizes and prices, for "Which size?" on the wish's page (owner, 7 December 2026).
                ShopSizes.note(c, w0.url, r)
                // No shop description yet (added before 2.339): saved for everyone on the list, only that field
                // (owner, 6 December 2026).
                var w = w0
                PriceWatch.aboutFor(w0, r)?.let { a ->
                    try {
                        w = w0.copy(about = a)
                        Cloud.shPut(l.key, w, listOf("info"))
                        wishes = wishes.map { if (it.id == w0.id) w else it }
                    } catch (e: Exception) {
                        // Not saved: the next check tries again. Only an error that isn't the network is worth a report.
                        w = w0
                        if (e !is java.io.IOException) Crash.report(e)
                    }
                }
                val sj = StockWatch.judge(w.sold > 0L, null, r.soldOut)
                if (sj.verdict == StockWatch.Verdict.AGAIN) stockAgain.add(w to (sj.cand == true))
                // A page without a price only answered about stock; one in another currency is not a price change (2.178).
                // A doubted price (the cross-check differs, ShopPlaces) isn't believed either: the wish's "chk" stays,
                // so after a day everyone sees "Not checked since …" (PriceTrust, owner 7 December 2026).
                if (r.noPrice || r.doubt || (otherCurrency(w, r) && !r.confirmed)) continue
                val np = r.price
                // A confirmed price in another currency (owner, 13 December 2026: a confirmed price always wins, PriceWatch
                // rule 6): only after a second confirmed reading, then quietly (no old price, so no drop is told).
                val to = currencyMove(w, r)
                if (to != null) { again.add(w to np); moves[w.id] = to; continue }
                // The first check with the better reader of 2.145 is quiet: no old price, so no alert anywhere.
                val quiet = ReaderUpgrade.quiet(c, w.id)
                if (quiet) ReaderUpgrade.done(c, w.id)
                val changed = if (quiet && w.price != null) {
                    if (np < w.price - 0.005 || np > w.price + 0.005) w.copy(price = np, oldPrice = null) else null
                } else newPrice(w, np)
                if (changed != null && w.price != null && !quiet) { again.add(w to np); continue }
                val upd = (changed ?: w).copy(checked = System.currentTimeMillis())
                try {
                    Cloud.shPut(l.key, upd, if (changed != null) listOf("price", "old", "chk") else listOf("chk"))
                    wishes = wishes.map { if (it.id == w.id) upd else it }
                } catch (e: Exception) {
                }
            }
            if (again.isNotEmpty() || stockAgain.isNotEmpty()) kotlinx.coroutines.delay(PriceCheck.againAfterMs)
            for ((w0, out) in stockAgain) {
                // The second reading must say the same; then only "sold" (and "chk") is written, so nobody's edit is undone.
                val r2 = PriceCheck.reader(c, w0.url, true, w0.size) ?: continue
                if (r2.soldOut != out) continue
                val w = wishes.firstOrNull { it.id == w0.id } ?: continue
                if ((w.sold > 0L) == out) continue
                val upd = w.copy(sold = if (out) System.currentTimeMillis() else 0L, checked = System.currentTimeMillis())
                try {
                    Cloud.shPut(l.key, upd, listOf("sold", "chk"))
                    wishes = wishes.map { if (it.id == w.id) upd else it }
                } catch (e: Exception) {
                    // Not saved: the next check reads it again. Only an error that isn't the network is worth a report.
                    if (e !is java.io.IOException) Crash.report(e)
                }
            }
            for ((w, np) in again) {
                // No second reading, or another price: nothing is believed and nothing is marked, so the next check
                // (this phone's or someone else's) looks again.
                val r2 = PriceCheck.reader(c, w.url, true, w.size) ?: continue
                if (r2.doubt || !PriceWatch.same(r2.price, np)) continue
                val to = moves[w.id]
                if (to != null && currencyMove(w, r2) != to) continue
                if (to == null && otherCurrency(w, r2)) continue
                val upd = (if (to != null) moved(w, np, to) else newPrice(w, np) ?: continue)
                    .copy(checked = System.currentTimeMillis())
                try {
                    Cloud.shPut(l.key, upd, if (to != null) listOf("price", "old", "cur", "chk") else listOf("price", "old", "chk"))
                    wishes = wishes.map { if (it.id == w.id) upd else it }
                } catch (e: Exception) {
                }
            }
            // Back in stock: every phone on the list hears it once (owner, 6 December 2026), at most once a week per wish.
            val stock = backs(readStock(c, l.code), wishes)
            val told = readTold(c, l.code).toMutableMap()
            val nowMs = System.currentTimeMillis()
            for (w in stock.first) {
                if (!StockWatch.tellBack(told[w.id] ?: 0L, nowMs) || !Show.on(c, "nt_stock")) continue
                Alerts.notifyBack(c, w, w.price ?: 0.0, "s:" + l.code)
                told[w.id] = nowMs
            }
            writeStock(c, l.code, stock.second)
            writeTold(c, l.code, told.filterKeys { k -> wishes.any { it.id == k } })
            val (alerts, seen) = drops(readSeen(c, l.code), wishes)
            dropped += alerts.size
            // "was" is the starting price, as on the card (owner, 30 November 2026); no rise notifications.
            for ((w, start) in alerts) {
                val now = w.price ?: continue
                if (!DropAlerts.any(c, w.id)) continue
                val id = l.code.hashCode() * 31 + w.id.hashCode()
                Notifications.priceChanged(c, "s:" + l.code, w, start, now)
                if (Repo.notifyDrops) Alerts.notifyDrop(c, id, w.label, start, now, w.currency, tr("Price drop on %s", r.list.name), w.id, "s:" + l.code)
            }
            writeSeen(c, l.code, seen)
            // Its price history and your price alert, on this phone (owner, 6 December 2026).
            CoopHistory.note(c, l.code, wishes)
        }
        return dropped
    }

    /**
     * The currency a confirmed reading in another currency moves the wish to (PriceWatch rule 6, owner 13 December
     * 2026), or null: the same currency, or a reading that isn't confirmed (then it is never compared as a price).
     */
    fun currencyMove(w: Wish, r: PriceWatch.Reading): String? = if (otherCurrency(w, r) && r.confirmed) r.cur else null

    /** The wish after a currency move: the confirmed price, no old price (so no drop is told across currencies). */
    fun moved(w: Wish, price: Double, cur: String): Wish = w.copy(price = price, oldPrice = null, currency = cur)

    /** True when the page named a currency itself and it isn't the wish's: never compared as a price. */
    fun otherCurrency(w: Wish, r: PriceWatch.Reading): Boolean = r.sure && w.currency.isNotBlank() && r.cur != w.currency

    /** The wish with the price a shop gave now, or null when nothing changes. */
    fun newPrice(w: Wish, np: Double): Wish? {
        val cur = w.price
        return when {
            cur == null -> w.copy(price = np)
            // The old price is the starting price: set by the first change, kept after that (PriceStart.kt).
            np < cur - 0.005 || np > cur + 0.005 -> w.copy(price = np, oldPrice = startPrice(w))
            else -> null
        }
    }

    /**
     * Which wishes got cheaper since this phone last looked and are now below their starting price (with that starting
     * price, owner 30 November 2026), and the prices to remember now. Only a change found by a price check counts (it
     * has an old price), never a price typed in by hand. A wish seen for the first time gives no alert; rises none.
     */
    fun drops(seen: Map<Long, Double>, wishes: List<Wish>): Pair<List<Pair<Wish, Double>>, Map<Long, Double>> {
        val alerts = ArrayList<Pair<Wish, Double>>()
        val next = HashMap<Long, Double>()
        for (w in wishes) {
            val p = w.price ?: continue
            next[w.id] = p
            val was = seen[w.id] ?: continue
            val old = w.oldPrice ?: continue
            // Not while it is sold out (owner, 6 December 2026): "Back in stock" says the price instead.
            if (w.sold > 0L) continue
            if (tellDrop(was, p, old)) alerts.add(w to old)
        }
        return alerts to next
    }

    /**
     * Which wishes are back in stock since this phone last looked (it saw them sold out, now they aren't), and the
     * stock to remember now. A wish seen for the first time gives nothing.
     */
    fun backs(seen: Map<Long, Boolean>, wishes: List<Wish>): Pair<List<Wish>, Map<Long, Boolean>> {
        val next = wishes.associate { it.id to (it.sold > 0L) }
        return wishes.filter { seen[it.id] == true && it.sold == 0L } to next
    }

    private fun readStock(c: Context, code: String): Map<Long, Boolean> = readMap(c, "shs_$code").mapValues { it.value != 0L }
    private fun writeStock(c: Context, code: String, m: Map<Long, Boolean>) = writeMap(c, "shs_$code", m.mapValues { if (it.value) 1L else 0L })
    /** When this phone last told "Back in stock" per wish (at most once a week). */
    private fun readTold(c: Context, code: String): Map<Long, Long> = readMap(c, "shb_$code")
    private fun writeTold(c: Context, code: String, m: Map<Long, Long>) = writeMap(c, "shb_$code", m)

    private fun readMap(c: Context, key: String): Map<Long, Long> = try {
        val o = JSONObject(prefs(c).getString(key, null) ?: "{}")
        o.keys().asSequence().associate { it.toLong() to o.getLong(it) }
    } catch (e: Exception) {
        // A stored note that can't be read: start afresh (nothing is told twice within a check), and report it.
        Crash.report(e)
        emptyMap()
    }

    private fun writeMap(c: Context, key: String, m: Map<Long, Long>) {
        val o = JSONObject()
        m.forEach { (k, v) -> o.put(k.toString(), v) }
        prefs(c).edit().putString(key, o.toString()).apply()
    }

    private fun readSeen(c: Context, code: String): Map<Long, Double> = try {
        val o = JSONObject(prefs(c).getString(seenKey(code), null) ?: "{}")
        o.keys().asSequence().associate { it.toLong() to o.getDouble(it) }
    } catch (e: Exception) {
        emptyMap()
    }

    private fun writeSeen(c: Context, code: String, seen: Map<Long, Double>) {
        val o = JSONObject()
        seen.forEach { (k, v) -> o.put(k.toString(), v) }
        prefs(c).edit().putString(seenKey(code), o.toString()).apply()
    }
}
