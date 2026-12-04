package com.wishlist.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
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
        "safety" -> HomeNotice(AppIcons.Lock, null, tr("Save your recovery key, so your lists survive a new phone."), tr("Save"), { keyOpen = true }) {
            // ✕: never again on Home (owner, 16 November 2026); the key stays in Profile.
            RecoveryKey.later(ctx)
        }
        "santa" -> HomeNotice(AppIcons.Gift, santaRed(), tr("Secret Santa this year?"), tr("Draw names"), onNewExchange) {
            santaHidden = true; prefs.edit().putBoolean(santaKey, true).apply()
        }
    }
    if (keyOpen) RecoveryKeyDialog { keyOpen = false }
}

/** Secret Santa's red, a little lighter in the dark so it reads. */
@Composable
private fun santaRed(): Color = if (LocalLook.current.dark) Color(0xFFFF8A80) else Color(0xFFA31A2A)

/** One notice: an icon, the words with the action word in colour (the line opens it), and ✕. */
@Composable
private fun HomeNotice(icon: ImageVector, tint: Color?, text: String, action: String, onOpen: () -> Unit, onClose: () -> Unit) {
    val look = LocalLook.current
    val cs = MaterialTheme.colorScheme
    val accent = tint ?: look.textAccent
    Row(
        Modifier.padding(start = 16.dp, end = 16.dp, top = 22.dp).fillMaxWidth()
            .lookCard(look, 1L, look.cardShape(1L, small = true))
            .padding(start = 14.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(icon, null, tint = accent, modifier = Modifier.size(20.dp))
        Text(
            buildAnnotatedString {
                append(text); append(" ")
                withStyle(SpanStyle(color = accent, fontWeight = FontWeight.SemiBold)) { append(action) }
            },
            style = MaterialTheme.typography.bodyMedium, color = look.cardInk(1L),
            modifier = Modifier.weight(1f).heightIn(min = 44.dp).clickable(onClickLabel = action, role = Role.Button, onClick = onOpen)
                .padding(vertical = 10.dp)
        )
        IconButton(onClick = onClose, modifier = Modifier.size(48.dp)) {
            Icon(AppIcons.Close, tr("Not now"), tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
        }
    }
}
