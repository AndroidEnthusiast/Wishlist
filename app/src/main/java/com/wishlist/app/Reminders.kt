package com.wishlist.app

import android.content.Context
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Icon
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.semantics.Role
import java.time.LocalDate
import java.time.temporal.ChronoUnit

/*
 * Reminders around an occasion (owner, 6 November 2026; DECISIONS "Review interview"):
 *  - #1 For givers: 7 days before the occasion of a list you reserved something on, one reminder ("7 days to Sam’s
 *    birthday 🎈 · Got the AirPods yet?"). Only lists with an occasion. A phone that missed the day tells it once in
 *    the next 3 days (with the real number of days); never twice for the same date.
 *  - #6 For you: the day after the occasion of one of your lists, "Did your wishes come true? ✨"; it opens "What did
 *    you get?", where ticked wishes go to "Received gifts" (Repo.receive). Same catch-up: within 3 days.
 * Both run with the background check (BinWorker) and when a friend's list is looked at (FriendWatch.check).
 */
object Reminders {
    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)

    /** The occasion's date when today is 7 to 4 days before it (the reminder day plus 3 catch-up days), else null. */
    fun due(occ: Occasion?, today: LocalDate = LocalDate.now()): LocalDate? {
        val d = occ?.let { Occasions.next(it, today) } ?: return null
        val days = ChronoUnit.DAYS.between(today, d)
        return if (days in 4L..7L) d else null
    }

    /** "Sam’s birthday" (a friend's list with their name), else the occasion's name, or the gift list’s name. */
    private fun what(occ: Occasion, owner: String, listName: String, gift: Boolean): String = when {
        gift -> "“$listName”"
        owner.isNotBlank() && occ.kind == "birthday" -> tr("%s’s birthday", owner)
        owner.isNotBlank() && occ.kind == "anniversary" -> tr("%s’s anniversary", owner)
        else -> Occasions.label(occ)
    }

    /** #1: tells a giver once about the gifts [titles] they reserved on list [code], when its occasion is near. */
    fun giver(c: Context, code: String, gift: Boolean, occ: Occasion?, owner: String, listName: String, titles: List<String>) {
        if (occ == null || titles.isEmpty()) return
        val d = due(occ) ?: return
        val key = "rem_${code}_$d"
        val p = prefs(c)
        if (p.getBoolean(key, false)) return
        p.edit().putBoolean(key, true).apply()
        val days = ChronoUnit.DAYS.between(LocalDate.now(), d).toInt()
        Alerts.notifyReminder(c, code, gift, days, what(occ, owner, listName, gift), titles)
    }

    /** The date of [occ] when it was 1 to 3 days ago, else null. */
    fun justPassed(occ: Occasion?, today: LocalDate = LocalDate.now()): LocalDate? {
        if (occ == null) return null
        for (k in 1L..3L) {
            val day = today.minusDays(k)
            if (Occasions.next(occ, day) == day) return day
        }
        return null
    }

    /** #6: "Did your wishes come true?" once, the day after the occasion of each of your lists that has wishes. */
    fun checkMine(c: Context) {
        val p = prefs(c)
        for (id in Repo.mineIds) {
            val day = justPassed(Occasions.ofMine(c, id)) ?: continue
            val key = "recv_ask_${id}_$day"
            if (p.getBoolean(key, false)) continue
            if (Repo.mine(c, id).wishes.none { !it.priv }) continue
            p.edit().putBoolean(key, true).apply()
            Alerts.notifyReceivedAsk(c, id, Repo.mineName(id))
        }
    }
}

/** "What did you get?" (owner, 2.128): the wishes of your list [listId], tick what you received, then Done. */
@Composable
fun ReceivedDialog(listId: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val wishes = remember(listId) { if (listId in Repo.mineIds) Repo.mine(ctx, listId).wishes else emptyList() }
    var picked by remember { mutableStateOf(setOf<Long>()) }
    // The ticked wishes go straight to Received gifts, as "I have it" does (owner, 20 November 2026: no question).
    fun receiveTicked() {
        val (withCopies, single) = picked.partition { Repo.hasCopies(it) }
        withCopies.forEach { Repo.receiveEverywhere(ctx, it) }
        Repo.receive(ctx, listId, single.toSet())
        onClose()
    }
    // Done stamps "Got it!" on every ticked row at once (one vibration), then they move (owner, 24 November 2026).
    var stamped by remember { mutableStateOf(emptySet<Long>()) }
    if (stamped.isNotEmpty()) androidx.compose.runtime.LaunchedEffect(Unit) {
        kotlinx.coroutines.delay(ReceivedFlow.STAMP_MS)
        receiveTicked()
    }
    // A bottom sheet like every picker (owner, 22 November 2026; PickSheet.kt): tick, then Done.
    PickSheet(
        tr("What did you get?"), onClose = onClose,
        note = tr("Tick the wishes you have. They move to Bought & received, and whoever gave them gets a thank-you."),
        action = tr("Done"), onAction = {
            if (picked.isEmpty()) onClose()
            else if (animationsOff(ctx)) receiveTicked()
            else if (stamped.isEmpty()) stamped = picked
        }
    ) {
        if (wishes.isEmpty()) PickNote(tr("This wishlist has no wishes."))
        else SheetGroup(wishes.map { w ->
            {
                androidx.compose.foundation.layout.Box {
                    SheetRow(
                        { PickWishPhoto(w) }, w.label, { if (stamped.isEmpty()) picked = if (w.id in picked) picked - w.id else picked + w.id },
                        chosen = w.id in picked, tile = false
                    )
                    if (w.id in stamped) StampOverlay(Modifier.matchParentSize(), big = false, buzz = w.id == stamped.first())
                }
            }
        })
    }
}

/** The wishes of "Bought & received" for [show] (newest first): bought ones have a paid price (Bought.kt). */
internal fun receivedItems(bin: List<Wish>, show: String): List<Wish> = bin.filter { it.recv > 0L }
    .filter { when (show) { "bought" -> it.bought; "received" -> !it.bought; else -> true } }
    .sortedByDescending { it.recv }

/** Under a bought wish: what you paid and, when cheaper than when added, what you saved. */
internal fun boughtLine(w: Wish): String {
    val paid = money(w.paid ?: 0.0, w.currency)
    val saved = w.savedFor()
    return if (saved > 0.0) tr("Bought for %1\$s · saved %2\$s", paid, money(saved, w.currency)) else tr("Bought for %s", paid)
}

/**
 * "Bought & received" (was "Received gifts", owner 1 December 2026): every wish you marked as bought or received,
 * newest first, with what you paid and saved on the bought ones; "Put back" returns one.
 * Quiet (D3 big round, owner 5 December 2026, "Tap the row for Put back"): the wishes in one white group; a tap opens a
 * sheet with "Put back". Gen Z chaos keeps its page (old/Reminders.kt).
 */
@Composable
fun ReceivedList(modifier: Modifier = Modifier) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val places = LocalPlaces.current
    val items = receivedItems(Repo.myBin, places.receivedShow)
    var more by remember { mutableStateOf<Wish?>(null) }
    Column(modifier) {
        val back = androidx.activity.compose.LocalOnBackPressedDispatcherOwner.current
        if (items.isEmpty()) EmptyState(
            AppIcons.Gift,
            when (places.receivedShow) {
                "bought" -> tr("Nothing bought yet. Tap “Bought myself” above, or ⋮ on a wish, then Mark as bought.")
                "received" -> tr("No received gifts yet. After a wishlist’s occasion you can mark the wishes you got, and they show up here.")
                else -> tr("Nothing here yet. Tap ⋮ on a wish to mark it as bought or received.")
            },
            tr("Back"), { back?.onBackPressedDispatcher?.onBackPressed() },
            art = { RestingStamp() }
        )
        else SheetGroup(items.map { w -> @Composable { ReceivedRow(w) { more = w } } }, onPage = true)
    }
    more?.let { w ->
        DropdownMenu(expanded = true, onDismissRequest = { more = null }) {
            DropdownMenuItem(
                text = { Text(tr("Put back on %s", Repo.binListName(w.id))) }, leadingIcon = { Icon(AppIcons.Refresh, null) },
                onClick = { more = null; Repo.unreceive(ctx, w.id) }
            )
        }
    }
}

/** "My wishlist · 5 December 2026": where it was and when it was marked. */
internal fun receivedWhen(w: Wish): String {
    val d = java.time.Instant.ofEpochMilli(w.recv).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
    return Repo.binListName(w.id) + " · " + d.dayOfMonth + " " + d.month.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.UK) + " " + d.year
}

/** One bought or received wish: its photo (owner, 25 November 2026: just text made it unclear), where and when, what you paid and saved. */
@Composable
private fun ReceivedRow(w: Wish, onMore: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().heightIn(min = 64.dp).clickable(role = Role.Button, onClick = onMore)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        WishThumb(w, 44.dp)
        Column(Modifier.weight(1f).padding(start = 12.dp)) {
            Text(w.label, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(receivedWhen(w), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            Text(
                if (w.bought) boughtLine(w) else tr("Received"),
                style = MaterialTheme.typography.bodySmall, color = if (w.savedFor() > 0.0) berryInk() else cs.onSurfaceVariant
            )
        }
    }
}

/** The "Bought & received" page (profile sheet): a route (Nav.kt, 2.156), ← or Back returns to where it was opened. */
@Composable
fun ReceivedScreen(onClose: () -> Unit) {
    // "Mark as received" at any time (owner, 2.129), not only after an occasion: pick a list, then tick.
    var pickList by remember { mutableStateOf<String?>(null) }
    var askList by remember { mutableStateOf<String?>(null) }
    var buyList by remember { mutableStateOf<String?>(null) }
    var nameGone by remember { mutableStateOf(false) }
    var barBottom by remember { mutableStateOf(0f) }
    val places = LocalPlaces.current
    // Home's "Saved" opens it on Bought; leaving starts it on All again next time.
    androidx.compose.runtime.DisposableEffect(Unit) { onDispose { places.receivedShow = "all" } }
    val cs = MaterialTheme.colorScheme
    Scaffold(
        containerColor = cs.background,
        topBar = {
            Box(Modifier.onGloballyPositioned { barBottom = it.boundsInRoot().bottom }) {
                ScreenTop(
                    title = tr("Bought & received"), titleShown = if (nameGone) 1f else 0f,
                    back = { IconButton(onClick = onClose) { Icon(AppIcons.ArrowBack, tr("Back")) } }
                )
            }
        }
    ) { pad ->
        Column(Modifier.padding(pad).fillMaxSize().verticalScroll(rememberScrollState())) {
            Box(Modifier.padding(horizontal = 16.dp)) {
                BigTitle(
                    tr("Bought & received"), tr("Wishes you bought or got, newest first."), null, null, emptyList(), barBottom
                ) { nameGone = it }
            }
            // What you saved, always at the top (owner, 6 December 2026: also at €0, with what to do), with the piggy.
            Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                PiggyIcon(40.dp)
                val t = savedTotal(Repo.myBin)
                Text(
                    if (t != null) tr("You saved %s", t) else tr("Mark wishes as bought to see what you saved."),
                    style = if (t != null) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
                    color = if (t != null) cs.onSurface else cs.onSurfaceVariant, modifier = Modifier.padding(start = 12.dp)
                )
            }
            // "Bought myself" first, then "Received as a gift" (owner, 6 December 2026): what you bought and saved vs
            // what someone gave you. "Mark as received" at any time (owner, 2.129): pick a list, then tick.
            FlowRow(
                Modifier.padding(horizontal = 16.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp), itemVerticalAlignment = Alignment.CenterVertically
            ) {
                fun choose(kind: String) {
                    if (Repo.mineIds.size == 1) { if (kind == "bought") buyList = Repo.mineIds.first() else askList = Repo.mineIds.first() }
                    else pickList = kind
                }
                Button(onClick = { choose("bought") }) { Text(tr("Bought myself")) }
                OutlinedButton(onClick = { choose("received") }) { Text(tr("Received as a gift")) }
            }
            // All · Bought myself · Received as a gift, always (owner, 6 December 2026).
            val tabs = listOf("all", "bought", "received")
            UnderlineTabs(
                listOf(tr("All"), tr("Bought myself"), tr("Received as a gift")), tabs.indexOf(places.receivedShow).coerceAtLeast(0),
                { places.receivedShow = tabs[it] }, Modifier.padding(top = 8.dp)
            )
            ReceivedList()
            Spacer(Modifier.height(24.dp))
        }
    }
    pickList?.let { kind ->
        PickSheet(tr("Which wishlist?"), onClose = { pickList = null }) {
            SheetGroup(Repo.mineIds.map { id ->
                {
                    SheetRow({ Icon(listKindIcon(false), null, tint = MaterialTheme.colorScheme.onSurfaceVariant) }, Repo.mineName(id), {
                        pickList = null; if (kind == "bought") buyList = id else askList = id
                    })
                }
            })
        }
    }
    askList?.let { id -> ReceivedDialog(id) { askList = null } }
    buyList?.let { id -> BoughtMyselfSheet(id) { buyList = null } }
}
