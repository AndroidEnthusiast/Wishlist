package com.wishlist.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Spacer
import androidx.compose.material3.Icon
import androidx.compose.foundation.layout.heightIn
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Menu > Bin: the deleted wishes of My wishlist and of every shared wishlist, each with Restore and Delete now.
 * Opened from a "your reserved gift has been moved to the bin" alert, it scrolls to that gift (only when it is out of
 * sight) and lets it glow softly for a few seconds.
 * Quiet (D3 big round, owner 5 December 2026, "Restore on the row, tap for more"): the screen top with the big title,
 * the wishes in one white group with "Restore" on each row; a tap on a row opens a sheet with Restore and Delete now.
 * Gen Z chaos keeps its page (old/BinUi.kt).
 */
@Composable
fun BinScreen(snack: SnackbarHostState) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    val listState = rememberLazyListState()
    val entries = Bin.entries
    // The wish being restored or deleted (its key), so its buttons can't be tapped twice.
    var busy by remember { mutableStateOf<String?>(null) }
    var askDelete by remember { mutableStateOf<BinEntry?>(null) }
    var askEmpty by remember { mutableStateOf(false) }
    // A wish whose own list was deleted: where should it go back to?
    var homeless by remember { mutableStateOf<BinEntry?>(null) }
    var newListFor by remember { mutableStateOf<BinEntry?>(null) }
    // The wish that glows, with a counter so the same wish can glow again after a second alert.
    var lit by remember { mutableStateOf<Pair<String, Int>?>(null) }
    // The wish whose sheet is open (a tap on its row).
    var more by remember { mutableStateOf<BinEntry?>(null) }
    var nameGone by remember { mutableStateOf(false) }
    var barBottom by remember { mutableStateOf(0f) }

    // Kept up to date while it is open, like a shared list: what someone else deletes shows up by itself.
    LaunchedEffect(Unit) {
        while (true) {
            if (Bin.focus == null) Bin.load(ctx)
            delay(20_000)
        }
    }
    val focus = Bin.focus
    LaunchedEffect(focus) {
        if (focus == null) return@LaunchedEffect
        Bin.load(ctx)
        Bin.focus = null
        val k = focus.first + ":" + focus.second
        val i = Bin.entries.indexOfFirst { it.key == k }
        if (i < 0) {
            snack.showToast(tr("That gift is no longer in the bin."))
            return@LaunchedEffect
        }
        delay(150) // let the list be laid out first
        val row = i + 1 // the explanation at the top is the first row
        val info = listState.layoutInfo
        val seen = info.visibleItemsInfo.firstOrNull { it.index == row }
        if (seen == null || seen.offset < info.viewportStartOffset || seen.offset + seen.size > info.viewportEndOffset) {
            listState.animateScrollToItem(row)
        }
        lit = k to ((lit?.second ?: 0) + 1)
    }

    fun restore(e: BinEntry) {
        if (e.listCode == null && Repo.deletedListOf(e.wish.id) != null) {
            homeless = e
            return
        }
        busy = e.key
        scope.launch {
            val msg = try {
                Bin.restore(ctx, e)
                tr("“%1\$s” is back on %2\$s.", shortTitle(e.wish.title), e.listName)
            } catch (ex: Exception) {
                tr("Couldn’t save that. Check your connection and try again.")
            }
            busy = null
            snack.showToast(msg)
        }
    }

    fun deleteForGood(e: BinEntry) {
        busy = e.key
        scope.launch {
            try {
                Bin.deleteForGood(ctx, e)
            } catch (ex: Exception) {
                snack.showToast(tr("Couldn’t delete that wish. Check your connection and try again."))
            }
            busy = null
        }
    }

    Scaffold(
        containerColor = cs.background,
        topBar = {
            Box(Modifier.onGloballyPositioned { barBottom = it.boundsInRoot().bottom }) {
                ScreenTop(title = tr("Bin"), titleShown = if (nameGone) 1f else 0f, back = { MenuSlot() }) {
                    if (entries.isNotEmpty()) TextButton(onClick = { askEmpty = true }, enabled = busy == null) { Text(tr("Empty bin")) }
                }
            }
        },
        snackbarHost = { AppSnackbarHost(snack) }
    ) { pad ->
        val back = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current
        LazyColumn(Modifier.padding(pad).fillMaxSize(), state = listState, contentPadding = PaddingValues(bottom = 32.dp)) {
            item(key = "about") {
                Column(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    BigTitle(
                        tr("Bin"), tr("Deleted wishes stay here for %d days. Then they are deleted for good.", BIN_DAYS),
                        null, null,
                        if (Shared.lists.isNotEmpty()) listOf(tr("On a co-op wishlist, everyone can restore its deleted wishes.")) else emptyList(),
                        barBottom
                    ) { nameGone = it }
                    if (Bin.offline) Text(
                        tr("Couldn’t load every bin. Check your connection."),
                        style = MaterialTheme.typography.bodyMedium, color = cs.error, modifier = Modifier.padding(horizontal = 4.dp)
                    )
                }
            }
            // Grey rows while the co-op lists' bins load and nothing shows yet (no spinner; Waiting.kt).
            if (entries.isEmpty() && Bin.loading && Shared.lists.isNotEmpty()) item(key = "waiting") { WaitingRows() }
            else if (entries.isEmpty()) item(key = "empty") {
                EmptyState(AppIcons.Delete, tr("The bin is empty."), tr("Back"), { back?.onBackPressedDispatcher?.onBackPressed() })
            }
            itemsIndexed(entries, key = { _, e -> e.key }) { i, e ->
                GroupItem(i, entries.size) {
                    BinRow(
                        e, enabled = busy == null, glow = lit?.takeIf { it.first == e.key }?.second ?: 0,
                        onRestore = { restore(e) }, onMore = { more = e }
                    )
                }
            }
        }
    }

    more?.let { e ->
        DropdownMenu(expanded = true, onDismissRequest = { more = null }) {
            DropdownMenuItem(text = { Text(tr("Restore")) }, leadingIcon = { Icon(AppIcons.Refresh, null) }, enabled = busy == null, onClick = { more = null; restore(e) })
            DropdownMenuItem(text = { Text(tr("Delete now")) }, leadingIcon = { Icon(AppIcons.Delete, null) }, danger = true, enabled = busy == null, onClick = { more = null; askDelete = e })
        }
    }

    askDelete?.let { e ->
        AlertDialog(
            onDismissRequest = { askDelete = null },
            title = { Text(tr("Delete for good?")) },
            text = {
                Text(
                    listOfNotNull(
                        tr("“%s” can’t be brought back after this.", shortTitle(e.wish.title)),
                        if (e.listCode != null) tr("It is gone for everyone on the list.") else null,
                        if (e.reserved != null) tr("Someone reserved this gift: the reservation goes too.") else null
                    ).joinToString(" ")
                )
            },
            confirmButton = {
                TextButton(danger = true, onClick = { askDelete = null; deleteForGood(e) }) { Text(tr("Delete")) }
            },
            dismissButton = { TextButton(onClick = { askDelete = null }) { Text(tr("Cancel")) } }
        )
    }

    fun restoredTo(e: BinEntry, id: String) {
        if (Repo.restoreMineTo(ctx, e.wish.id, id)) {
            scope.launch { snack.showToast(tr("“%1\$s” is back on %2\$s.", shortTitle(e.wish.title), Repo.mineName(id))) }
        }
    }
    // Pick a list (docs/STYLE.md: every "pick a list" is a sheet).
    homeless?.let { e ->
        PickSheet(
            tr("“%s” was deleted", Repo.deletedListOf(e.wish.id).orEmpty().ifBlank { tr("Its wishlist") }),
            note = tr("Choose a wishlist for this wish, or create a new one."), onClose = { homeless = null }
        ) {
            val rows: List<@Composable () -> Unit> = Repo.mineIds.map { id ->
                @Composable { SheetRow({ Icon(listKindIcon(false), null) }, Repo.mineName(id), { homeless = null; restoredTo(e, id) }) }
            } + listOf(@Composable { SheetRow({ Icon(AppIcons.Add, null) }, tr("New wishlist"), { homeless = null; newListFor = e }) })
            SheetGroup(rows)
        }
    }
    // A new list for it: once made, the wish goes straight onto it.
    newListFor?.let { e ->
        NewListDialog(onCreated = { id -> newListFor = null; restoredTo(e, id) }, onClose = { newListFor = null })
    }
    if (askEmpty) {
        val n = entries.size
        AlertDialog(
            onDismissRequest = { askEmpty = false },
            title = { Text(tr("Empty the bin?")) },
            text = {
                Text(
                    (if (n == 1) tr("1 wish will be deleted for good.") else tr("%d wishes will be deleted for good.", n)) +
                        (if (entries.any { it.listCode != null }) " " + tr("Wishes from co-op wishlists are gone for everyone on them.") else "") +
                        " " + tr("This can’t be undone.")
                )
            },
            confirmButton = {
                TextButton(danger = true, onClick = {
                    askEmpty = false
                    busy = "all"
                    scope.launch {
                        val ok = Bin.empty(ctx)
                        busy = null
                        if (!ok) snack.showToast(tr("Couldn’t delete everything. Check your connection and try again."))
                    }
                }) { Text(tr("Empty bin")) }
            },
            dismissButton = { TextButton(onClick = { askEmpty = false }) { Text(tr("Cancel")) } }
        )
    }
}

/**
 * One wish in the bin: its photo, name, where it came from and how long it stays, and "Restore" on the right; a tap on
 * the row opens its sheet ([onMore]). [glow] > 0 lights it up softly (it goes up again for every new alert).
 */
@Composable
private fun BinRow(e: BinEntry, enabled: Boolean, glow: Int, onRestore: () -> Unit, onMore: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val w = e.wish
    val g = remember { Animatable(0f) }
    LaunchedEffect(glow) {
        if (glow == 0) return@LaunchedEffect
        // Comes up, breathes once, stays a moment, then fades away.
        g.animateTo(1f, tween(500))
        g.animateTo(0.45f, tween(700))
        g.animateTo(1f, tween(700))
        delay(2500)
        g.animateTo(0f, tween(1500))
    }
    // The row's tap (its sheet) and "Restore" side by side, never on top of each other.
    Row(
        Modifier.fillMaxWidth().background(androidx.compose.ui.graphics.lerp(look.pageGroupFill(), cs.primary, 0.16f * g.value)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Row(
            Modifier.weight(1f).heightIn(min = 64.dp).clickable(enabled = enabled, role = Role.Button, onClick = onMore)
                .padding(start = 14.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            WishThumb(w, 44.dp)
            Column(Modifier.weight(1f).padding(start = 12.dp)) {
                Text(w.label, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(binLine(e), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                reservedLabel(e.reserved)?.let { Text(it, style = MaterialTheme.typography.bodySmall, color = look.textAccent) }
            }
        }
        Spacer(Modifier.width(8.dp))
        TextButton(onClick = onRestore, enabled = enabled, modifier = Modifier.padding(end = 6.dp)) { Text(tr("Restore")) }
    }
}

/** "My wishlist · €39.95 · 12 days left", and who deleted it on a co-op list. */
fun binLine(e: BinEntry): String {
    val w = e.wish
    val d = Bin.daysLeft(w)
    val left = when (d) { 0 -> tr("Deleted for good today"); 1 -> tr("1 day left"); else -> tr("%d days left", d) }
    val by = if (w.binBy.isNotBlank()) tr("Deleted by %s", w.binBy) else null
    return listOfNotNull(e.listName, w.price?.let { money(it, w.currency) }, left, by).joinToString(" · ")
}

private fun shortTitle(s: String): String = if (s.length <= 40) s else s.take(39).trimEnd() + "…"
