package com.wishlist.app

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * When a price check may believe what it read (2.178; owner, 10 November 2026: "I'm not confident it'll show the
 * correct price of the item I saved every time").
 *
 * Before, a wish took any price the moment one check read it, and told you. One odd reading (a half-loaded page, another
 * size shown first, the shop's page in another currency, a "not found" page with suggestions) became a wrong price plus
 * a false notification, and a price you had corrected by hand was overwritten at the next check. The rules now:
 *
 * 1. **Twice.** A reading that differs from the last believed one only counts when a second reading agrees: later in
 *    the same check, or else at the next check ([PriceWatchRow.cand] waits). So a real price drop is told without delay.
 * 2. **The first look is quiet.** The first check of a new wish, a new link or a price you changed by hand compares the
 *    shop's page with the wish and corrects it quietly (no notification, no crossed-out old price). After that only a
 *    change at the shop counts. Since 9 December 2026 the shop's price always wins (owner: a polo stayed at €99.95
 *    while the shop said €159.95, because the app took its price for a typed one): a typed price is corrected too.
 * 3. **Same currency only.** A page that names another currency than last time is not a price change (see
 *    [Meta.currencySure]); it counts as "couldn't be read".
 * 4. **It shows.** When each wish was last read, and since when reading fails, is kept for the price page.
 * 5. **Same place on the page** (owner, 23 November 2026, after bol.com read the price of another size twice and told
 *    "−20%" while the price went up): the place a price was read from is remembered ([Reading.src], [PriceWatchRow.src]).
 *    A reading from another place only counts when it agrees with the believed price (then that place is learnt);
 *    otherwise it is "couldn't be read", never a change. Since 7 December 2026 the shop's own data ([OWN_DATA]) may
 *    correct a price learnt from the page's words, quietly, after two readings. Since 9 December 2026 a place that gave
 *    no believable price for a day (the shop changed its page) is replaced by the price by the product's name or the
 *    shop's data ([rank] 2 or more), quietly, after two readings. Notes from before this rule have no place: their first
 *    different price is taken quietly (the old notes may hold exactly such a wrong reading).
 *
 * 6. **A confirmed price always wins** (owner, 13 December 2026, after two Zalando polos kept €54.99 and €70 while
 *    the shop's data and the page both said €139.95 and €83.95): a [Reading.confirmed] reading overrides the learnt
 *    place (rule 5) and a currency learnt before (rule 3), after two agreeing readings in the same check (Rule 8). A
 *    correction of a place or currency is quiet; a change in another currency is never told as a drop.
 *
 * The rules are plain logic ([judge], checked by PriceWatchTest); the notes per wish live in the database
 * ([PriceWatchRow], only on this phone). Collab wishlists share their prices online, so they only use rule 1 and 3
 * ([SharedPrices]).
 */
object PriceWatch {
    /**
     * What a shop's page said now. [sure]: the page named the currency itself. [soldOut]: what the shop's own product
     * data says about stock (null = unsure, [StockWatch]). [noPrice]: the page had no price, only a stock answer (a
     * sold-out product often shows none): its [price] means nothing and the price rules leave it alone. [about]: what
     * the shop says about the product, for a wish that has none yet (owner, 6 December 2026).
     */
    data class Reading(
        val price: Double, val cur: String, val sure: Boolean, val src: String = "",
        val soldOut: Boolean? = null, val noPrice: Boolean = false, val about: String = "",
        /** The shop's sizes with their own price (Meta.sizes) and the one size the link names (Meta.size). */
        val sizes: List<Pair<String, Double>> = emptyList(), val linkSize: String = "",
        /** The price can't be believed (ShopPlaces.doubtful: the cross-check differs): it never changes a wish. */
        val doubt: Boolean = false,
        /**
         * Confirmed (owner, 13 December 2026: "prices should ALWAYS be correct"): read from the shop's own data and the
         * price printed right after the product's name agrees. It wins over everything learnt before ([judge]).
         */
        val confirmed: Boolean = false
    )

    enum class Verdict {
        /** Nothing changes on the wish. */
        NOTHING,
        /** The reading differs and nothing agreed with it yet: read the page once more. */
        AGAIN,
        /** The first look: the wish takes the price (and currency) quietly. */
        QUIET,
        /** The shop's price changed: the wish takes it, keeps the old price next to it, and you are told. */
        CHANGED,
        /** The page named another currency than before: treat it as not read. */
        UNREADABLE
    }

    /** What to do, the notes to keep, and for [Verdict.QUIET] and [Verdict.CHANGED] the wish's new price and currency. */
    data class Judged(val verdict: Verdict, val row: PriceWatchRow, val price: Double? = null, val currency: String = "")

    /** The shop's description for a wish that has none yet; never over one it already has. Null: nothing to change. */
    fun aboutFor(w: Wish, r: Reading): String? = if (w.about.isBlank() && r.about.isNotBlank()) r.about else null

    /** Places that are the shop's own product data (Meta.src): they win over a price found in the page's words. */
    val OWN_DATA = setOf("data", "tags", "amazon", "micro")

    /** How far a place on the page is trusted: the shop's own data, then the price by the product's name, then the rest. */
    internal fun rank(src: String): Int = when (src) { in OWN_DATA -> 3; "name" -> 2; else -> 1 }

    /** A reading the shop confirms twice on one page (rule 6): its own data, and the same price right after the name. */
    fun confirmed(m: Meta, doubt: Boolean = false): Boolean =
        !doubt && !m.blocked && m.price != null && m.src in OWN_DATA && m.check == "ok"

    /** Two prices are the same price (also both empty). */
    fun same(a: Double?, b: Double?): Boolean = if (a == null || b == null) a == b else abs(a - b) <= 0.005

    /**
     * The rules above for one wish. [st]: the notes kept for it (null: never checked). Pure: nothing is read or
     * written here.
     */
    fun judge(w: Wish, st: PriceWatchRow?, r: Reading, now: Long): Judged {
        // A new wish, another link, or a price changed by hand since the last look: start again from the wish.
        val fresh = st == null || st.url != w.url || !same(st.own, w.price)
        val base = if (!fresh) st!! else PriceWatchRow(
            wishId = w.id, url = w.url, read = null, cur = "", own = w.price,
            // Typed: the form said so and nothing changed since, or the price differs from what the check left there.
            typed = st != null && st.url == w.url && w.price != null && (if (same(st.own, w.price)) st.typed else true),
            cand = null, okAt = 0L, failSince = 0L
        )
        // Never wrong silently (owner, 7 December 2026): a doubted reading is "couldn't be read", marked after a day.
        if (r.doubt) return Judged(Verdict.UNREADABLE, base)
        val seen = base.copy(okAt = now, failSince = 0L)
        val readCur = if (r.sure) r.cur else ""

        if (base.read == null) {
            // The first look. The wish already shows what the shop shows: done.
            val curFits = !r.sure || w.currency.isBlank() || w.currency == r.cur
            if (w.price != null && same(w.price, r.price) && curFits)
                return Judged(Verdict.NOTHING, seen.copy(read = r.price, cur = readCur, cand = null, src = r.src))
            // Otherwise two readings have to agree before anything is believed. The shop's price always wins, also over
            // a price typed by hand (owner, 9 December 2026).
            if (!same(base.cand, r.price)) return Judged(Verdict.AGAIN, seen.copy(cand = r.price))
            return Judged(
                Verdict.QUIET, seen.copy(read = r.price, cur = readCur, own = r.price, typed = false, cand = null, src = r.src),
                r.price, if (r.sure) r.cur else w.currency
            )
        }

        // Later looks: only a change of the shop's own reading counts, and only in the same currency. A confirmed
        // reading in another currency replaces the one learnt before (rule 6), quietly.
        val otherCur = r.sure && base.cur.isNotEmpty() && r.cur != base.cur
        if (otherCur && !r.confirmed) return Judged(Verdict.UNREADABLE, base)
        val keepCur = if (otherCur) r.cur else base.cur.ifEmpty { readCur }
        // The wish's currency after a change: the confirmed page's when it named one, else the wish's own.
        val wishCur = if (r.confirmed && r.sure) r.cur else w.currency
        val curMoves = r.confirmed && r.sure && w.currency.isNotBlank() && r.cur != w.currency
        // The same price: all is well, and the place it was read from is (re)learnt. A wish that shows another price
        // (typed by hand before 9 December 2026, or changed outside the price check) takes the shop's, quietly.
        if (same(base.read, r.price) && !otherCur) {
            val calm = seen.copy(cur = keepCur, cand = null, src = r.src.ifEmpty { base.src })
            if ((w.price != null && !same(w.price, r.price)) || curMoves)
                return Judged(Verdict.QUIET, calm.copy(own = r.price, typed = false), r.price, wishCur)
            return Judged(Verdict.NOTHING, calm)
        }
        // Rule 5: a different price from another place on the page is not this product's price change. Except (owner,
        // 7 December 2026: a Zalando jacket stayed at another product's €39.99 after a pull down) when the new place is
        // the shop's own product data and the learnt one only the page's words: the first reading was the wrong one.
        // Since 8 December 2026 the price by the product's name ("name") also corrects one from the page's words.
        // Since 9 December 2026 (owner: "the shop's price always wins") also when the learnt place gave no believable
        // price for a day: the shop changed its page, so the price by the name or the shop's data takes over.
        val stuck = base.failSince != 0L && now - base.failSince >= FAIL_SHOWS_AFTER && rank(r.src) >= 2
        // A confirmed reading (rule 6) is always better than what was learnt.
        val better = rank(r.src) > rank(base.src) || stuck || r.confirmed
        if (base.src.isNotEmpty() && r.src.isNotEmpty() && r.src != base.src && !better) return Judged(Verdict.UNREADABLE, base)
        // A stuck place stays marked until the new place is confirmed (its second reading needs the day to count).
        if (!same(base.cand, r.price))
            return Judged(Verdict.AGAIN, seen.copy(cur = keepCur, cand = r.price, failSince = if (stuck) base.failSince else 0L))
        val next = seen.copy(read = r.price, cur = keepCur, own = r.price, typed = false, cand = null, src = r.src)
        // Notes from before rule 5 don't know their place, and may hold a wrong reading: taken quietly, no alert. The
        // same for a wrong reading from the page's words that the shop's data now corrects.
        // A confirmed reading that corrects another place or currency is quiet too (rule 6).
        if ((base.src.isEmpty() || (better && base.src != r.src) || otherCur || curMoves) && r.src.isNotEmpty() &&
            (!same(w.price, r.price) || curMoves))
            return Judged(Verdict.QUIET, next, r.price, wishCur)
        // The wish already shows the new price (it was typed in): nothing to tell.
        if (same(w.price, r.price)) return Judged(Verdict.NOTHING, next)
        return Judged(Verdict.CHANGED, next, r.price, w.currency)
    }

    /** The notes after a check that couldn't read the page (blocked, offline, no price on it). */
    fun failed(w: Wish, st: PriceWatchRow?, now: Long): PriceWatchRow {
        val base = if (st != null && st.url == w.url) st
        else PriceWatchRow(w.id, w.url, null, "", w.price, false, null, 0L, 0L)
        return if (base.failSince != 0L) base else base.copy(failSince = now)
    }

    /** Reads the price a shop shows now, or null when the page couldn't be read or has no price. */
    suspend fun read(c: Context, url: String, browser: Boolean, size: String = ""): Reading? {
        val m = fetchMeta(url, c, browser, size = size)
        if (m == null || m.blocked) { ShopHealth.note(c, url, if (m == null) ShopHealth.FAIL else ShopHealth.BLOCKED); return null }
        val p = m.price
        val about = if (m.product) m.about else ""
        // Learn each shop and the cross-check (ShopPlaces); every reading is counted for the shop health list (ShopHealth).
        val doubt = ShopPlaces.doubtful(c, url, m)
        ShopHealth.note(c, url, if (doubt) ShopHealth.DOUBT else if (p != null && p > 0) ShopHealth.OK else ShopHealth.NONE)
        if (p != null && p > 0) return Reading(
            p, m.currency, m.currencySure, m.src, m.soldOut, about = about, sizes = m.sizes, linkSize = m.size, doubt = doubt,
            confirmed = confirmed(m, doubt)
        )
        // No price, but the shop's data says whether it can be bought, or lists its sizes with their own price (no size
        // chosen yet): only the stock and the sizes count.
        return if (m.soldOut != null || m.sizes.isNotEmpty())
            Reading(0.0, m.currency, false, "", m.soldOut, noPrice = true, about = about, sizes = m.sizes, linkSize = m.size)
        else null
    }

    // The notes in the database. A database that can't be used never stops a price check: the check then behaves as
    // if every wish is looked at for the first time (quiet), and nothing is remembered.

    suspend fun get(c: Context, id: Long): PriceWatchRow? = withContext(Dispatchers.IO) {
        try { WishlistDb.get(c).dao().watch(id) } catch (e: Throwable) { Crash.report(e); null }
    }

    suspend fun put(c: Context, row: PriceWatchRow) = withContext(Dispatchers.IO) {
        try { WishlistDb.get(c).dao().putWatch(row) } catch (e: Throwable) { Crash.report(e) }
    }

    /** Forgets the notes of wishes that are no longer on any of your lists. */
    suspend fun prune(c: Context, keep: Set<Long>) = withContext(Dispatchers.IO) {
        try {
            val dao = WishlistDb.get(c).dao()
            for (id in dao.watchIds()) if (id !in keep) dao.deleteWatch(id)
        } catch (e: Throwable) { Crash.report(e) }
    }

    /**
     * The wish form saved a price the person typed in themselves (not the one read from the page): the first check
     * leaves it alone. Called off the main thread.
     */
    suspend fun typed(c: Context, id: Long, url: String, price: Double) =
        put(c, PriceWatchRow(id, url, null, "", price, true, null, 0L, 0L))

    private val scope = kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.SupervisorJob() + Dispatchers.IO)

    /**
     * A size was chosen on the wish's page (owner, 7 December 2026: "Which size?"): its price comes from the shop's own
     * data, so the check believes it (the same place, not typed) and only a later change at the shop counts.
     */
    fun noteRead(c: Context, id: Long, url: String, price: Double, cur: String) {
        val app = c.applicationContext
        scope.launch {
            val now = System.currentTimeMillis()
            // The stock notes stay (they are about the same product).
            val row = get(app, id)?.takeIf { it.url == url }
                ?.copy(read = price, cur = cur, own = price, typed = false, cand = null, okAt = now, failSince = 0L, src = "data")
                ?: PriceWatchRow(id, url, price, cur, price, false, null, now, 0L, src = "data")
            put(app, row)
        }
    }

    /** [typed], from a screen: written in the background so saving a wish never waits for it. */
    fun noteTyped(c: Context, id: Long, url: String, price: Double) {
        val app = c.applicationContext
        scope.launch { typed(app, id, url, price) }
    }

    /**
     * The grey line on a wish's price page (owner, 10 November 2026): when the price was last checked, or since when
     * the shop can't be read. Null when there is nothing to say yet (never checked, or no link).
     */
    fun line(st: PriceWatchRow?, now: Long): String? {
        if (st == null) return null
        if (st.failSince != 0L && now - st.failSince >= FAIL_SHOWS_AFTER)
            return tr("This shop’s price couldn’t be read since %s.", day(st.failSince))
        if (st.okAt == 0L) return null
        val min = (now - st.okAt) / 60000L
        return when {
            min < 60 -> tr("Price checked less than an hour ago.")
            min < 120 -> tr("Price checked 1 hour ago.")
            min < 48 * 60 -> tr("Price checked %d hours ago.", (min / 60).toInt())
            else -> tr("Price checked %d days ago.", (min / 1440).toInt())
        }
    }

    /** One failed check says little (the shop or the connection may hiccup); a day of them is worth telling. */
    const val FAIL_SHOWS_AFTER = 24L * 60 * 60 * 1000

    private fun day(ms: Long): String =
        java.text.SimpleDateFormat("d MMMM", java.util.Locale.UK).format(java.util.Date(ms))
}
