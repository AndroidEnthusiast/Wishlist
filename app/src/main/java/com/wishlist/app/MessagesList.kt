package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*
 * Messages (2.98, owner): a list of conversations like WhatsApp (picture, name, last message, time, unread bubble,
 * newest on top, + to start a chat with a friend), and a conversation with bubbles, ticks (one sent, two read), wishes
 * as cards, and long press on your own message to delete it for both. Everything in the selected style. Encrypted
 * end to end (Chat.kt, ChatCrypto.kt). Split up in the rebuild (owner, 19 November 2026; MAP "How a screen is built"):
 * this file has the conversations; one chat is ChatScreen.kt with its state holder ChatModel.kt, its bubbles in
 * ChatBubbles.kt and the typing bar, wish picker and photos in ChatParts.kt.
 */

/** The time next to a chat in Quiet: "14:05", "Yesterday", "28 Nov", another year "28 Nov 2025" (owner, 23 December 2026). */
internal fun chatDate(t: Long, now: Long = System.currentTimeMillis()): String {
    fun day(at: Long) = java.time.Instant.ofEpochMilli(at).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
    val d = day(t)
    val today = day(now)
    return when {
        d == today -> SimpleDateFormat("HH:mm", Locale.UK).format(Date(t))
        d == today.minusDays(1) -> tr("Yesterday")
        else -> SimpleDateFormat(if (d.year == today.year) "d MMM" else "d MMM yyyy", Locale.UK).format(Date(t))
    }
}
