package com.wishlist.app

import com.wishlist.app.ui.countNotDrawn
import com.wishlist.app.ui.notDrawn
import android.content.Context
import org.json.JSONArray
import java.time.LocalDate
import java.time.temporal.ChronoUnit

// News, messages and reminders of gift exchanges, each told once (a part of [Exchanges] since the data rebuild, owner 19 November 2026; callers keep writing Exchanges.…).

internal fun Exchanges.notify(c: Context, gx: String, title: String, text: String, kind: String, onScreen: Boolean) {
    if (!onScreen) Alerts.notifyExchange(c, gx, title, text, kind, "e:$gx")
}

/** Invites and news are told once: a notification (only in the background) and a line on the Notifications page. */
internal suspend fun Exchanges.news(c: Context, news: JSONArray, ins: List<GxInvite>, onScreen: Boolean) {
    val p = prefs(c)
    val told = p.getStringSet("gx_inv_told", null)?.toSet() ?: emptySet()
    for (v in ins) if (v.gx !in told) {
        val who = v.byName.ifBlank { tr("Someone") }
        notify(c, v.gx, tr("%1\$s invited you to “%2\$s”", who, v.name), tr("Join the gift exchange with one of your wishlists."), "gx_invite", onScreen)
        Notifications.add(c, "gx_invite", "e:" + v.gx, v.name, extra = who, read = onScreen)
    }
    p.edit().putStringSet("gx_inv_told", ins.map { it.gx }.toSet()).apply()
    var upto = 0L
    for (i in 0 until news.length()) {
        val n = news.getJSONObject(i)
        upto = maxOf(upto, n.optLong("id"))
        val gx = n.optString("gx")
        val name = n.optString("name")
        val who = n.optString("who").ifBlank { tr("Someone") }
        val pair: Pair<String, String> = when (n.optString("kind")) {
            "drawn" -> tr("You can draw a name now") to tr("For “%s”. You’ll see who you’re buying a gift for.", name)
            "remind" -> tr("Draw a name for %s", name) to tr("You haven’t drawn a name yet.")
            "late" -> countNotDrawn(n.optString("who").toIntOrNull() ?: 1) to tr("For “%s”. You can send them a reminder.", name)
            "start" -> tr("You haven’t started the draw yet") to tr("Nobody can draw a name for “%s” until you do.", name)
            "changed" -> tr("You’re buying for someone else now") to tr("Someone left or joined “%s”. Draw a name again.", name)
            "removed" -> tr("You were removed from “%s”", name) to tr("The organiser removed you from this gift exchange.")
            "cancelled" -> tr("“%s” was deleted", name) to tr("The organiser deleted this gift exchange.")
            "settings" -> tr("“%s” changed", name) to tr("The budget or the date changed. Take a look.")
            "organiser" -> tr("You’re the organiser of “%s” now", name) to tr("You can invite people and start the draw.")
            "declined" -> tr("%s declined your invitation", who) to tr("To “%s”.", name)
            "waiting" -> tr("%1\$s joined “%2\$s”", who, name) to tr("Everyone has already drawn a name. Add them to the draw?")
            "rules" -> tr("“%s” has a new draw", name) to tr("Someone left. Two people who shouldn’t buy for each other may have drawn each other.")
            else -> null
        } ?: continue
        val title = pair.first
        val text = pair.second
        val kind = "gx_" + n.optString("kind")
        // "Removed" and "cancelled" go to the list of exchanges: the exchange itself is gone.
        val key = if (kind == "gx_removed" || kind == "gx_cancelled") "e:" else "e:$gx"
        if (!onScreen) Alerts.notifyExchange(c, if (key == "e:") "" else gx + ExchangeNag.mark(kind), title, text, kind, key)
        Notifications.add(c, kind, key, title, extra = text, read = onScreen)
    }
    if (upto > 0) Cloud.rpc("wl_gx_news_seen", base(c).put("p_upto", upto))
}

/** A new anonymous message (when the phone wasn't looking): one notification per chat. */
internal fun Exchanges.messages(c: Context, before: List<Exchange>, now: List<Exchange>, onScreen: Boolean) {
    if (onScreen) return
    for (x in now) {
        val old = before.firstOrNull { it.id == x.id }?.me
        if (x.me.unreadSanta > (old?.unreadSanta ?: 0) && !ChatOnScreen.quiet(x.id + ":santa", GxChatNav.open, Live.inFront))
            Alerts.notifyExchange(c, x.id, tr("New message from the person buying for you"), tr("In “%s”. Open to read and answer.", x.name), "gx_msg", "e:${x.id}", msg = true)
        if (x.me.unreadGiftee > (old?.unreadGiftee ?: 0) && !ChatOnScreen.quiet(x.id + ":giftee", GxChatNav.open, Live.inFront))
            Alerts.notifyExchange(c, x.id, tr("New reply to your anonymous question"), tr("In “%s”. Open to read.", x.name), "gx_msg", "e:${x.id}", msg = true)
    }
}

/** 7 days before the exchange day, and on the day itself: once each. */
internal fun Exchanges.days(c: Context, now: List<Exchange>) {
    val p = prefs(c)
    val today = LocalDate.now()
    for (x in now) {
        ExchangeNag.clean(c, x)
        val d = x.day ?: continue
        val n = ChronoUnit.DAYS.between(today, d)
        val key = when {
            n == 0L -> "gx_day_${x.id}_$d"
            n in 4L..7L && x.drawn -> "gx_week_${x.id}_$d"
            else -> null
        } ?: continue
        if (p.getBoolean(key, false)) continue
        p.edit().putBoolean(key, true).apply()
        if (n == 0L) Alerts.notifyExchange(c, x.id, tr("The gift exchange is today"), tr("Enjoy “%s”.", x.name), "gx_day", "e:${x.id}")
        else Alerts.notifyExchange(
            c, x.id, tr("%1\$d days until “%2\$s”", n.toInt(), x.name),
            // Never who you're buying for: others may see the phone (owner, 2 January 2027).
            if (x.me.seen) tr("Do you have a gift yet?") else tr("You haven’t drawn a name yet."),
            "gx_week", "e:${x.id}"
        )
    }
}

/**
 * Reminders to draw a name (owner, 2 January 2027). The server sends them (supabase-exchange.sql); here they become a
 * card on top of Notifications and a notification, and both go as soon as they have no use any more.
 */
internal object ExchangeNag {
    const val SEND = "#rem"
    private const val DRAW = "#draw"

    /** After the exchange's id in a notification, so it can be taken away on its own; [SEND] opens "Send reminder". */
    fun mark(kind: String) = when (kind) { "gx_late" -> SEND; "gx_remind" -> DRAW; else -> "" }

    /** You haven't drawn a name, and were reminded. */
    fun toDraw(x: Exchange, notes: List<PriceNote>) = x.drawn && !x.revealed && !x.me.seen && !x.me.waiting && notes.any { it.kind == "gx_remind" && it.listKey == "e:" + x.id }

    /** You organise it, were told that people haven't drawn a name, and haven't sent a reminder today. */
    fun toSend(x: Exchange, me: String, notes: List<PriceNote>) = !x.revealed && x.reminded != true && notDrawn(x, me).isNotEmpty() && notes.any { it.kind == "gx_late" && it.listKey == "e:" + x.id }

    fun drop(c: Context, kind: String, gx: String) {
        Notifications.forget(c) { it.kind == kind && it.listKey == "e:$gx" }
        Alerts.clearExchange(c, gx + mark(kind))
    }

    fun clean(c: Context, x: Exchange) {
        val notes = Notifications.shown
        fun has(kind: String) = notes.any { it.kind == kind && it.listKey == "e:" + x.id }
        if (has("gx_remind") && (x.me.seen || !x.drawn)) drop(c, "gx_remind", x.id)
        if (has("gx_late") && (x.reminded == true || notDrawn(x, Exchanges.myId(c)).isEmpty())) drop(c, "gx_late", x.id)
    }
}
