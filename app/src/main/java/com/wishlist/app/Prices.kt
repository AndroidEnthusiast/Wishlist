package com.wishlist.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.material3.Icon
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage

/**
 * Price changes (until 7 November 2026 the "Price watch" tab; now opened from a wish's price page, owner): every wish
 * with a price on your own wishlists, its price now and how much higher or lower that is than when you added it (the
 * first point of its price history). The biggest drops come first. Tapping a wish shows its price history.
 * Group wishlists keep no price history, so they are not here.
 * Quiet (D3, owner 5 December 2026, "One group, biggest drops first"): the screen top with the big title, all wishes in
 * one white group (photo, name, the list's name; the price with "−20%" under it). The price alert lives in the price
 * history sheet only. Gen Z chaos keeps its page (old/Prices.kt).
 */
@Composable
fun PricesScreen(snack: SnackbarHostState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val lists = remember(Repo.mineVersion, Repo.myWishes, Repo.mineIds) { Repo.allMine(ctx) }
    val rows = lists.flatMap { d ->
        val name = if (d.name == "My wishlist") tr(d.name) else d.name
        d.wishes.filter { it.price != null && !it.got }.map { w ->
            val first = History.of(w.id).firstOrNull()?.p
            val now = w.price ?: 0.0
            PriceRow(name, w, if (first != null && first > 0) (now - first) / first * 100 else null)
        }
    }.distinctBy { it.w.id }.sortedBy { it.change ?: 0.0 } // a copied wish (same id) shows once
    var open by remember { mutableStateOf<Wish?>(null) }
    var nameGone by remember { mutableStateOf(false) }
    var barBottom by remember { mutableStateOf(0f) }
    Targets.load(ctx)

    Scaffold(
        containerColor = cs.background,
        topBar = {
            Box(Modifier.onGloballyPositioned { barBottom = it.boundsInRoot().bottom }) {
                ScreenTop(
                    title = tr("Price changes"), titleShown = if (nameGone) 1f else 0f,
                    back = { IconButton(onClick = onBack) { Icon(AppIcons.ArrowBack, tr("Back")) } }
                )
            }
        },
        snackbarHost = { AppSnackbarHost(snack) }
    ) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item(key = "title") {
                Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                    BigTitle(tr("Price changes"), pricesLine(rows.map { it.change }), null, null, emptyList(), barBottom) { nameGone = it }
                }
            }
            if (rows.isEmpty()) item(key = "empty") {
                EmptyState(
                    AppIcons.Bag, tr("No prices yet. Wishes with a price show up here, with how much they changed since you added them."),
                    tr("Back"), onBack
                )
            }
            itemsIndexed(rows, key = { _, r -> r.w.id }) { i, r ->
                GroupItem(i, rows.size) { PriceChangeRow(r) { open = r.w } }
            }
        }
    }
    open?.let { w -> PriceHistoryDialog(w, showAll = false) { open = null } }
}

/** One wish on Price changes: where it is and how much its price moved since it was added (null: no history). */
class PriceRow(val list: String, val w: Wish, val change: Double?)

/** The grey line under the title: how many wishes, and how many are cheaper than when you added them. */
fun pricesLine(changes: List<Double?>): String {
    if (changes.isEmpty()) return tr("Wishes with a price show here.")
    val count = if (changes.size == 1) tr("1 wish") else tr("%d wishes", changes.size)
    val cheaper = changes.count { it != null && Math.round(it) < 0 }
    return if (cheaper == 0) count else count + " · " + tr("%d cheaper", cheaper)
}

/** "−20%", "+5%", "" when it didn't move or has no history. */
fun changeText(change: Double?): String {
    val pct = if (change == null) 0L else Math.round(change)
    return when {
        pct < 0 -> "−" + (-pct) + "%"
        pct > 0 -> "+$pct%"
        else -> ""
    }
}

@Composable
private fun PriceChangeRow(r: PriceRow, onOpen: () -> Unit) {
    val look = LocalLook.current
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(role = Role.Button, onClick = onOpen)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WishThumb(r.w, 44.dp)
        Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) {
            Text(r.w.label, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(r.list, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Column(horizontalAlignment = Alignment.End) {
            Text(
                money(r.w.price ?: 0.0, r.w.currency), style = MaterialTheme.typography.titleSmall.number(look),
                fontWeight = FontWeight.Bold, color = cs.onSurface
            )
            val t = changeText(r.change)
            if (t.isNotEmpty()) Text(
                t, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold,
                color = if (t.startsWith("−")) look.drop else look.rise
            )
        }
    }
}

// ("Set price alert" from a row, TargetDialog, went in D3: the alert is in the price history sheet; Gen Z chaos keeps it in old/Prices.kt.)
