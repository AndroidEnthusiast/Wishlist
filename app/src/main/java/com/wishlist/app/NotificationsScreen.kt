package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/* The Notifications page (moved from Notifications.kt on 20 November 2026 for the 400-line limit; what it shows is Notifications). */

/** The grey line under the title: how many there are. */
fun notesLine(n: Int): String = when (n) { 0 -> tr("Nothing new yet"); 1 -> tr("1 notification"); else -> tr("%d notifications", n) }

/** What happened, under the name ("decreased in price", "wants to be your friend"…). */
fun noteLine(n: PriceNote): String = when (n.kind) {
    "gift_lost" -> Alerts.giftLostText(n.title, n.amount > 0.5)
    // 2.128: the reminder for givers, the thank-you, and "Did your wishes come true?".
    "reminder", "thanks" -> n.currency
    "recv_ask" -> tr("Did your wishes come true? ✨") + " " + n.currency
    "owner" -> tr("You can renew the link and delete the list.")
    "target" -> tr("reached your price alert")
    // Sold out / back in stock (6 December 2026): the price it is back at, when known.
    "stock" -> if (n.amount > 0.0) tr("is back in stock at %s", money(n.amount, n.currency)) else tr("is back in stock")
    // Price drop for givers (2.334): a gift you reserved, at its new price.
    "giver_drop" -> tr("A gift you reserved, now %s", money(n.amount, n.currency))
    "friend_req" -> tr("wants to be your friend")
    "friend_ok" -> tr("approved your friend request")
    "gift_binned" -> tr("Your reserved gift was moved to the bin")
    "gift_gone" -> tr("Your reserved gift was taken off the list")
    "gift_owned" -> tr("Your reserved gift is already owned")
    "group_invite" -> tr("%s invited you to this wishlist group", n.currency)
    "group_declined" -> tr("said no thanks to “%s”", n.currency)
    "group_removed" -> tr("You are removed from this wishlist group")
    // Gift exchange (2.129): the invite says who; the others carry their own line.
    "gx_invite" -> tr("%s invited you to this gift exchange", n.currency)
    // 2.142: gift list invitations, "Still buying …?" and reactions.
    "gl_invite" -> tr("%s invited you to a co-op wishlist", n.currency)
    "gl_declined" -> tr("said no thanks to “%s”", n.currency)
    "ask", "ask_sent", "ask_yes", "ask_free", "ask_ended", "ask_auto", "ask_remind" -> Asks.noteLine(n.kind, n.currency)
    "reacts" -> n.currency
    // A friend's list you reserved on was removed (6 December 2026): "The gift you reserved there is free again."
    "list_gone" -> n.currency
    else -> if (n.kind.startsWith("gx_")) n.currency
        else if (n.pct < 0) tr("decreased in price") else tr("increased in price")
}
