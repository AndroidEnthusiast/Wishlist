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


/* Friends (owner, 2 January 2027): requests first, then your friends with their newest wishes, then wishlists you opened with a link. */

/** The Friends tab: everyone, or the friend whose page is open. */
@Composable
internal fun FriendsPage(a: AppState, snack: SnackbarHostState) {
    val places = LocalPlaces.current
    val ctx = LocalContext.current
    Friends.load(ctx)
    val p = places.person?.let { id -> Friends.state?.friends?.firstOrNull { it.id == id } }
    if (places.person != null && p == null && Friends.state != null) LaunchedEffect(Unit) { places.resetFriends() }
    if (p == null) { BackHandler { a.goHome() }; Everyone(a, snack); return }
    val back = { places.leavePerson(a::go) }
    BackHandler(onBack = back)
    key(p.id) { FriendsOwnPage(p, places.friendList?.code, snack, back) }
}

/** A friend's page: all their wishes, Chat, and your private note when there is one. */
@Composable
internal fun FriendsOwnPage(p: Person, chosen: String?, snack: SnackbarHostState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val go = LocalGo.current
    val m = remember { PersonMenu() }
    val note = notes.let { Friends.note(ctx, p.id) }
    TheirPage(
        Them(p.name, Friends.photos[p.id], p.id, p.bio), p.lists.map { l -> TheirList(l.code, l.name) { Friends.fetchList(ctx, p.id, l.code) } }, snack, onBack,
        personChoices(p, m, chat = false), chosen = chosen, beside = { Pill(tr("Chat"), icon = Icons.chat) { go(Deep.Chat(p.id)) } }
    ) {
        if (note.isNotBlank()) Row(Modifier.padding(top = 12.dp).clip(RoundedCornerShape(16.dp)).background(if (ink.chaos) Loud.sun else ink.soft).tap(label = tr("Change your private note")) { m.ask("note", p.id) }.padding(horizontal = 14.dp, vertical = 11.dp), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            val c = if (ink.chaos) Loud.ink else ink.ink
            Pic(Icons.lock, Modifier.padding(top = 2.dp), size = 17.dp, tint = c, label = tr("Only you see this")); Words(note, size = 15f, color = c)
        }
    }
    PersonAsks(m, snack, onGone = onBack)
}

/** A wishlist opened with a link, from someone who isn't your friend here. */
@Composable
internal fun LinkPage(f: Friend, snack: SnackbarHostState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val seen = FriendCache.loaded[f.code]
    val name = seen?.owner.orEmpty()
    TheirPage(Them(name.ifBlank { seen?.name ?: f.name }), listOf(TheirList(f.code, seen?.name ?: f.name)), snack, onBack, listOf(
        Choice(tr("Share"), Icons.share) { sendText(ctx, shareLink(f.code)) },
        Choice(tr("Remove this wishlist"), Icons.bin, danger = true, line = true) {
            onBack(); Repo.removeFriend(ctx, f.code)
            app.scope.launch { if (snack.showToast(tr("Removed from your friends"), tr("Undo")) == SnackbarResult.ActionPerformed) Repo.addFriend(ctx, f) }
        }
    ))
}

@Composable
private fun Everyone(a: AppState, snack: SnackbarHostState) {
    val places = LocalPlaces.current
    val ctx = LocalContext.current
    val people = rememberPeople()
    val s = Friends.state
    var problem by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    var adding by remember { mutableStateOf(false) }
    val m = remember { PersonMenu() }
    LaunchedEffect(tick) { while (true) { problem = try { Friends.refresh(ctx); false } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; true }; delay(30_000) } }
    LaunchedEffect(tick, s?.friends?.map { it.id }) { s?.friends?.let { try { FriendNews.refresh(ctx, it) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e } } }
    LaunchedEffect(places.addCode) { if (places.addCode != null) adding = true }
    LaunchedEffect(Unit) { Gifts.load(ctx) }
    fun act(done: String, block: suspend () -> Unit) { a.scope.launch { snack.showToast(try { block(); done } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; tr("Couldn’t do that. Check your connection.") }) } }

    val friends = s?.friends.orEmpty().sortedWith(compareByDescending<Person> { FriendNews.counts[it.id] ?: 0 }.thenBy { it.name.lowercase() })
    val alone = s != null && friends.isEmpty() && s.incoming.isEmpty() && s.outgoing.isEmpty()
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = UnderBar)) {
        TabTop(a)
        Row(Modifier.fillMaxWidth().padding(bottom = 12.dp), verticalAlignment = Alignment.CenterVertically) {
            Title(tr("Friends"), Modifier.weight(1f), size = 28f)
            if (!alone) Pill(tr("Add a friend"), icon = Icons.plus) { adding = true }
        }
        var n = 0
        GiftsRow { a.nav.openOnTop(Route.RESERVED) }
        s?.incoming?.forEach { r ->
            val name = r.name.ifBlank { tr("Someone") }
            Note(Modifier.padding(vertical = 8.dp), tint = true, i = n) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                    Face(Friends.photos[r.id], name, 48.dp)
                    Column { Name(name); Small(tr("Wants to be your friend"), color = ink.ink) }
                }
                Two(Modifier.padding(top = 12.dp), { x -> BigButton(tr("Accept"), x) { act(tr("You and %s are friends now", name)) { people.answer(r.id, true) } } }, { x -> BigButton(tr("Decline"), x, soft = true) { act(tr("Request declined")) { people.answer(r.id, false) } } })
            }
        }
        friends.forEach { f -> key(f.id) { FriendRow(f, n++, m) { places.friendList = null; places.person = f.id } } }
        s?.outgoing?.forEach { r ->
            RowItem(r.name.ifBlank { tr("Someone") }, sub = tr("Hasn’t answered yet"), i = n++, lead = { Face(Friends.photos[r.id], r.name) }, end = { Pill(tr("Cancel")) { act(tr("Request cancelled")) { people.withdraw(r.id) } } }, onTap = null)
        }
        when {
            alone -> Empty(null, tr("No friends yet"), tr("Invite someone, and you’ll see each other’s wishlists."), Modifier, tr("Add a friend"), top = { Faces(listOf(null to " ", null to "  a", null to " b"), 62.dp) }) { adding = true }
            s == null && problem -> Empty(Icons.offline, tr("Couldn’t load your friends"), tr("Check your connection and try again."), button = tr("Try again")) { tick++ }
            s == null -> Box(Modifier.fillMaxWidth().padding(top = 90.dp), contentAlignment = Alignment.Center) { Spinner(30.dp) }
        }
        if (Repo.friends.isNotEmpty()) {
            Small(tr("Wishlists you opened with a link"), Modifier.padding(top = 22.dp, bottom = 4.dp), weight = W6)
            Repo.friends.forEach { l ->
                val r = FriendCache.loaded[l.code]
                RowItem(l.name, sub = r?.let { listOfNotNull(it.owner.ifBlank { null }, wishesLabel(it.wishes.count { w -> w.bin == 0L && w.id != ABOUT_ITEM_ID })).joinToString(" · ") }, i = n++, end = { Few(pics(listOfNotNull(r))) }) { a.nav.openOnTop(Route.friend(l.code)) }
            }
        }
    }
    PersonAsks(m, snack)
    if (adding) AddFriend(places.addCode.orEmpty(), places.addName, { adding = false; places.addCode = null }) { msg -> a.scope.launch { snack.showToast(msg) } }
}

/** The newest photos on these wishlists. */
internal fun pics(lists: List<RemoteList>): List<String> =
    lists.flatMap { it.wishes }.filter { it.bin == 0L && !it.got && it.image.isNotBlank() }.sortedByDescending { it.id }.map { it.image }.distinct().take(2)

/** Up to two small photos at the end of a row; nothing when there are none. */
@Composable
internal fun Few(pics: List<String>) = Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
    pics.take(2).forEachIndexed { n, p -> Photo(p, Modifier.size(46.dp, 54.dp), 13.dp, i = n, cut = true, line = 2.dp) }
}

@Composable
private fun FriendRow(f: Person, i: Int, m: PersonMenu, onTap: () -> Unit) {
    val fresh = FriendNews.counts[f.id] ?: 0
    val fold = rememberFold()
    val name = f.name.ifBlank { tr("Someone") }
    val line = when { fresh == 1 -> tr("1 new wish"); fresh > 1 -> tr("%d new wishes", fresh); f.lists.isEmpty() -> tr("No wishlists yet"); f.lists.size == 1 -> tr("1 wishlist"); else -> tr("%d wishlists", f.lists.size) }
    RowItem(name, Modifier.foldsFrom(fold), i = i, lead = { Face(Friends.photos[f.id], name) }, onHold = { fold.toggle() }, label = tr("Open"),
        under = { Small(line, Modifier.padding(top = 2.dp), color = if (fresh > 0) ink.accent else ink.muted, weight = if (fresh > 0) W6 else W4) },
        end = { Few(pics(f.lists.mapNotNull { FriendCache.loaded[it.code] })) }, onTap = onTap)
    Fold(fold, personChoices(f, m, chat = true), 250.dp, head = { PersonHead(f) })
}

/** The bell and your profile, at the top of a tab. */
@Composable
internal fun TabTop(a: AppState, title: String? = null) = Row(Modifier.fillMaxWidth().padding(top = 6.dp, bottom = if (title == null) 2.dp else 10.dp), verticalAlignment = Alignment.CenterVertically) {
    if (title != null) Title(title, Modifier.weight(1f), size = 28f) else Spacer(Modifier.weight(1f))
    IconTap(Icons.bell, if (Notifications.unread) tr("Notifications, something new") else tr("Notifications"), dot = Notifications.unread) { a.nav.openOnTop(Route.NOTES) }
    Box(Modifier.size(48.dp).clip(CircleShape).tap { a.nav.openOnTop(Route.PROFILE) }.semantics { contentDescription = tr("Your profile") }, contentAlignment = Alignment.Center) { Face(Friends.myPhoto, Shared.lastName, 36.dp, me = true) }
}
