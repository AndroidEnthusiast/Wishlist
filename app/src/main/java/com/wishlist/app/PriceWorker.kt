package com.wishlist.app

import android.content.Context
import androidx.work.CoroutineWorker
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.launch
import androidx.work.WorkerParameters

class PriceWorker(ctx: Context, params: WorkerParameters) : CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result {
        val c = applicationContext
        Repo.load(c)
        // All price changes of this check are told together afterwards (Alerts.collectPrices, 2.122).
        Alerts.collectPrices(c) {
            PriceCheck.mine(c)
            // Shared wishlists too: new prices go online for everyone, and every person on the list gets the alert.
            try {
                SharedPrices.check(c)
            } catch (e: Exception) {
            }
        }
        Repo.setLastCheck(c, System.currentTimeMillis())
        // The recovery key's locked copy, when something changed (RecoveryKey.kt, 2.187).
        try { RecoveryKey.backup(c) } catch (e: Exception) {}
        // Make sure friends see the new prices even if the app is closed right after.
        try {
            Sync.pushNow()
        } catch (e: Exception) {
        }
        // Wait until the new prices and Notifications-page lines are in the database: with the app closed, Android may
        // stop it right after this (owner, 30 November 2026: price changes were missing from the Notifications page).
        ListStore.finishBackground()
        return Result.success()
    }
}

/** The price check of your own wishlists, used by [PriceWorker] and by pulling down on the list. */
object PriceCheck {
    /** One check at a time: the background check and a pull down must never tell the same change twice. */
    private val lock = Mutex()

    /** How long to wait before a page is read a second time (see [PriceWatch], rule 1). The checks set it to 0. */
    internal var againAfterMs = 2000L

    /** How a shop's page is read; the checks put their own pages here. */
    /** [size]: the wish's own size, whose price is read (owner, 7 December 2026: sizes with their own price). */
    internal var reader: suspend (Context, String, Boolean, String) -> PriceWatch.Reading? = { c, url, browser, size -> PriceWatch.read(c, url, browser, size) }

    /**
     * Asks every shop for its price now, for every wishlist of your own (open or not). Returns how many prices
     * dropped (each drop also sends a notification). What is believed, and when, is in [PriceWatch.judge].
     */
    suspend fun mine(c: Context, only: Long? = null): Int = lock.withLock {
        var dropped = 0
        // A check before the app was opened after the update still compares with the price when added (PriceStart.kt).
        try { Repo.startPricesOnce(c) } catch (e: Exception) { Crash.report(e) }
        // A wish copied to several of your lists is one wish (the same id, owner 2.90): read once, told once.
        val todo = LinkedHashMap<Long, String>()
        val onLists = HashSet<Long>()
        // Every wish a full check would read: the greyed prices are worked out over all of them, also for one wish.
        val linked = HashSet<Long>()
        for (listId in Repo.mineIds.toList()) {
            for (w in Repo.mine(c, listId).wishes) {
                onLists.add(w.id)
                // [only]: one wish, the one just reported as wrong (owner, 13 December 2026).
                if (!w.got && w.url.isNotBlank()) linked.add(w.id)
                if (!w.got && w.url.isNotBlank() && (only == null || w.id == only)) todo.putIfAbsent(w.id, w.url)
            }
        }
        val again = ArrayList<Long>()
        for (second in listOf(false, true)) {
            if (second) {
                if (again.isEmpty()) break
                delay(againAfterMs)
            }
            for (id in if (second) again.toList() else todo.keys.toList()) {
                val url = todo[id] ?: continue
                val before = holder(c, id)?.second ?: continue
                // Items that already have a price may use the slower hidden-browser read; priceless ones are skipped cheaply.
                val r = reader(c, url, before.price != null, before.size)
                // Re-read the wish: it may have been edited (or its list deleted) while the page was loading.
                val (listId, w) = holder(c, id) ?: continue
                if (w.url != url || w.got) continue
                // A size changed while the page was loading: this reading is another size's.
                if (w.size != before.size) continue
                val now = System.currentTimeMillis()
                // The shop's sizes and prices, for "Which size?" on the wish's page (owner, 7 December 2026).
                if (r != null) ShopSizes.note(c, url, r)
                // The link names one of the shop's sizes and the wish has none: it becomes the wish's size (owner).
                if (r != null && w.size.isBlank() && r.linkSize.isNotBlank()) change(c, id) { if (it.size.isBlank()) it.copy(size = r.linkSize) else it }
                val st = PriceWatch.get(c, id)
                if (r == null) {
                    // A second reading that fails leaves the first one waiting for the next check.
                    if (!second) PriceWatch.put(c, PriceWatch.failed(w, st, now))
                    continue
                }
                // A wish added before 2.339 has no shop description yet: the price check fills it in (owner, 6 December 2026).
                PriceWatch.aboutFor(w, r)?.let { a -> change(c, id) { if (it.about.isBlank()) it.copy(about = a) else it } }
                // Sold out or back (StockWatch), before the price: a sold-out wish's drops aren't told.
                val sameLink = st != null && st.url == w.url
                val sj = StockWatch.judge(w.sold > 0L, if (sameLink) StockWatch.candOf(st!!.stockCand) else null, r.soldOut)
                var backAt = if (sameLink) st!!.backAt else 0L
                var soldNow = w.sold > 0L
                var back = false
                when (sj.verdict) {
                    StockWatch.Verdict.SOLD_OUT -> { change(c, id) { it.copy(sold = now) }; soldNow = true }
                    StockWatch.Verdict.BACK -> { change(c, id) { it.copy(sold = 0L) }; soldNow = false; back = true }
                    StockWatch.Verdict.AGAIN -> if (!second && id !in again) again.add(id)
                    StockWatch.Verdict.NOTHING -> {}
                }
                // Every note written below keeps the stock notes.
                fun keep(row: PriceWatchRow) = row.copy(stockCand = StockWatch.candTo(sj.cand), backAt = backAt)
                if (!r.noPrice) dropped += priceStep(c, listId, w, st, r, now, second, soldNow, again, ::keep)
                else PriceWatch.put(c, keep(if (sameLink) st!! else PriceWatchRow(w.id, w.url, null, "", w.price, false, null, 0L, 0L)))
                if (back && StockWatch.tellBack(backAt, now)) {
                    // Told with the price as it is now (owner: "Back in stock at €39"), at most once a week.
                    val nowW = holder(c, id)?.second ?: w
                    if (Show.on(c, "nt_stock")) {
                        Alerts.notifyBack(c, nowW, nowW.price ?: 0.0, "m:$listId")
                        backAt = now
                        PriceWatch.get(c, id)?.let { PriceWatch.put(c, it.copy(backAt = now)) }
                    }
                }
            }
        }
        // Which prices couldn't be confirmed for more than a day: greyed on cards (owner, 7 December 2026; PriceTrust).
        PriceTrust.update(c, linked.mapNotNull { PriceWatch.get(c, it) })
        // How the checks went per shop, the earlier days sent once a day (ShopHealth, owner 7 December 2026).
        ShopHealth.send(c)
        if (only == null) PriceWatch.prune(c, onLists)
        dropped
    }

    /**
     * The price rules ([PriceWatch.judge]) for one reading of wish [w]. [soldOut]: drops and price alerts aren't told
     * while it is sold out (owner, 6 December 2026). [keep] adds the stock notes to every note written. Returns 1 when
     * a drop was told.
     */
    private suspend fun priceStep(
        c: Context, listId: String, w: Wish, st: PriceWatchRow?, r: PriceWatch.Reading, now: Long, second: Boolean,
        soldOut: Boolean, again: ArrayList<Long>, keep: (PriceWatchRow) -> PriceWatchRow
    ): Int {
        val id = w.id
        val j = PriceWatch.judge(w, st, r, now)
        when (j.verdict) {
            PriceWatch.Verdict.UNREADABLE -> PriceWatch.put(c, keep(PriceWatch.failed(w, st, now)))
            PriceWatch.Verdict.NOTHING -> PriceWatch.put(c, keep(j.row))
            PriceWatch.Verdict.AGAIN -> { PriceWatch.put(c, keep(j.row)); if (!second && id !in again) again.add(id) }
            PriceWatch.Verdict.QUIET -> {
                val np = j.price ?: return 0
                change(c, id) { it.copy(price = np, oldPrice = null, currency = j.currency.ifBlank { it.currency }) }
                PriceWatch.put(c, keep(j.row))
                // A wish that had no price starts its history (and may already be at its price alert).
                if (w.price == null) {
                    if (!soldOut) Targets.check(c, "m:$listId", w.copy(price = np))
                    History.record(c, id, np)
                } else if (j.row.src.isNotEmpty() && st != null && st.src.isEmpty() && st.read != null) {
                    // A quiet correction of notes from before "same place on the page" (owner, 23 November
                    // 2026): the history ends at the shop's real price, not at the wrong reading.
                    History.record(c, id, np)
                }
            }
            PriceWatch.Verdict.CHANGED -> {
                val np = j.price ?: return 0
                val cur = w.price
                // The old price is the starting price (owner, 30 November 2026): the price when the wish was
                // added, kept through every later change; only the first change sets it (startPrice).
                val start = startPrice(w)
                val nw = w.copy(price = np, oldPrice = start)
                change(c, id) { it.copy(price = np, oldPrice = startPrice(it)) }
                PriceWatch.put(c, keep(j.row))
                // Came down to your price alert? (see Targets.kt) Not while it is sold out (6 December 2026).
                if (!soldOut) Targets.check(c, "m:$listId", nw)
                // A changed price becomes a point in the price history.
                History.record(c, id, np)
                if (cur == null || start == null) return 0
                // Every drop that ends below the starting price is told, with "was" = the starting price and
                // its percentage, as on the card (owner, 30 November 2026). No rise notifications. Not while it is
                // sold out (owner, 6 December 2026): "Back in stock" says the price instead.
                if (tellDrop(cur, np, start) && !soldOut && DropAlerts.any(c, id)) {
                    Notifications.priceChanged(c, "m:$listId", w, start, np)
                    if (Repo.notifyDrops) Alerts.notifyDrop(c, id.toInt(), w.label, start, np, w.currency, wishId = id, listKey = "m:$listId", low = HistoricLow.isLow(History.of(id), np))
                    return 1
                }
            }
        }
        return 0
    }

    /** The first of your lists that holds wish [id], with the wish as it is now. */
    internal fun holder(c: Context, id: Long): Pair<String, Wish>? {
        for (listId in Repo.mineIds.toList()) Repo.mine(c, listId).wishes.firstOrNull { it.id == id }?.let { return listId to it }
        return null
    }

    /** Changes wish [id] on every list of yours that holds it (a copy is the same wish). */
    private fun change(c: Context, id: Long, f: (Wish) -> Wish) {
        for (listId in Repo.mineIds.toList()) {
            if (Repo.mine(c, listId).wishes.none { it.id == id }) continue
            Repo.updateMine(c, listId) { l -> l.map { if (it.id == id) f(it) else it } }
        }
    }
}

/**
 * Pulling down on a list: the price check runs here, outside the screen, so it goes on when the refresh circle has
 * gone or the screen changes. A pull while a check is still running doesn't start a second one.
 */
object PriceRefresh {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    private var running: Job? = null

    /** [shared]: the code of the shared wishlist that is open, or null for My wishlist. [done] gets the message to show. */
    fun start(c: Context, shared: String?, done: suspend (String) -> Unit): Job {
        running?.let { if (it.isActive) return it }
        val job = scope.launch {
            val msg = try {
                if (shared != null) {
                    if (!Shared.refresh(c)) tr("Couldn’t reach the server")
                    else {
                        val n = Alerts.collectPrices(c) { SharedPrices.check(c, shared) }
                        Shared.refresh(c)
                        if (n > 0) tr("Prices checked: %d cheaper", n) else tr("Prices checked")
                    }
                } else {
                    val n = Alerts.collectPrices(c) { PriceCheck.mine(c) }
                    if (n > 0) tr("Prices checked: %d cheaper", n) else tr("Prices checked")
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                tr("Couldn’t check the prices. Check your connection.")
            }
            try {
                done(msg)
            } catch (e: Exception) {
            }
        }
        running = job
        return job
    }
}
