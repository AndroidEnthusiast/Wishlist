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

import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.graphicsLayer

/* A wishlist group (owner, 2 January 2027: "person by person"): everyone with their wishes as loose photos in a row. */

/** Someone taken out of a group: gone at once on the page, for real when Undo has passed. */
internal object Leaving {
    var ids by mutableStateOf(setOf<String>())
}

/** "3 people · 1 invited". */
internal fun groupLine(people: Int, invited: Int): String =
    people(people) + if (invited > 0) " · " + (if (invited == 1) tr("1 invited") else tr("%d invited", invited)) else ""

/** What is under a wish in a row: bought, reserved, or its price. */
internal fun stripWords(w: Wish, state: String?, bought: Boolean): String = when {
    bought -> tr("Bought")
    state == "mine" -> tr("Reserved by you")
    state == "taken" -> tr("Reserved")
    else -> w.price?.let { money(it, w.currency) }.orEmpty()
}

@Composable
internal fun GroupPage(a: AppState, gid: String, snack: SnackbarHostState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val places = LocalPlaces.current
    val model = rememberGroup()
    val g = Groups.group(gid)
    var open by rememberSaveable { mutableStateOf<String?>(null) }
    var at by remember { mutableStateOf<String?>(null) }
    val persons = remember { PersonMenu() }
    LaunchedEffect(gid) { while (true) { try { Groups.refresh(ctx) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e }; delay(30_000) } }
    LaunchedEffect(gid, places.inviteNow) { if (places.inviteNow == gid) { places.inviteNow = null; if (Groups.group(gid)?.invited.isNullOrEmpty()) at = "invite" } }
    // A notification or a chat about someone's wish: their page opens (it then finds the wish).
    LaunchedEffect(g, places.askFocus) { val code = places.askFocus?.code ?: return@LaunchedEffect; g?.members?.firstOrNull { it.list?.code == code }?.let { open = it.id } }
    if (g == null) { Column { Bar(onBack); Empty(Icons.people, tr("This group isn’t there any more"), tr("It was deleted, or you’re not in it any more."), button = tr("Back"), onTap = onBack) }; return }
    val m = open?.let { id -> g.members.firstOrNull { it.id == id } }
    if (m != null) {
        BackHandler { open = null }
        MemberPage(g, m, persons, snack) { open = null }
        PersonAsks(persons, snack) { open = null }
        return
    }
    val me = Groups.myId(ctx)
    val boss = Groups.isOrganiser(ctx, g)
    val others = g.members.filter { it.id != me && it.id !in Leaving.ids }
    val waiting = g.invited.mapNotNull { id -> Friends.state?.friends?.firstOrNull { it.id == id } }
    val fold = rememberFold()
    Column(Modifier.fillMaxSize()) {
        Bar(onBack) { IconTap(Icons.more, tr("More options"), Modifier.foldsFrom(fold)) { fold.toggle() } }
        Fold(fold, listOfNotNull(
            if (Groups.canInvite(ctx, g)) Choice(tr("Invite people"), Icons.plus) { at = "invite" } else null,
            Choice(tr("Change connected wishlist"), Icons.bag) { at = "change" },
            if (boss) Choice(tr("Group settings"), Icons.settings) { at = "set" } else null,
            Choice(tr("Leave group"), Icons.leave, danger = true, line = true) { at = "leave" }
        ), 290.dp)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 40.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Title(g.name, Modifier.weight(1f), size = 32f, max = 3)
                if (Groups.canInvite(ctx, g)) Pill(tr("Invite"), icon = Icons.plus) { at = "invite" }
            }
            Small(groupLine(others.size + 1, waiting.size), Modifier.padding(top = 4.dp), size = 15f)
            others.forEachIndexed { i, x -> key(x.id) {
                Strip(x.name, Groups.faceOf(ctx, x), x.list, i, snack, x.id.takeIf { x.friend }, { Groups.fetchList(ctx, gid, x.list?.code.orEmpty()) }) {
                    if (x.list == null) a.scope.launch { snack.showToast(tr("%s hasn’t connected a wishlist yet", x.name.ifBlank { tr("Someone") })) } else open = x.id
                }
            } }
            waiting.forEachIndexed { i, p -> RowItem(p.name.ifBlank { tr("Someone") }, Modifier.padding(top = 20.dp).alpha6(), sub = tr("Hasn’t joined yet"), i = others.size + i, minHeight = 54.dp, lead = { Face(Friends.photos[p.id], p.name, 44.dp) }, onTap = null) }
            if (others.isEmpty() && waiting.isEmpty()) Empty(Icons.people, tr("Nobody else is in it yet"), tr("Invite your family or friends. You’ll see their wishes here."), button = if (Groups.canInvite(ctx, g)) tr("Invite people") else null) { at = "invite" }
            val n = Groups.unsent[g.id] ?: 0
            if (n > 0 && boss) Wrong(if (n == 1) tr("1 invitation couldn’t be sent. Tap Invite to try again.") else tr("%d invitations couldn’t be sent. Tap Invite to try again.", n))
            ConnectedLine(Groups.myListId(ctx, g)?.let { Repo.mineName(it) }) { at = "change" }
        }
    }
    GroupSheets(a, g, at, snack, model, onBack) { at = it }
}

internal fun Modifier.alpha6() = graphicsLayer { alpha = 0.6f }

/** Someone's page, opened from a group: with "Add friend" or Chat beside their name. */
@Composable
private fun MemberPage(g: Group, m: GroupMember, menu: PersonMenu, snack: SnackbarHostState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val go = LocalGo.current
    val app = LocalApp.current
    val model = rememberGroup()
    val name = m.name.ifBlank { tr("Someone") }
    val friend = Friends.state?.friends?.firstOrNull { it.id == m.id }
    var asked by remember(m.id) { mutableStateOf(false) }
    val lists = listOfNotNull(m.list?.let { l -> TheirList(l.code, l.name) { Groups.fetchList(ctx, g.id, l.code) } })
    TheirPage(
        Them(m.name, Groups.faceOf(ctx, m), friend?.id), lists, snack, onBack, friend?.let { personChoices(it, menu, false) }.orEmpty(),
        beside = {
            if (friend != null) Pill(tr("Chat"), icon = Icons.chat) { go(Deep.Chat(m.id)) }
            else if (!m.web && m.code.isNotEmpty()) Pill(if (asked) tr("Request sent") else tr("Add as friend"), icon = if (asked) null else Icons.plus, enabled = !asked) {
                asked = true
                app.scope.launch {
                    snack.showToast(try {
                        when (model.addFriend(m.code).first) {
                            "friends" -> tr("You and %s are friends now", name)
                            "already" -> tr("Your friend request to %s is waiting for approval", name)
                            else -> tr("Friend request sent to %s", name)
                        }
                    } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; asked = false; tr("Couldn’t send. Check your connection.") })
                }
            }
        }
    )
}

/** One person ([secret]: they may not learn it is you, so no reactions): their face and name, and their wishes in a row. A tap on a wish opens it, on the name all of them. */
@Composable
internal fun Strip(name: String, photo: String?, list: GroupList?, i: Int, snack: SnackbarHostState, friend: String?, fetch: suspend () -> RemoteList?, head: String? = null, secret: Boolean = false, onOpen: () -> Unit) {
    val ctx = LocalContext.current
    val k = ink
    val scope = rememberCoroutineScope()
    val first = name.ifBlank { tr("Someone") }
    // Gen Z chaos: each person on their own card, so no text sits on the circles behind it.
    Column(Modifier.padding(top = if (head == null) 20.dp else 14.dp).loudCard(k, i).padding(if (k.chaos) 12.dp else 0.dp)) {
        Row(Modifier.fillMaxWidth().clip(round(18.dp)).tap(label = tr("Open"), onTap = onOpen).heightIn(min = 54.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (head == null) Face(photo, name, 44.dp)
            Column(Modifier.weight(1f)) {
                Title(head ?: first, size = 17f, max = 1)
                if (head == null) Small(list?.name ?: tr("No wishlist connected yet"), max = 1)
            }
            if (list != null) Pic(Icons.next, size = 20.dp, tint = k.muted)
        }
        if (list == null) return@Column
        val st = remember(list.code) { FriendListState(ctx, Friend(list.code, list.name), snack, scope, friend).apply { FriendCache.loaded[list.code]?.let { remote = it; state = "ok" } } }
        LaunchedEffect(list.code, st.tick) { while (true) { st.refresh(fetch); st.remote?.let { FriendCache.loaded = FriendCache.loaded + (list.code to it) }; delay(60_000) } }
        val ws = st.remote?.wishes.orEmpty().filter { it.bin == 0L && !it.got && it.id != ABOUT_ITEM_ID }.sortedByDescending { it.id }
        when {
            ws.isNotEmpty() -> Row(Modifier.padding(top = 6.dp).layoutWide(if (k.chaos) 12.dp else 20.dp).horizontalScroll(rememberScrollState()).padding(horizontal = if (k.chaos) 12.dp else 20.dp), horizontalArrangement = Arrangement.spacedBy(if (k.chaos) 14.dp else 10.dp)) {
                ws.take(12).forEachIndexed { n, w -> key(w.id) { Loose(w, n + i, list.code, st, first, secret) } }
                if (ws.size > 12) Column(Modifier.width(128.dp).height(142.dp).clip(round(24.dp)).background(k.soft).tap(onTap = onOpen), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) { Name(tr("See all %d", ws.size), size = 15f) }
            }
            st.state == "loading" -> Box(Modifier.fillMaxWidth().height(142.dp), contentAlignment = Alignment.Center) { Spinner() }
            st.state == "offline" -> Small(tr("Couldn’t load these wishes. Check your connection."), Modifier.padding(top = 2.dp))
            else -> Small(tr("No wishes yet"), Modifier.padding(top = 2.dp))
        }
    }
}

@Composable
private fun Loose(w: Wish, i: Int, code: String, st: FriendListState, owner: String, secret: Boolean) {
    val open = rememberWishOpener(w.id) { friendPageSource(code, w.id, st, if (secret) null else WishDeco(code, canReact = true), owner) }
    val bought = Gifts.now(LocalContext.current).any { g -> g.code == code && g.items.any { it.id == w.id && it.bought } }
    Column(Modifier.width(128.dp).tap(label = tr("Open")) { open?.invoke() }.semantics(mergeDescendants = true) { contentDescription = w.label }) {
        Photo(w.image, Modifier.size(128.dp, 142.dp).crooked(ink, i), 24.dp, i = i)
        Small(stripWords(w, reserveState(w, ResCounts.of(code, w.id), st.res[w.id]), bought), Modifier.padding(top = if (ink.chaos) 9.dp else 6.dp, start = 2.dp), max = 1)
    }
}
