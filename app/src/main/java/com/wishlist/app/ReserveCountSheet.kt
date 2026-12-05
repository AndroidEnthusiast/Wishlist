package com.wishlist.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp

/*
 * "How many will you buy?" as a sheet from below (owner, 5 December 2026, Stage D3: "Sheet, numbers + button"): the
 * wish on top, big round numbers (48 dp) and a filled "Reserve 2" button, so a slip of the finger can't reserve the
 * wrong amount. Your own and friends' lists, Co-op lists too. Gen Z chaos keeps the 2.312 pop-up (ReserveCountDialog).
 */

/** [max]: how many are still free (0: none, the button can't be used); [current]: how many you reserved already. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ReserveCountSheet(w: Wish, max: Int, current: Int, onPick: (Int) -> Unit, onClose: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    var n by remember { mutableIntStateOf(current.coerceIn(1, maxOf(1, max))) }
    PickSheet(
        tr("How many will you buy?"), onClose = onClose, top = { MovingWishes(setOf(w.id), from = listOf(w)) },
        note = if (max <= 0) tr("They’re all reserved already.") else null,
        action = tr("Reserve %d", n), actionEnabled = max > 0, onAction = { onPick(n) }
    ) {
        FlowRow(
            Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            (1..maxOf(1, max)).forEach { k ->
                val on = k == n
                Box(
                    Modifier.size(48.dp).clip(CircleShape).background(if (on) cs.primary else look.groupFill())
                        .semantics { selected = on }
                        .clickable(enabled = max > 0, role = Role.RadioButton) { n = k },
                    contentAlignment = Alignment.Center
                ) {
                    Text(k.toString(), style = MaterialTheme.typography.titleMedium, color = if (on) cs.onPrimary else cs.onSurface)
                }
            }
        }
    }
}
