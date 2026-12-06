package com.wishlist.app

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationCompat

// Price notifications: a drop and the summary after a check (a part of [Alerts] since the data rebuild,
// owner 19 November 2026; callers keep writing Alerts.…).

/** Price changes found during a check, told together afterwards (see [collectPrices]). */
internal object PriceAlertQueue {
    /** One price change waiting to be told (see [collectPrices]). */
    class PriceAlert(val drop: Boolean, val id: Int, val item: String, val old: Double, val now: Double, val currency: String, val heading: String, val wishId: Long = 0L, val listKey: String = "", val low: Boolean = false)
    val pending = ArrayList<PriceAlert>()
    var collecting = 0
}

/**
 * Runs a price check and tells its price changes afterwards (owner, 2.122): one change is one notification as
 * before; several drops become one "3 wishes got cheaper", listing them. No rises (owner, 30 November 2026: rise
 * notifications were removed; rises stay in each wish's price history).
 * One summary per list (owner, 27 November 2026, after a Co-op summary opened Price changes, which only shows your
 * own lists): drops on a Co-op list and on your own list are two notifications, and each opens its own list.
 */
suspend fun <T> Alerts.collectPrices(c: Context, check: suspend () -> T): T {
    synchronized(PriceAlertQueue.pending) { PriceAlertQueue.collecting++ }
    try {
        return check()
    } finally {
        val now = synchronized(PriceAlertQueue.pending) {
            PriceAlertQueue.collecting--
            if (PriceAlertQueue.collecting > 0) emptyList() else PriceAlertQueue.pending.toList().also { PriceAlertQueue.pending.clear() }
        }
        try {
            for (l in now.filter { it.drop }.groupBy { it.listKey }.values) {
                when {
                    l.size == 1 -> l[0].let { postDrop(c, it.id, it.item, it.old, it.now, it.currency, it.heading, it.wishId, it.listKey) }
                    l.size > 1 -> postSummary(c, true, l)
                }
            }
        } catch (e: Exception) {
        }
    }
}

internal fun Alerts.postSummary(c: Context, drop: Boolean, l: List<PriceAlertQueue.PriceAlert>) {
    ensureChannel(c)
    val title = if (drop) tr("%d wishes got cheaper", l.size) else tr("%d wishes got more expensive", l.size)
    val lines = l.map { a ->
        val pct = if (a.old > 0) Math.round(kotlin.math.abs(1 - a.now / a.old) * 100) else 0L
        if (a.low) tr("%1\$s: %2\$s (-%3\$d%%, historic low)", a.item, money(a.now, a.currency), pct)
        else tr("%1\$s: %2\$s (%3\$s%4\$d%%)", a.item, money(a.now, a.currency), if (drop) "-" else "+", pct)
    }
    val style = NotificationCompat.InboxStyle()
    lines.take(6).forEach { style.addLine(it) }
    if (lines.size > 6) style.setSummaryText(tr("and %d more", lines.size - 6))
    // Several changes open the Notifications page with all of them (owner, 30 November 2026; before: that list,
    // 27 November 2026). Still one notification per list ([collectPrices]), so the list's name shows on top.
    val key = l[0].listKey
    val id = summaryId(drop, key)
    val open = NotifyPace.notesIntent(c).note("price", key)
    val pi = PendingIntent.getActivity(c, id, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    val n = NotificationCompat.Builder(c, CHANNEL)
        .setSmallIcon(R.drawable.ic_stat)
        .setContentTitle(title)
        .setContentText(lines.joinToString(", "))
        .setStyle(style)
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(pi)
        .setAutoCancel(true)
    // Which list, next to the app's name at the top of the notification.
    summaryListName(c, key)?.let { n.setSubText(it) }
    NotifyPace.post(c, id, n)
}

/** The summary's notification: one per list and kind, so a second list's summary doesn't replace the first. */
internal fun summaryId(drop: Boolean, listKey: String): Int =
    if (listKey.isEmpty()) (if (drop) 7_000_001 else 7_000_002)
    else 7_100_000 + (listKey.hashCode() and 0x3FFFF) * 2 + (if (drop) 0 else 1)

/** The name of the list [listKey] ("m:<id>" one of yours, "s:<code>" a Co-op list), or null when unknown. */
private fun summaryListName(c: Context, listKey: String): String? =
    when {
        listKey.startsWith("m:") -> Repo.allMine(c).firstOrNull { it.id == listKey.removePrefix("m:") }?.name
            ?.let { if (it == "My wishlist") tr(it) else it }
        listKey.startsWith("s:") -> Shared.lists.firstOrNull { it.code == listKey.removePrefix("s:") }?.name
        else -> null
    }?.takeIf { it.isNotBlank() }

/** Title says a price dropped, the text says which item and by how much. During a check: told afterwards. */
fun Alerts.notifyDrop(c: Context, id: Int, item: String, old: Double, now: Double, currency: String, heading: String = tr("Price drop on your wishlist"), wishId: Long = 0L, listKey: String = "", low: Boolean = false) {
    // A new historic low says so (owner, 30 November 2026): "Historic low: €8.00" as the title, "historic low" in a summary.
    val h = if (low) tr("Historic low: %s", money(now, currency)) else heading
    synchronized(PriceAlertQueue.pending) { if (PriceAlertQueue.collecting > 0) { PriceAlertQueue.pending.add(PriceAlertQueue.PriceAlert(true, id, item, old, now, currency, h, wishId, listKey, low)); return } }
    postDrop(c, id, item, old, now, currency, h, wishId, listKey)
}

/**
 * Tapping one price change of your own wish opens its price page (owner, 7 November 2026); one of a shared wishlist
 * ([listKey] "s:<code>") opens that list on the wish (the review of 20 November 2026: it only opened the app).
 */
internal fun Alerts.priceIntent(c: Context, wishId: Long, listKey: String = ""): Intent {
    if (listKey.startsWith("s:") && wishId != 0L)
        return Intent(c, MainActivity::class.java).note("price", listKey, wishId).putExtra(MainActivity.OPEN_NOTE, listKey)
    // A gift you reserved on someone else's list (2.334): that list opens on it.
    if (listKey.startsWith("c:") && wishId != 0L)
        return Intent(c, MainActivity::class.java).note("giver_drop", listKey, wishId).putExtra(MainActivity.OPEN_NOTE, listKey)
    val open = Intent(c, MainActivity::class.java).note("price")
    if (wishId != 0L) open.putExtra(MainActivity.HISTORY_ID, wishId)
    return open
}

internal fun Alerts.postDrop(c: Context, id: Int, item: String, old: Double, now: Double, currency: String, heading: String, wishId: Long = 0L, listKey: String = "") {
    ensureChannel(c)
    val pct = if (old > 0) Math.round((1 - now / old) * 100) else 0L
    val text = tr("%1\$s is now %2\$s (was %3\$s, -%4\$d%%)", item, money(now, currency), money(old, currency), pct)
    val pi = PendingIntent.getActivity(
        c, id, priceIntent(c, wishId, listKey), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
    )
    val n = NotificationCompat.Builder(c, CHANNEL)
        .setSmallIcon(R.drawable.ic_stat)
        .setContentTitle(heading)
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(pi)
        .setAutoCancel(true)
    NotifyPace.post(c, id, n)
}


/**
 * "Back in stock" (owner, 30 November and 6 December 2026; [StockWatch]): one notification per wish, at most once a
 * week, only with the switch on (App settings > Notifications); a line on the Notifications page too. Tapping it opens
 * the wish like a price drop. [price] 0 = not known.
 */
fun Alerts.notifyBack(c: Context, w: Wish, price: Double, listKey: String) {
    if (!Show.on(c, "nt_stock")) return
    Notifications.add(c, "stock", listKey, w.label, w.image, w.id, amount = price, extra = w.currency)
    ensureChannel(c)
    val id = 7_300_000 + ((listKey + w.id).hashCode() and 0xFFFFF)
    val text = if (price > 0.0) tr("%1\$s is back in stock at %2\$s", w.label, money(price, w.currency)) else tr("%s is back in stock", w.label)
    val pi = PendingIntent.getActivity(c, id, priceIntent(c, w.id, listKey).note("stock", listKey, w.id), PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT)
    val n = NotificationCompat.Builder(c, CHANNEL)
        .setSmallIcon(R.drawable.ic_stat)
        .setContentTitle(tr("Back in stock"))
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setPriority(NotificationCompat.PRIORITY_HIGH)
        .setContentIntent(pi)
        .setAutoCancel(true)
    NotifyPace.post(c, id, n)
}

/**
 * Price drop for givers (owner, 30 November and 6 December 2026; [GiverDrops]): a gift this phone reserved on someone
 * else's list got cheaper. With the switch on only. A line on the Notifications page too; tapping either opens that
 * list on the gift ([listKey] "c:<code>").
 */
fun Alerts.notifyGiverDrop(c: Context, code: String, w: Wish, start: Double, now: Double, place: String) {
    val listKey = "c:$code"
    val pct = if (start > 0) (now / start - 1) * 100 else 0.0
    Notifications.add(c, "giver_drop", listKey, w.label, w.image, w.id, amount = now, extra = w.currency, pct = pct)
    val id = 7_400_000 + ((listKey + w.id).hashCode() and 0xFFFFF)
    notifyDrop(c, id, w.label, start, now, w.currency, tr("Cheaper: a gift you reserved on %s", place), w.id, listKey)
}
