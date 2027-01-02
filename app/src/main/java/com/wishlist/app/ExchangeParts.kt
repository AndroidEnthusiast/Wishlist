package com.wishlist.app

import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue

/*
 * What the gift exchange screens share: messages for a missing server update or an impossible draw, a day as words, the theme's colours, the cover and the confetti. (split out of ExchangeUi.kt in the rebuild, owner 19 November 2026; MAP "How a screen is built"). What changes an exchange goes through ExchangeModel.kt.
 */

/*
 * The screens of Gift exchange (2.129, see Exchange.kt): the list of your exchanges (side menu), a new exchange, the
 * join screen, an exchange's page (before the draw: people, rules and Draw; after it: your name with the reveal moment,
 * the anonymous chats, the organiser's draw check and Reveal), its settings, and the anonymous chat.
 */

/** Gift exchange needs supabase-exchange.sql: an error that says the server doesn't know its functions yet. */
fun gxMissing(e: Exception): Boolean = e.message.orEmpty().let { it.contains("404") || it.contains("PGRST202") }
