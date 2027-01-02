package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import java.util.Locale

/*
 * Messages (see MessagesList.kt): a chat's bubbles in Quiet (big round, owner 5 December 2026,
 * docs/decisions/design-reset.md "Chat"): "Calm bubbles, grouped" (yours in your colour, theirs white, dark grey at
 * night; messages in a row sit close, the time small and grey only under the last of a group), dates as "Plain grey
 * words", and a wish or an invitation as "A white card", the same on both sides. Gen Z chaos keeps its bubbles
 * (old/ChatBubbles.kt). The cards are in ChatCards.kt.
 */

/** "Today", "Yesterday", "Friday 5 December", with the year when it isn't this year. */
internal fun dayWords(t: Long, now: Long = System.currentTimeMillis()): String {
    val zone = java.time.ZoneId.systemDefault()
    val d = java.time.Instant.ofEpochMilli(t).atZone(zone).toLocalDate()
    val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    if (d == today) return tr("Today")
    if (d == today.minusDays(1)) return tr("Yesterday")
    val day = d.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale.UK)
    val month = d.month.getDisplayName(java.time.format.TextStyle.FULL, Locale.UK)
    return "$day ${d.dayOfMonth} $month" + if (d.year != today.year) " ${d.year}" else ""
}

/** Two messages sit together: the same person, the same day, within five minutes. */
internal fun together(a: ChatMessage?, b: ChatMessage?) =
    a != null && b != null && a.mine == b.mine && kotlin.math.abs(a.at - b.at) < 5 * 60_000L && dayWords(a.at) == dayWords(b.at)
