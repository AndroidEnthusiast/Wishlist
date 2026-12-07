package com.wishlist.app

import android.content.Context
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp

/*
 * "Which size?" on a wish's page (owner, 23 November and 7 December 2026; docs/decisions/prices.md, last section): when
 * the shop sells sizes with their own price, a line under the price says which size the price is for, or that the
 * price depends on the size, with "Choose size" / "Change size". The sheet lists the shop's own sizes with their
 * prices, from the last check (works offline, owner). Picking one makes it the wish's size and its price the wish's
 * price at once. Your own lists and Co-op lists (anyone on it, owner); not a friend's list. Checks: ShopSizesTest.
 */

/** What the line under the price says and its button, or null when the shop doesn't sell sizes with their own price. */
internal data class SizeLine(val text: String, val button: String)

internal fun sizeLine(w: Wish, s: ShopSizes.Sizes?): SizeLine? {
    if (s == null || w.url.isBlank()) return null
    val mine = if (w.size.isBlank()) null else s.find(w.size)
    return if (mine != null) SizeLine(tr("Price for size %s", mine.first), tr("Change size"))
    else SizeLine(tr("The price depends on the size, from %s.", money(s.from, s.cur.ifBlank { w.currency })), tr("Choose size"))
}

/** The wish after picking [size] at [price]: that size and its price, a fresh start (no crossed-out price). */
internal fun withSize(w: Wish, size: String, price: Double, cur: String): Wish =
    w.copy(size = size, price = price, oldPrice = null, currency = cur.ifBlank { w.currency })

/** Saves the pick: the wish everywhere it is (Repo.replace: your list or the open Co-op list), and the price notes. */
internal fun pickSize(c: Context, w: Wish, size: String, price: Double, cur: String, own: Boolean) {
    val nw = withSize(w, size, price, cur)
    Repo.replace(c, nw, base = w)
    // Your own lists: the price check now believes this price, read from the shop's own data (not a typed one).
    if (own) PriceWatch.noteRead(c, nw.id, nw.url, price, nw.currency)
}

/** The line and its button, under the wish's price. [own]: your own list (else a Co-op list). */
@Composable
internal fun WishSizeLine(w: Wish, own: Boolean, ink: Color, muted: Color, modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val s = remember(w.url, ShopSizes.version) { ShopSizes.of(ctx, w.url) }
    val line = sizeLine(w, s) ?: return
    var open by remember { mutableStateOf(false) }
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(line.text, style = MaterialTheme.typography.bodyMedium, color = muted, modifier = Modifier.weight(1f))
        TextButton(onClick = { open = true }) { Text(line.button) }
    }
    if (open && s != null) PickSheet(tr("Which size?"), onClose = { open = false }) {
        s.sizes.forEach { (size, price) ->
            val chosen = size.equals(w.size, ignoreCase = true)
            Row(
                Modifier.fillMaxWidth().heightIn(min = 52.dp)
                    .clickable(role = Role.Button) { open = false; pickSize(ctx, w, size, price, s.cur, own) }
                    .padding(horizontal = 24.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(size, style = MaterialTheme.typography.bodyLarge, color = ink, modifier = Modifier.weight(1f))
                Text(money(price, s.cur.ifBlank { w.currency }), style = MaterialTheme.typography.bodyLarge, color = muted)
                if (chosen) Icon(AppIcons.Check, tr("Chosen"), tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
            }
        }
    }
}
