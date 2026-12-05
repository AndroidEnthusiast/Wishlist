package com.wishlist.app

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import java.time.LocalDate

/*
 * Under Home's lists, one notice at a time (design reset, part 4; owner 4 December 2026): first "Save your recovery
 * key…" (only when there is something to lose), after its ✕ "Secret Santa this year?" in its season. Each is one line
 * with its action word in colour and a ✕. "A new version is ready", invitations and gift exchanges stay as they are.
 */

/** Which notice Home shows: "safety", "santa" or null. Safety first; Santa only once safety is gone. */
internal fun homeNotice(safety: Boolean, santa: Boolean): String? = when {
    safety -> "safety"
    santa -> "santa"
    else -> null
}

/** Secret Santa's season: 1 November to 20 December (owner, 7 November 2026). */
internal fun santaSeason(day: LocalDate): Boolean = day.monthValue == 11 || (day.monthValue == 12 && day.dayOfMonth <= 20)

@Composable
internal fun HomeNotices(wishCount: Int, onNewExchange: () -> Unit) {
    val ctx = LocalContext.current
    val today = remember { LocalDate.now() }
    val prefs = remember { ctx.getSharedPreferences("wishlist", android.content.Context.MODE_PRIVATE) }
    val santaKey = "gx_card_" + today.year
    var santaHidden by remember { mutableStateOf(prefs.getBoolean(santaKey, false)) }
    var keyOpen by remember { mutableStateOf(false) }
    val safety = RecoveryKey.showCard(ctx) && RecoveryKey.worthIt(wishCount, Shared.lists.isNotEmpty())
    // Gone for the year after ✕, and while you are in an exchange or have an invitation.
    val santa = Config.enabled && santaSeason(today) && !santaHidden && Exchanges.list.isEmpty() && Exchanges.invites.isEmpty()
    when (homeNotice(safety, santa)) {
        "safety" -> OneLineNotice(AppIcons.Lock, null, tr("Save your recovery key, so your lists survive a new phone."), tr("Save"), { keyOpen = true }, NOTICE_PLACE) {
            // ✕: never again on Home (owner, 16 November 2026); the key stays in Profile.
            RecoveryKey.later(ctx)
        }
        "santa" -> OneLineNotice(AppIcons.Gift, santaRed(), tr("Secret Santa this year?"), tr("Draw names"), onNewExchange, NOTICE_PLACE) {
            santaHidden = true; prefs.edit().putBoolean(santaKey, true).apply()
        }
    }
    if (keyOpen) RecoveryKeyDialog { keyOpen = false }
}

/** Where Home's notice sits: under the lists. */
private val NOTICE_PLACE = Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp)

/** Secret Santa's red, a little lighter in the dark so it reads. */
@Composable
private fun santaRed(): Color = if (LocalLook.current.dark) Color(0xFFFF8A80) else Color(0xFFA31A2A)
