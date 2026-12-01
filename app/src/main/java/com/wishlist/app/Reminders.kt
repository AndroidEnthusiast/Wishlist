package com.wishlist.app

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
