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


/* A wishlist group's sheets: invite, connect another wishlist, settings, leave, new and join. */

/** What is open on a group's page: [at] "invite", "change", "set" or "leave". */
@Composable
internal fun GroupSheets(a: AppState, g: Group, at: String?, snack: SnackbarHostState, model: GroupModel, onBack: () -> Unit, go: (String?) -> Unit) {
    val ctx = LocalContext.current
    val say: (String) -> Unit = { a.scope.launch { snack.showToast(it) } }
    when (at) {
        "invite" -> InviteSheet(tr("Invite to %s", g.name), g.members.map { it.id }.toSet(), g.invited, tr("Join my wishlist group “%s”:", g.name), Groups.link(g.link), { model.clearUnsent(g.id); go(null) }, snack) { id ->
            Groups.group(g.id)?.let { model.invite(it, listOf(id)); true } ?: false
        }
        "change" -> ChangeConnected(Groups.myListId(ctx, g), groupSees, g.name, { go(null) }) { id -> model.setList(g.id, id); say(tr("“%s” is connected to the group", Repo.mineName(id))) }
        "set" -> GroupSettings(a, g, snack, model, { go(null) }) { go(null); onBack() }
        "leave" -> {
            val others = g.members.filter { it.id != Groups.myId(ctx) }
            val boss = Groups.isOrganiser(ctx, g)
            if (boss && others.isEmpty()) DeleteGroup(g, a, snack, model, { go(null) }) { go(null); onBack() }
            else LeaveSheet(
                tr("Leave %s?", g.name), tr("Your wishlist stays yours."), if (boss) tr("Who will manage the group?") else null,
                others.map { Triple(it.id, it.name, Groups.faceOf(ctx, it)) }, { go(null) }
            ) { next ->
                model.leave(g.id, next)
                go(null); onBack()
                say(others.firstOrNull { it.id == next }?.let { tr("You left the group. %s manages it now", it.name.ifBlank { tr("Someone") }) } ?: tr("You left the group"))
            }
        }
    }
}

/** Leaving: who manages it after you ([pick]: the question, null when you don't manage it). */
@Composable
internal fun LeaveSheet(title: String, text: String, pick: String?, others: List<Triple<String, String, String?>>, onClose: () -> Unit, leave: suspend (String?) -> Unit) {
    val scope = rememberCoroutineScope()
    var next by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf(false) }
    Sheet(onClose, title, pinned = { st ->
        if (wrong) Wrong(noLuck)
        BigButton(tr("Leave"), danger = true, enabled = pick == null || next != null, busy = busy) {
            busy = true; wrong = false
            scope.launch { try { leave(next) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; wrong = true }; busy = false }
        }
        PlainButton(tr("Cancel"), Modifier.padding(top = 2.dp)) { st.close() }
    }) {
        Small(text, size = 15f)
        if (pick != null) { Head(pick, size = 16f); WhoNext(others, next) { next = it } }
    }
}

@Composable
private fun DeleteGroup(g: Group, a: AppState, snack: SnackbarHostState, model: GroupModel, onNo: () -> Unit, onGone: () -> Unit) =
    Ask(tr("Delete “%s”?", g.name), tr("The group is deleted for everyone. Nobody loses their wishlist."), tr("Delete"), onNo = onNo) {
        a.scope.launch {
            try { model.delete(g.id); onGone(); snack.showToast(tr("Group deleted")) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; onNo(); snack.showToast(noLuck) }
        }
    }

/** A name that saves itself while you type; [save] runs when it changed and isn't empty. */
@Composable
internal fun SelfSaving(value: String, saved: String, save: suspend (String) -> Unit) {
    val app = LocalApp.current
    val now by rememberUpdatedState(value)
    val was by rememberUpdatedState(saved)
    val keep by rememberUpdatedState(save)
    LaunchedEffect(value) { delay(900); if (now.trim() != was) keep(now.trim()) }
    DisposableEffect(Unit) { onDispose { if (now.trim() != was) app.scope.launch { keep(now.trim()) } } }
}

@Composable
private fun GroupSettings(a: AppState, g: Group, snack: SnackbarHostState, model: GroupModel, onClose: () -> Unit, onGone: () -> Unit) {
    val ctx = LocalContext.current
    val me = Groups.myId(ctx)
    var name by remember { mutableStateOf(g.name) }
    var saved by remember { mutableStateOf(g.name) }
    var any by remember { mutableStateOf(g.inviteAll) }
    var link by remember { mutableStateOf(false) }
    var gone by remember { mutableStateOf(false) }
    Sheet(onClose, tr("Group settings")) {
        SharedCover(Groups.photos[g.id].orEmpty(), groupPics(g), snack) { model.setPhoto(g.id, it, HeroEdit(), COVER_SHAPE) }
        BigField(name, { name = it.take(60) }, tr("Name of the group"), Modifier.padding(top = 10.dp), size = 22f, error = if (name.isBlank()) tr("A group needs a name, so the old one stays.") else null)
        SelfSaving(name, saved) { n -> if (n.isNotBlank()) try { model.saveSettings(g.id, n, any); saved = n } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; snack.showToast(noLuck) } }
        val people = g.members.filter { it.id != me && it.id !in Leaving.ids }
        if (people.isNotEmpty()) Head(tr("People"), size = 16f)
        people.forEachIndexed { i, m ->
            RowItem(m.name.ifBlank { tr("Someone") }, i = i, minHeight = 62.dp, lead = { Face(Groups.faceOf(ctx, m), m.name, 44.dp) }, end = { Pill(tr("Remove"), over = true) { takeOut(a, snack, m, model, g.id) } }, onTap = null)
        }
        Gap(8.dp)
        SwitchLine(tr("Everyone in the group can invite people"), any) { on ->
            any = on
            a.scope.launch { try { model.saveSettings(g.id, saved, on) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; any = !on; snack.showToast(noLuck) } }
        }
        ValueLine(tr("Replace invite link")) { link = true }
        ValueLine(tr("Delete group"), danger = true) { gone = true }
    }
    if (link) Ask(tr("Replace the invite link?"), tr("The old link stops working. Everyone stays in the group."), tr("Replace"), danger = false, onNo = { link = false }) {
        link = false
        a.scope.launch { snack.showToast(try { model.newLink(g.id); tr("Invite link replaced") } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; noLuck }) }
    }
    if (gone) DeleteGroup(g, a, snack, model, { gone = false }) { gone = false; onGone() }
}

/** Off the page at once; the group hears it when Undo has passed. */
private fun takeOut(a: AppState, snack: SnackbarHostState, m: GroupMember, model: GroupModel, gid: String) {
    Leaving.ids = Leaving.ids + m.id
    a.scope.launch {
        try {
            if (snack.showToast(tr("%s was removed from the group", m.name.ifBlank { tr("Someone") }), tr("Undo")) != SnackbarResult.ActionPerformed) model.remove(gid, m.id)
        } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; snack.showToast(tr("Couldn’t remove %s. Check your connection.", m.name.ifBlank { tr("Someone") })) }
        finally { Leaving.ids = Leaving.ids - m.id }
    }
}

/** A group without its own photo shows the newest wish of up to three people. */
internal fun groupPics(g: Group): List<String> = g.members.mapNotNull { it.list?.image?.takeIf { u -> u.isNotBlank() } }.distinct().take(3)

/** "New wishlist group": a name, friends, and your wishlist, on one sheet. */
@Composable
internal fun NewGroup(a: AppState, snack: SnackbarHostState, onClose: () -> Unit) {
    val model = rememberGroup()
    NewShared(
        tr("New wishlist group"), tr("Everyone connects one wishlist, so you can see what to give each other."), tr("Family, Book club…"), groupSees, onClose, {}
    ) { name, list, friends ->
        val gid = model.create(name, list)
        if (friends.isNotEmpty()) model.inviteNew(gid, friends)
        val invite = friends.isEmpty();
        { a.openWishGroup(gid, invite = invite); a.scope.launch { snack.showToast(tr("Group created")) } }
    }
}

/** The form for a new group or gift exchange; [fields] are its own. [make] makes it and says what happens after. */
@Composable
internal fun NewShared(
    title: String, about: String, hint: String, note: String, onClose: () -> Unit, fields: @Composable () -> Unit, wrongField: () -> Boolean = { false },
    make: suspend (String, String, List<String>) -> (() -> Unit)
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = rememberConnecting()
    var name by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf<String?>(null) }
    var failed by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var chosen by remember { mutableStateOf(listOf<String>()) }
    var choosing by remember { mutableStateOf(false) }
    Friends.load(ctx)
    LaunchedEffect(Unit) { try { Friends.refresh(ctx) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e } }
    val friends = friendsByRecent(Friends.state?.friends.orEmpty(), Chat.conversations)
    fun go(st: SheetState) {
        if (name.isBlank()) { wrong = tr("Give it a name"); return }
        if (wrongField()) return
        NameGate.ensure {
            busy = true; failed = false
            scope.launch {
                try { val after = make(name.trim(), c.take(ctx, name.trim()), chosen); c.done(ctx); st.unsaved = false; onClose(); after() }
                catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; failed = true }
                busy = false
            }
        }
    }
    Sheet(onClose, full = true, title = if (choosing) null else title, pinned = { st ->
        if (failed) Wrong(tr("Couldn’t make it. Check your connection and try again."))
        if (choosing) BigButton(tr("Done")) { choosing = false } else BigButton(tr("Create"), busy = busy) { go(st) }
    }) { st ->
        SideEffect { st.unsaved = !busy && (name.isNotBlank() || chosen.isNotEmpty()) }
        BackHandler(choosing) { choosing = false }
        if (choosing) {
            Step(tr("Connected wishlist")) { choosing = false }
            ConnectChoice(c, name.ifBlank { tr("New wishlist") })
            Small(note, Modifier.padding(top = 8.dp))
            return@Sheet
        }
        Small(about, size = 15f)
        val f = remember { androidx.compose.ui.focus.FocusRequester() }
        FocusSoon(f, name.isEmpty())
        BigField(name, { name = it.take(60); wrong = null }, hint, Modifier.padding(top = 10.dp), error = wrong, focus = f, onDone = { go(st) })
        fields()
        if (friends.isNotEmpty()) {
            Head(tr("Invite friends"), size = 16f)
            FacesToTap(friends, chosen) { p -> chosen = if (p.id in chosen) chosen - p.id else chosen + p.id }
        } else Small(tr("You get a link to invite people after this."), Modifier.padding(top = 14.dp), size = 15f)
        Gap(8.dp)
        ValueLine(tr("Connected wishlist"), connectedName(c)) { choosing = true }
    }
}

/** Joining a group from a link or an invitation; already in it: it opens. */
@Composable
internal fun JoinGroup(a: AppState, link: String?, gid: String?, snack: SnackbarHostState, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val model = rememberGroup()
    val invite = Groups.invites.firstOrNull { it.group == gid }
    var preview by remember { mutableStateOf<GroupPreview?>(null) }
    var state by remember { mutableStateOf("loading") }
    var tick by remember { mutableIntStateOf(0) }
    fun open(id: String) { onClose(); a.openWishGroup(id) }
    LaunchedEffect(tick) {
        state = "loading"
        // Offline is not the same as an invitation that is gone.
        val reached = try { Groups.refresh(ctx); true } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; false }
        Groups.groups.firstOrNull { it.id == gid || (link != null && it.link == link) }?.let { open(it.id); return@LaunchedEffect }
        state = try {
            if (link != null) { preview = Groups.preview(link); if (preview == null) "gone" else "ok" } else if (Groups.invites.any { it.group == gid }) "ok" else if (reached) "gone" else "offline"
        } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; "offline" }
        preview?.let { p -> if (Groups.group(p.id) != null) open(p.id) }
    }
    if (state != "ok") { JoinWait(state, { tick++ }, onClose); return }
    val name = preview?.name ?: invite?.name.orEmpty()
    val n = preview?.count ?: invite?.count ?: 0
    val by = (invite?.byName ?: preview?.organiser).orEmpty()
    val first = if (by.isBlank()) "" else if (invite != null) tr("%s invited you.", by) + " " else tr("%s manages this group.", by) + " "
    JoinSheet(name, first + (if (n == 1) tr("1 person is in it.") else tr("%d people are in it.", n)), groupSees, if (invite != null) ({ onClose(); a.scope.launch { model.decline(invite.group) } }) else null, onClose) { list ->
        val id = model.join(link, if (link == null) gid else null, list)
        if (id == null) tr("This invitation doesn’t work any more. Ask for a new one.")
        else { onClose(); a.openWishGroup(id); a.scope.launch { snack.showToast(tr("You joined %s", name)) }; null }
    }
}
