package com.wishlist.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wishlist.app.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch


import androidx.compose.ui.draw.rotate

/* Notifications (owner, 2 January 2027): questions first, answered right here; then New and Earlier. */

/** A question that waits for an answer: a friend request, or an invitation. */
internal class Question(val key: String, val name: String, val text: String, val photo: String?, val icon: Glyph?, val yes: String, val onYes: () -> Unit, val no: String? = tr("Decline"), val onNo: () -> Unit = {})

/** Kinds that show as a question on top, so not in the list as well. */
private val ASKED = setOf("friend_req", "group_invite", "gx_invite", "gl_invite", "ask", "ask_auto", "ask_remind", "gx_late", "gx_remind")

/** A line in the list, or several cheaper wishes together. */
internal class NoteLine(val notes: List<PriceNote>) { val one get() = notes.first(); val cheaper get() = notes.size > 1; val key get() = notes.joinToString { it.kind + it.listKey + it.wishId } }

private val CHEAP = setOf("price")

/** The list without the questions; price drops that came together are one line. */
internal fun noteLines(all: List<PriceNote>): List<NoteLine> {
    val rest = all.filter { it.kind !in ASKED }
    val cheap = rest.filter { it.kind in CHEAP }
    if (cheap.size < 2) return rest.map { NoteLine(listOf(it)) }
    return rest.mapNotNull { n -> if (n.kind !in CHEAP) NoteLine(listOf(n)) else if (n == cheap.first()) NoteLine(cheap) else null }
}

/** What happened, and whether it is good news about a price (green). */
internal fun noteWords(n: PriceNote, w: Wish?): Pair<String, Boolean> = when (n.kind) {
    "price" -> (w?.price?.let { p -> tr("Now %s, was %s", money(p, w.currency), money(p / (1 + n.pct / 100), w.currency)) } ?: tr("%d%% cheaper", kotlin.math.abs(n.pct).toInt().coerceAtLeast(1))) to true
    "target" -> tr("Reached your target price: %s", money(n.amount, n.currency)) to true
    "giver_drop" -> tr("You reserved this. Now %s", money(n.amount, n.currency)) to true
    "stock" -> (if (n.amount > 0) tr("Back in stock for %s", money(n.amount, n.currency)) else tr("Back in stock")) to false
    "friend_ok" -> tr("Accepted your friend request") to false
    "gift_binned", "gift_gone" -> tr("You reserved this, but it was removed from the wishlist") to false
    "gift_owned" -> tr("You reserved this, but they already have it") to false
    "gift_lost" -> tr("You reserved this, but it’s no longer on the wishlist") to false
    "owner" -> tr("This wishlist is yours now. You can share a new link or delete it.") to false
    "group_declined", "gl_declined" -> tr("Declined your invitation to %s", n.currency) to false
    "group_removed" -> tr("You were removed from this wishlist group") to false
    else -> noteLine(n).replaceFirstChar { it.uppercase() } to false
}

@Composable
internal fun NotesPage(a: AppState, snack: SnackbarHostState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val go = LocalGo.current
    val people = rememberPeople()
    val group = rememberGroup()
    val ex = rememberExchange()
    // What was new when you opened the page stays under "New" while you look.
    val new = remember { Notifications.shown.filter { !it.read }.map { it.copy(read = true) }.toSet() }
    LaunchedEffect(Unit) {
        Notifications.markAllRead(ctx)
        for (f in listOf<suspend () -> Unit>({ Friends.refresh(ctx) }, { Groups.refresh(ctx) }, { Exchanges.refresh(ctx) }, { Asks.refresh() })) try { f() } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e }
    }
    fun act(done: String, block: suspend () -> Unit) { a.scope.launch { snack.showToast(try { block(); done } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; tr("Couldn’t do that. Check your connection.") }) } }
    val asked = Friends.state?.incoming.orEmpty().map { p ->
        val n = p.name.ifBlank { tr("Someone") }
        Question("r" + p.id, n, tr("Wants to be your friend"), Friends.photos[p.id], null, tr("Accept"), { act(tr("You and %s are friends now", n)) { people.answer(p.id, true) } }) { act(tr("Request declined")) { people.answer(p.id, false) } }
    } + Groups.invites.map { i ->
        Question("g" + i.group, i.name, tr("%s invited you to this wishlist group", i.byName.ifBlank { tr("Someone") }), null, Icons.group, tr("Join"), { go(Deep.Group(i.group, null)) }) { act(tr("Invitation declined")) { group.decline(i.group) } }
    } + Exchanges.invites.map { i ->
        Question("x" + i.gx, i.name, tr("%s invited you to this gift exchange", i.byName.ifBlank { tr("Someone") }), null, Icons.swap, tr("Join"), { go(Deep.Exchange(i.gx, null)) }) { act(tr("Invitation declined")) { ex.decline(i.gx) } }
    } + Exchanges.list.filter { ExchangeNag.toDraw(it, Notifications.shown) }.map { x ->
        Question("d" + x.id, tr("You haven’t drawn a name yet"), x.name, null, Icons.swap, tr("Draw a name"), { go(Deep.Exchange(x.id, null)) }, null)
    } + Exchanges.list.filter { ExchangeNag.toSend(it, Exchanges.myId(ctx), Notifications.shown) }.map { x ->
        Question("n" + x.id, countNotDrawn(notDrawn(x, Exchanges.myId(ctx)).size), x.name, null, Icons.swap, tr("Send reminder"), { go(Deep.Exchange(x.id + ExchangeNag.SEND, null)) }, tr("Not now")) { ExchangeNag.drop(ctx, "gx_late", x.id); a.scope.launch { snack.showToast(tr("You can still send it from the gift exchange")) } }
    } + Notifications.shown.filter { it.kind == "gl_invite" }.map { n ->
        Question("l" + n.listKey, n.title, tr("%s invited you to this wishlist", n.currency.ifBlank { tr("Someone") }), null, Icons.bag, tr("Join"), { go(Deep.GiftInvite(n.listKey.removePrefix("i:"))) }) { act(tr("Invitation declined")) { GiftInvites.decline(ctx, n.listKey.removePrefix("i:")); Notifications.remove(ctx, n) } }
    }
    val lines = noteLines(Notifications.shown)
    val (fresh, old) = lines.partition { l -> l.notes.any { it in new } }
    val menu = rememberFold()
    val wishes = remember(Repo.mineVersion, Repo.myWishes, Shared.content) { (Repo.allMine(ctx).flatMap { it.wishes } + Shared.content.wishes).associateBy { it.id } }
    fun drop(l: NoteLine) {
        val at = l.notes.map { it to Notifications.remove(ctx, it) }
        a.scope.launch { if (snack.showToast(tr("Notification deleted"), tr("Undo")) == SnackbarResult.ActionPerformed) at.reversed().forEach { (n, i) -> if (i >= 0) Notifications.restore(ctx, n, i) } }
    }
    Column(Modifier.fillMaxSize()) {
        Bar(onBack) { if (lines.isNotEmpty()) IconTap(Icons.more, tr("More options"), Modifier.foldsFrom(menu)) { menu.toggle() } }
        Fold(menu, listOf(
            Choice(tr("Notification settings"), Icons.settings) { a.nav.openOnTop(Route.SETTINGS) },
            Choice(tr("Delete all"), Icons.bin, danger = true, line = true) {
                val gone = Notifications.shown.filter { it.kind !in ASKED }
                Notifications.forget(ctx) { it in gone }
                a.scope.launch { if (snack.showToast(tr("All notifications deleted"), tr("Undo")) == SnackbarResult.ActionPerformed) Notifications.putBack(ctx, gone) }
            }
        ), 262.dp)
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 60.dp)) {
            Title(tr("Notifications"), Modifier.padding(bottom = 12.dp), size = 28f)
            asked.forEachIndexed { i, q -> key(q.key) { QuestionCard(q, i) } }
            Asks.waiting.forEach { q -> key(q.ask) { StillBuying(q, Gifts.now(ctx).flatMap { it.items }.firstOrNull { it.id == q.item }?.image, Modifier.padding(bottom = 12.dp)) { said -> a.scope.launch { Gifts.load(ctx); snack.showToast(said) } } } }
            if (asked.isEmpty() && Asks.waiting.isEmpty() && lines.isEmpty()) Empty(Icons.bell, tr("No new notifications"), tr("Cheaper wishes, friend requests and invitations show up here."))
            listOf(tr("New") to fresh, tr("Earlier") to old).forEach { (t, ls) ->
                if (ls.isNotEmpty()) Small(t, Modifier.padding(top = 14.dp, bottom = 4.dp), weight = W6)
                ls.forEachIndexed { i, l -> key(l.key) { SwipeAway(l.key, trash = true, onGone = { drop(l) }) { Line(l, i, t == tr("New"), wishes, { drop(l) }) { openNote(a, ctx, go, snack, it) } } } }
            }
        }
    }
}

@Composable
private fun QuestionCard(q: Question, i: Int) = Note(Modifier.padding(bottom = 12.dp), tint = true, i = i) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
        if (q.icon != null) RoundIcon(q.icon, 48.dp, i) else Face(q.photo, q.name, 48.dp)
        Column { Name(q.name); Small(q.text, color = ink.ink) }
    }
    if (q.no == null) BigButton(q.yes, Modifier.padding(top = 12.dp), onTap = q.onYes)
    else Two(Modifier.padding(top = 12.dp), { m -> BigButton(q.yes, m, onTap = q.onYes) }, { m -> BigButton(q.no, m, soft = true, onTap = q.onNo) })
}

@Composable
private fun Line(l: NoteLine, i: Int, new: Boolean, wishes: Map<Long, Wish>, onDelete: () -> Unit, onOpen: (PriceNote) -> Unit) = Column {
    val k = ink
    val n = l.one
    var open by remember(l.key) { mutableStateOf(false) }
    val fold = rememberFold()
    val (words, good) = if (l.cheaper) tr("Tap to see them") to false else noteWords(n, wishes[n.wishId])
    val saved = if (!l.cheaper) null else l.notes.mapNotNull { x -> wishes[x.wishId]?.let { w -> w.price?.let { p -> (p / (1 + x.pct / 100) - p) to w.currency } } }.takeIf { s -> s.size == l.notes.size && s.map { it.second }.distinct().size == 1 }?.let { s -> money(s.sumOf { it.first }, s.first().second) }
    RowItem(
        if (l.cheaper) tr("%d wishes got cheaper", l.notes.size) else n.title.ifBlank { tr("Unnamed wish") }, Modifier.foldsFrom(fold), max = 2, i = i,
        sub = if (saved != null) tr("%s cheaper in total", saved) else words, subColor = if (good || saved != null) k.good else k.muted,
        lead = {
            Box {
                when {
                    l.cheaper -> Box(Modifier.size(56.dp)) {
                        Photo(l.notes[1].image, Modifier.align(Alignment.TopEnd).size(40.dp, 46.dp).rotate(5f), 12.dp, i = 1, cut = true, line = 2.dp)
                        Photo(n.image, Modifier.align(Alignment.BottomStart).size(40.dp, 46.dp).rotate(-4f), 12.dp, cut = true, line = 2.dp)
                    }
                    n.kind.startsWith("friend") || n.kind.endsWith("_declined") -> Face(n.image.ifBlank { null }, n.title)
                    n.kind.startsWith("group") -> RoundIcon(Icons.group)
                    n.kind.startsWith("gx") -> RoundIcon(Icons.swap)
                    else -> Photo(n.image, Modifier.size(52.dp, 56.dp), 14.dp, i = i, cut = true, line = 2.dp)
                }
                if (new) Box(Modifier.align(Alignment.TopEnd).offset(3.dp, (-3).dp).size(11.dp).clip(CircleShape).background(k.page).padding(1.5.dp).clip(CircleShape).background(if (k.chaos) Loud.hot else k.accent).semantics { contentDescription = tr("New") })
            }
        },
        end = { Small(chatDate(n.time), size = 13f); if (l.cheaper) Pic(if (open) Icons.up else Icons.down, size = 20.dp, tint = k.muted) },
        onHold = { fold.toggle() }
    ) { if (l.cheaper) open = !open else onOpen(n) }
    Fold(fold, listOf(Choice(tr("Delete"), Icons.bin, danger = true, onTap = onDelete)))
    if (open) Column(Modifier.padding(start = 24.dp)) {
        l.notes.forEachIndexed { x, c -> val (t, _) = noteWords(c, wishes[c.wishId]); RowItem(c.title, sub = t, subColor = k.good, i = x + 1, minHeight = 64.dp, lead = { Photo(c.image, Modifier.size(44.dp, 48.dp), 12.dp, i = x, cut = true, line = 2.dp) }) { onOpen(c) } }
    }
}

/** Opens what a notification is about; gone or in the bin says so (no dead ends). */
internal fun openNote(a: AppState, ctx: android.content.Context, go: (Deep) -> Unit, snack: SnackbarHostState, n: PriceNote) {
    when (val where = NoteCheck.where(ctx, n)) {
        is NoteWhere.Gone -> { a.scope.launch { snack.showToast(where.message) }; return }
        is NoteWhere.InBin -> {
            a.scope.launch { if (snack.showToast(tr("This wish is in the bin"), tr("Put back")) == SnackbarResult.ActionPerformed && Repo.restoreMine(ctx, where.wishId)) snack.showToast(tr("Put back")) }
            return
        }
        is NoteWhere.Moved -> { WishFocus.target = n.wishId; WishFocus.openPage(n.wishId); go(Deep.Note("m:" + where.listId)); return }
        NoteWhere.Open -> {}
    }
    if (n.kind == "target" && !n.listKey.startsWith("s:")) { go(Deep.History(n.wishId)); return }
    val ask = if (n.kind in listOf("ask_sent", "ask_yes", "ask_free", "ask_ended", "giver_drop") && n.listKey.length > 2 && n.wishId > 0L) AskFocus(n.listKey.substring(2), n.wishId, n.kind == "ask_free") else null
    if (ask != null && !ask.reserve) WishFocus.openPage(n.wishId)
    WishFocus.forNote(n.listKey, n.wishId, n.kind)
    go(Deep.Note(n.listKey, ask))
}
