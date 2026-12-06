package com.wishlist.app

import android.content.Context
import androidx.compose.runtime.remember
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarResult
import kotlinx.coroutines.launch
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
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
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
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
import org.json.JSONArray
import org.json.JSONObject
import kotlin.math.abs
import kotlin.math.roundToLong

/* The Notifications page (moved from Notifications.kt on 20 November 2026 for the 400-line limit; what it shows is Notifications). */

/**
 * The Notifications page: a small picture, the name, what happened ("decreased in price"…), and the percentage.
 * Quiet (D3 big round, owner 5 December 2026: pages full of rows "Like Gifts I reserved"): the screen top with the big
 * title and the bin for "Delete all" in the bar, the notifications in one white group; swipe one away to delete it,
 * with Undo. Gen Z chaos keeps its page (old/NotificationsScreen.kt).
 */
@Composable
fun NotificationsScreen(snack: SnackbarHostState, onOpen: (String) -> Unit) {
    val go = LocalGo.current
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val notes = Notifications.shown
    val scope = rememberCoroutineScope()
    var askClear by remember { mutableStateOf(false) }
    var nameGone by remember { mutableStateOf(false) }
    var barBottom by remember { mutableStateOf(0f) }
    if (askClear) {
        AlertDialog(
            onDismissRequest = { askClear = false },
            title = { Text(tr("Delete all notifications?")) },
            confirmButton = {
                TextButton(danger = true, onClick = {
                    askClear = false
                    val gone = Notifications.clear(ctx)
                    scope.launch {
                        snack.currentSnackbarData?.dismiss()
                        val r = snack.showToast(tr("All notifications deleted"), tr("Undo"))
                        if (r == SnackbarResult.ActionPerformed) Notifications.putBack(ctx, gone)
                    }
                }) { Text(tr("Yes")) }
            },
            dismissButton = { TextButton(onClick = { askClear = false }) { Text(tr("No")) } }
        )
    }
    // Opening the page counts as seeing them: the red dots go.
    LaunchedEffect(Unit) { Notifications.markAllRead(ctx) }
    // A tap: still there? (owner, 20 November 2026: no dead ends.) Gone says so, in the bin offers Restore.
    fun open(n: PriceNote) {
        when (val where = NoteCheck.where(ctx, n)) {
            is NoteWhere.Gone -> { scope.launch { snack.currentSnackbarData?.dismiss(); snack.showToast(where.message) }; return }
            is NoteWhere.InBin -> {
                scope.launch {
                    snack.currentSnackbarData?.dismiss()
                    if (snack.showToast(tr("This wish is in the bin"), tr("Restore")) == SnackbarResult.ActionPerformed && Repo.restoreMine(ctx, where.wishId))
                        snack.showToast(tr("Restored"))
                }
                return
            }
            is NoteWhere.Moved -> { WishFocus.target = n.wishId; WishFocus.openPage(n.wishId); go(Deep.Note("m:" + where.listId)); return }
            NoteWhere.Open -> {}
        }
        // A reached price alert opens the wish's price history; anything else its list on that wish.
        // A Co-op wish's alert opens its list on the wish, as its price drops do.
        if (n.kind == "target" && !n.listKey.startsWith("s:")) go(Deep.History(n.wishId))
        else {
            // News about a wish you want or reserved (2.142): the list opens on that wish.
            val ask = if (n.kind in listOf("ask_sent", "ask_yes", "ask_free", "ask_ended", "giver_drop") && n.listKey.length > 2 && n.wishId > 0L)
                AskFocus(n.listKey.substring(2), n.wishId, n.kind == "ask_free") else null
            // Then its own page (design reset part 2), except "Reserve it now?", which asks instead.
            if (ask != null && !ask.reserve) WishFocus.openPage(n.wishId)
            WishFocus.forNote(n.listKey, n.wishId, n.kind)
            go(Deep.Note(n.listKey, ask))
        }
    }
    Scaffold(
        containerColor = cs.background,
        topBar = {
            Box(Modifier.onGloballyPositioned { barBottom = it.boundsInRoot().bottom }) {
                ScreenTop(
                    title = tr("Notifications"), titleShown = if (nameGone) 1f else 0f, back = { MenuSlot() }
                ) {
                    // Top right: delete them all (after a yes).
                    if (notes.isNotEmpty()) IconButton(onClick = { askClear = true }) { Icon(AppIcons.Delete, tr("Delete all notifications")) }
                }
            }
        },
        snackbarHost = { AppSnackbarHost(snack) }
    ) { pad ->
        val back = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item(key = "title") {
                Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                    BigTitle(
                        tr("Notifications"), notesLine(notes.size),
                        null, null, emptyList(), barBottom
                    ) { nameGone = it }
                }
            }
            if (notes.isEmpty()) item(key = "empty") {
                EmptyState(
                    AppIcons.Notifications, tr("Nothing new yet. Price drops, friend requests and invitations show up here."),
                    tr("Back"), { back?.onBackPressedDispatcher?.onBackPressed() }
                )
            }
            itemsIndexed(notes, key = { _, n -> n.kind + "_" + n.listKey + "_" + n.wishId }) { i, n ->
                GroupItem(i, notes.size) {
                    // Swipe left or right to delete it straight away, with Undo for 5 seconds.
                    SwipeAway(n, trash = true, onGone = {
                        val at = Notifications.remove(ctx, n)
                        scope.launch {
                            snack.currentSnackbarData?.dismiss()
                            val r = snack.showToast(tr("Notification deleted"), tr("Undo"))
                            if (r == SnackbarResult.ActionPerformed && at >= 0) Notifications.restore(ctx, n, at)
                        }
                    }) { NoteRow(n) { open(n) } }
                }
            }
        }
    }
}

/** The grey line under the title: how many there are. */
fun notesLine(n: Int): String = when (n) { 0 -> tr("Nothing new yet"); 1 -> tr("1 notification"); else -> tr("%d notifications", n) }

/** What happened, under the name ("decreased in price", "wants to be your friend"…). */
fun noteLine(n: PriceNote): String = when (n.kind) {
    "gift_lost" -> Alerts.giftLostText(n.title, n.amount > 0.5)
    // 2.128: the reminder for givers, the thank-you, and "Did your wishes come true?".
    "reminder", "thanks" -> n.currency
    "recv_ask" -> tr("Did your wishes come true? ✨") + " " + n.currency
    "owner" -> tr("You can renew the link and delete the list.")
    "target" -> tr("reached your price alert")
    // Sold out / back in stock (6 December 2026): the price it is back at, when known.
    "stock" -> if (n.amount > 0.0) tr("is back in stock at %s", money(n.amount, n.currency)) else tr("is back in stock")
    // Price drop for givers (2.334): a gift you reserved, at its new price.
    "giver_drop" -> tr("A gift you reserved, now %s", money(n.amount, n.currency))
    "friend_req" -> tr("wants to be your friend")
    "friend_ok" -> tr("approved your friend request")
    "gift_binned" -> tr("Your reserved gift was moved to the bin")
    "gift_gone" -> tr("Your reserved gift was taken off the list")
    "gift_owned" -> tr("Your reserved gift is already owned")
    "birthday" -> if (n.amount.toInt() == 1) tr("Birthday tomorrow") else tr("Birthday in %d days", n.amount.toInt())
    "group_invite" -> tr("%s invited you to this wishlist group", n.currency)
    "group_declined" -> tr("said no thanks to “%s”", n.currency)
    "group_removed" -> tr("You are removed from this wishlist group")
    // Gift exchange (2.129): the invite says who; the others carry their own line.
    "gx_invite" -> tr("%s invited you to this gift exchange", n.currency)
    // 2.142: gift list invitations, "Still buying …?" and reactions.
    "gl_invite" -> tr("%s invited you to a co-op wishlist", n.currency)
    "gl_declined" -> tr("said no thanks to “%s”", n.currency)
    "ask", "ask_sent", "ask_yes", "ask_free", "ask_ended", "ask_auto", "ask_remind" -> Asks.noteLine(n.kind, n.currency)
    "reacts" -> n.currency
    // A friend's list you reserved on was removed (6 December 2026): "The gift you reserved there is free again."
    "list_gone" -> n.currency
    else -> if (n.kind.startsWith("gx_")) n.currency
        else if (n.pct < 0) tr("decreased in price") else tr("increased in price")
}

/** One notification in the group: its picture (a person round), the name, what happened, and the change or amount. */
@Composable
private fun NoteRow(n: PriceNote, onClick: () -> Unit) {
    val ctx = LocalContext.current
    val look = LocalLook.current
    val cs = MaterialTheme.colorScheme
    val target = n.kind == "target"
    // A gift you reserved that got cheaper shows its "−20%" like a price drop.
    val other = n.kind != "price" && n.kind != "giver_drop" && !target
    val person = n.kind.startsWith("friend") || n.kind == "birthday"
    Row(
        Modifier.fillMaxWidth().background(look.pageGroupFill()).heightIn(min = 64.dp)
            .clickable(role = Role.Button, onClick = onClick).padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            Modifier.size(44.dp).clip(if (person) CircleShape else RoundedCornerShape(10.dp)).background(look.photoSurface(n.wishId)),
            contentAlignment = Alignment.Center
        ) {
            if (n.image.isNotBlank()) WishImage(
                n.image, if (person) Modifier.fillMaxSize() else Modifier.fillMaxSize().padding(3.dp),
                if (person) ContentScale.Crop else ContentScale.Fit
            ) else PlaceholderIcon(
                when (n.kind) { "friend_req", "friend_ok", "group_declined", "gl_declined" -> "friend"; "birthday" -> "birthday"; else -> "gift" }, 22.dp
            )
        }
        Column(Modifier.weight(1f).padding(start = 12.dp, end = 8.dp)) {
            // Its wish is in the bin or gone: said on the line itself (owner, 20 November 2026).
            val state = if (n.kind == "price" || target) remember(n, Repo.myBin, Repo.mineVersion) { NoteCheck.where(ctx, n) } else NoteWhere.Open
            // A reserved gift that is gone (2.126): the same words as its push notification.
            Text(
                if (n.kind == "gift_lost") Alerts.giftLostTitle(n.currency) else n.title,
                style = MaterialTheme.typography.bodyLarge, color = cs.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis
            )
            Text(noteLine(n), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            when (state) {
                is NoteWhere.InBin -> Text(tr("In the bin"), style = MaterialTheme.typography.bodySmall, color = cs.error)
                is NoteWhere.Gone -> Text(tr("No longer on your list"), style = MaterialTheme.typography.bodySmall, color = cs.error)
                else -> {}
            }
        }
        if (target) Text(
            money(n.amount, n.currency), style = MaterialTheme.typography.titleSmall.number(look),
            fontWeight = FontWeight.Bold, color = targetGold(look.dark)
        ) else if (!other) {
            val down = n.pct < 0
            val pct = abs(n.pct).roundToLong().coerceAtLeast(1)
            Text(
                (if (down) "−" else "+") + pct + "%", style = MaterialTheme.typography.titleSmall.number(look),
                fontWeight = FontWeight.Bold, color = if (down) look.drop else look.rise
            )
        }
    }
}

/** The small red dot for something new. */
@Composable
fun RedDot(modifier: Modifier = Modifier) {
    Box(modifier.size(8.dp).clip(CircleShape).background(NewDot))
}
