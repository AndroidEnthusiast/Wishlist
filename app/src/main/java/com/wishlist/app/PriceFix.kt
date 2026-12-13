package com.wishlist.app

import android.content.Context
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * "Report wrong price" also fixes it (owner, 13 December 2026: "prices should ALWAYS be correct"): right after the report
 * is sent, the reported wish gets a price check of its own, now, on whichever list holds it. That check follows the
 * usual rules (two agreeing readings, Rule 8; a confirmed price always wins, PriceWatch rule 6), so a report never
 * changes a price by itself; it only makes the check happen at once. Also the app's notes on the wish for the report,
 * so the cause can be seen (nothing personal: prices, places on the page, dates).
 */
object PriceFix {
    /** Where wish [id] lives: one of your own lists ("own"), a Co-op list, or neither (a wish being added). */
    internal sealed class Place {
        object Own : Place()
        data class Coop(val list: SharedList) : Place()
        object None : Place()
    }

    internal fun place(c: Context, id: Long): Place {
        if (id == 0L) return Place.None
        if (PriceCheck.holder(c, id) != null) return Place.Own
        val l = Shared.lists.toList().firstOrNull { id in Shared.knownIds(c, it.code) } ?: return Place.None
        return Place.Coop(l)
    }

    /**
     * Checks wish [w]'s price now. Returns what to tell when the price changed ("€139.95"), else null (the price was
     * right, the shop couldn't be read twice alike, or the wish isn't on a list).
     */
    suspend fun fix(c: Context, w: Wish): String? = try {
        when (val p = place(c, w.id)) {
            Place.Own -> {
                PriceCheck.mine(c, only = w.id)
                PriceCheck.holder(c, w.id)?.second?.let { changed(w, it) }
            }
            is Place.Coop -> {
                SharedPrices.check(c, only = p.list.code, force = w.id)
                if (Shared.current?.code == p.list.code) Shared.refresh(c)
                Cloud.shGet(p.list.key)?.list?.wishes?.firstOrNull { it.id == w.id }?.let { changed(w, it) }
            }
            Place.None -> null
        }
    } catch (e: Exception) {
        // A failed fix leaves the price as it was; the report itself was already sent.
        if (e !is java.io.IOException) Crash.report(e)
        null
    }

    /** The new price as shown, when [now] differs from [before]. */
    internal fun changed(before: Wish, now: Wish): String? {
        val p = now.price ?: return null
        val same = PriceWatch.same(before.price, p) && before.currency == now.currency
        return if (same) null else money(p, now.currency)
    }

    /** The app's notes on wish [w], one line for the report (what was believed, from where, since when it fails). */
    internal suspend fun notes(c: Context, w: Wish): String = when (val p = place(c, w.id)) {
        Place.Own -> notesLine(PriceWatch.get(c, w.id), w)
        is Place.Coop -> "Co-op list (its price is shared online), last checked " + (if (w.checked > 0L) day(w.checked) else "never")
        Place.None -> "a wish being added"
    }

    internal fun notesLine(st: PriceWatchRow?, w: Wish): String {
        if (st == null) return "own list, never checked"
        if (st.url != w.url) return "own list, notes of another link"
        return "own list, believed ${st.read ?: "nothing yet"} ${st.cur.ifEmpty { "(no currency named)" }} from ${st.src.ifEmpty { "?" }}" +
            (st.cand?.let { ", waiting for a second reading of $it" } ?: "") +
            (if (st.okAt > 0L) ", read fine " + day(st.okAt) else "") +
            (if (st.failSince > 0L) ", failing since " + day(st.failSince) else "") +
            (if (st.typed) ", typed by hand" else "") +
            (if (!PriceWatch.same(st.own, w.price)) ", the wish's price changed since (${w.price})" else "")
    }

    private fun day(ms: Long): String = SimpleDateFormat("d MMM HH:mm", Locale.UK).format(Date(ms))
}
