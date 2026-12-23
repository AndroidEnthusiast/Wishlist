package com.wishlist.app

import android.content.Context
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.util.Locale

/*
 * "Mark as bought" and what you saved (owner, 1 December 2026; docs/decisions/prices.md "Bought and saved"). The wish's
 * sheet on your own lists has "Mark as bought" next to "Mark as received". Bought asks "What did you pay?" (today's
 * price filled in), then the wish goes to "Bought & received" like a received one. What you saved is the starting
 * price ([startPrice]: the crossed-out old price, or today's price without one) minus what you paid, counting only a
 * drop the app saw ([savedFor], since 7 December 2026); with a saving the Undo message says it ([savedNow], [movedWords]). The paid price stays on this phone (Wish.paid). Checks: BoughtTest.
 */

/** Bought with "Mark as bought": in Bought & received with the price you paid. */
val Wish.bought: Boolean get() = recv > 0L && (paid != null || self)

/**
 * What you saved when buying for [paidNow] (or the paid price): never below 0 (owner: the total never goes down).
 * Only a drop the app saw counts (owner, 7 December 2026, levels by what you saved; home-and-kinds.md, last section):
 * the starting price (the crossed-out old price; without one, no saving) minus the last price the app checked, and
 * never more than the starting price minus what you paid. A typed €0 or a discount at the till adds nothing. The one
 * number for the message, Bought & received, Home's grey line and the levels (ValueLevels.ofSaved).
 */
fun Wish.savedFor(paidNow: Double? = paid): Double {
    val p = paidNow ?: return 0.0
    val start = oldPrice ?: return 0.0
    val seen = price ?: return 0.0
    return Math.round(minOf(start - p, start - seen).coerceAtLeast(0.0) * 100) / 100.0
}

/** What you saved per currency on the wishes you bought, biggest first (only currencies with a saving). */
fun savedSums(ws: List<Wish>): List<Pair<String, Double>> = ws.filter { it.bought }.distinctBy { it.id }
    .groupBy { it.currency }.map { (cur, l) -> cur to l.sumOf { it.savedFor() } }
    .filter { it.second > 0.0 }.sortedByDescending { it.second }

/**
 * Home's "Saved" line (owner: Home only, once above 0): the currency with the biggest saving and a "+" when there are
 * others, like Total value; null when nothing was saved yet.
 */
fun savedTotal(ws: List<Wish>): String? {
    val s = savedSums(ws)
    if (s.isEmpty()) return null
    return money(s[0].second, s[0].first) + if (s.size > 1) "+" else ""
}

/**
 * What was saved just now on [ws], bought for [paid] (by id), for the message: the currency with the most saved and a
 * "+" when there are others, like [savedTotal]; null when nothing was saved.
 */
fun savedNow(ws: List<Wish>, paid: Map<Long, Double>): String? {
    val sums = ws.groupBy { it.currency }.map { (cur, l) -> cur to l.sumOf { it.savedFor(paid[it.id]) } }
        .filter { it.second > 0.0 }.sortedByDescending { it.second }
    val top = sums.firstOrNull() ?: return null
    return money(top.second, top.first) + if (sums.size > 1) "+" else ""
}

/** The typed price: "39,95" and "39.95" both work; empty or unreadable is null. */
fun parsePaid(typed: String): Double? = typed.trim().replace(" ", "").replace(',', '.').toDoubleOrNull()?.takeIf { it >= 0.0 && it < 10_000_000 }

/** What "What did you pay?" starts with: today's price, as the Edit form writes prices. */
fun paidStart(w: Wish): String = w.price?.let { "%.2f".format(Locale.US, it) } ?: ""

/**
 * What is paid when Save is tapped: the typed amount; left empty, the starting price (so it counts as bought, without
 * a saving that was never told).
 */
fun paidOnSave(w: Wish, typed: String): Double = parsePaid(typed) ?: startPrice(w) ?: 0.0

/** "What did you pay?", placed once next to [OwnedHost]. */
@Composable
fun BoughtHost() {
    val ctx = LocalContext.current
    ReceivedFlow.asking?.let { (w, _) -> PaidDialog(w, onSave = { ReceivedFlow.save(ctx, it) }, onCancel = { ReceivedFlow.cancel() }) }
}

/** "What did you pay?": a form with typing, so a centred pop-up with the wish on top (docs/STYLE.md "Dialogs"). */
@Composable
fun PaidDialog(w: Wish, onSave: (String) -> Unit, onCancel: () -> Unit) {
    var typed by remember(w.id) { mutableStateOf(paidStart(w)) }
    val bad = typed.isNotBlank() && parsePaid(typed) == null
    AlertDialog(
        onDismissRequest = onCancel,
        icon = { WishThumb(w, 72.dp) },
        title = { Text(tr("What did you pay?")) },
        text = {
            OutlinedTextField(
                typed, { typed = it },
                singleLine = true,
                prefix = { Text(currencySymbol(w.currency)) },
                isError = bad,
                supportingText = if (bad) ({ Text(tr("Type an amount, like 39.95")) }) else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { if (!bad) onSave(typed) }),
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = { Button(enabled = !bad, onClick = { onSave(typed) }) { Text(tr("Save")) } },
        dismissButton = { TextButton(onClick = onCancel) { Text(tr("Cancel")) } }
    )
}
