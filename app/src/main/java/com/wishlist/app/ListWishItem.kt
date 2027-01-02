package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/**
 * "Chat about this wish" on the open shared wishlist (owner, 21 November 2026): who to chat with is asked next
 * (ChatPeople.kt). Not without the server, or on a list that isn't open as a shared one.
 */
internal fun chatOnShared(w: Wish): (() -> Unit)? {
    val code = Shared.active ?: return null
    if (!Config.enabled) return null
    return { ChatAboutFlow.ask(code, w) }
}
