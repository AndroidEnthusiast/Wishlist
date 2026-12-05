package com.wishlist.app.old

// Gen Z chaos's copy, word for word as before the design reset's version (owner, 5 December 2026: chaos stays the
// 2.312 app; Chaos.kt, docs/decisions/design-reset.md). Only the screens are copied; their data stays shared.
import com.wishlist.app.*

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/**
 * "Bought & received" (was "Received gifts", owner 1 December 2026): every wish you marked as bought or received,
 * newest first, with what you paid and saved on the bought ones; "Put back" returns one.
 */
@Composable
fun ReceivedList(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val places = LocalPlaces.current
    val items = receivedItems(Repo.myBin, places.receivedShow)
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        val back = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current
        if (items.isEmpty()) EmptyState(
            AppIcons.Gift,
            when (places.receivedShow) {
                "bought" -> tr("Nothing bought yet. Tap ⋮ on a wish, then Mark as bought.")
                "received" -> tr("No received gifts yet. After a wishlist’s occasion you can mark the wishes you got, and they show up here.")
                else -> tr("Nothing here yet. Tap ⋮ on a wish to mark it as bought or received.")
            },
            tr("Back"), { back?.onBackPressedDispatcher?.onBackPressed() },
            art = { RestingStamp() }
        )
        items.forEach { w ->
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), verticalAlignment = Alignment.CenterVertically) {
                // The gift's photo first (owner, 25 November 2026: just text made it unclear).
                WishThumb(w)
                Column(Modifier.weight(1f).padding(start = 12.dp)) {
                    Text(w.label, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    val d = java.time.Instant.ofEpochMilli(w.recv).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                    Text(
                        Repo.binListName(w.id) + " · " + d.dayOfMonth + " " + d.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.UK) + " " + d.year,
                        style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant
                    )
                    Text(
                        if (w.bought) boughtLine(w) else tr("Received"),
                        style = MaterialTheme.typography.bodySmall, color = if (w.savedFor() > 0.0) berryInk() else cs.onSurfaceVariant
                    )
                }
                TextButton(onClick = { Repo.unreceive(ctx, w.id) }) { Text(tr("Put back")) }
            }
        }
    }
}

/** The "Bought & received" page (profile sheet): a route (Nav.kt, 2.156), ← or Back returns to where it was opened. */
@Composable
@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
fun ReceivedScreen(onClose: () -> Unit) {
    // "Mark as received" at any time (owner, 2.129), not only after an occasion: pick a list, then tick.
    var pickList by remember { mutableStateOf(false) }
    var askList by remember { mutableStateOf<String?>(null) }
    val places = LocalPlaces.current
    // Home's "Saved" opens it on Bought; leaving starts it on All again next time.
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { places.receivedShow = "all" } }
    val cs = MaterialTheme.colorScheme
    // The app's own frame and top bar (owner, 22 November 2026): the big title that shrinks as you scroll, like every
    // screen; it had its own small header with Android's own back button before.
    Scaffold(
        containerColor = cs.background,
        topBar = {
            TopAppBar(
                title = { ScreenTitle(tr("Bought & received")) },
                navigationIcon = { IconButton(onClick = onClose) { androidx.compose.material3.Icon(AppIcons.ArrowBack, tr("Back")) } },
                colors = androidx.compose.material3.TopAppBarDefaults.topAppBarColors(containerColor = cs.background)
            )
        }
    ) { pad ->
            Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState())) {
                // What you saved in all (owner, 1 December 2026), with the piggy, once above 0.
                savedTotal(Repo.myBin)?.let { t ->
                    Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PiggyIcon(40.dp)
                        Text(tr("You saved %s", t), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 12.dp))
                    }
                }
                // All, Bought, Received: only once something was bought (before, everything here was received).
                if (Repo.myBin.any { it.bought }) {
                    val tabs = listOf("all", "bought", "received")
                    SegmentedTabs(
                        listOf(tr("All"), tr("Bought"), tr("Received")), tabs.indexOf(places.receivedShow).coerceAtLeast(0),
                        { places.receivedShow = tabs[it] }, Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                    )
                }
                TextButton(
                    onClick = { if (Repo.mineIds.size == 1) askList = Repo.mineIds.first() else pickList = true },
                    modifier = Modifier.padding(horizontal = 8.dp)
                ) {
                    androidx.compose.material3.Icon(AppIcons.Add, null)
                    Text(tr("Mark as received"), modifier = Modifier.padding(start = 6.dp))
                }
                ReceivedList()
            }
    }
        if (pickList) PickSheet(tr("Which wishlist?"), onClose = { pickList = false }) {
            SheetGroup(Repo.mineIds.map { id ->
                { SheetRow({ androidx.compose.material3.Icon(listKindIcon(false), null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }, Repo.mineName(id), { pickList = false; askList = id }) }
            })
        }
        askList?.let { id -> ReceivedDialog(id) { askList = null } }
}
