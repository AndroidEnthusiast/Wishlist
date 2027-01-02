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
import androidx.compose.foundation.selection.selectableGroup
import com.wishlist.app.ListVisibility

/* Connecting one of your wishlists to a wishlist group or a gift exchange, and inviting people to one of them. */

/** Which wishlist you connect: one of your own ([id]), or a new one (null) with its [name]. */
@Stable
internal class Connecting(first: String?) {
    var id by mutableStateOf(first)
    var name by mutableStateOf("")
    private var made = false
    /** The wishlist's id; a new one is made now (once, also when joining has to be tried again), called [otherwise] without a name. */
    fun take(ctx: android.content.Context, otherwise: String): String = id ?: Repo.createMine(ctx, name.trim().ifBlank { otherwise }, "").also { id = it; made = true }
    /** After it is connected: a new wishlist is for your friends, like every new wishlist. */
    suspend fun done(ctx: android.content.Context) { val i = id ?: return; if (made) try { ListVisibility.set(ctx, i, Who.FRIENDS) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e } }
}

@Composable
internal fun rememberConnecting(): Connecting {
    val ctx = LocalContext.current
    return remember { Connecting(Repo.allMine(ctx).let { l -> l.maxByOrNull { Repo.recent["m:" + it.id] ?: 0L }?.id }) }
}

/** The line with the wishlist's name in a "New …" form. */
@Composable
internal fun connectedName(c: Connecting): String = c.id?.let { Repo.mineName(it) } ?: c.name.ifBlank { tr("New wishlist") }

/** Your own wishlists to choose from, and a new one. [now]: the one that is connected already. */
@Composable
internal fun ConnectList(now: String?, fresh: Boolean, modifier: Modifier = Modifier, onPick: (String?) -> Unit) {
    val ctx = LocalContext.current
    val lists = remember(Repo.mineVersion, Repo.mineIds) { Repo.allMine(ctx) }
    Column(modifier.selectableGroup()) {
        lists.forEachIndexed { i, d ->
            val n = d.wishes.count { it.bin == 0L && !it.got }
            val on = !fresh && now == d.id
            RowItem(Repo.mineName(d.id), sub = if (n == 0) tr("No wishes yet") else wishesLabel(n), i = i, max = 2, minHeight = 62.dp, modifier = Modifier.semanticsSelected(on), end = { Ticked(on) }) { onPick(d.id) }
        }
        RowItem(tr("New wishlist"), sub = tr("Empty, ready for your wishes"), i = lists.size, minHeight = 62.dp, modifier = Modifier.semanticsSelected(fresh), end = { Ticked(fresh) }) { onPick(null) }
    }
}

@Composable
internal fun Ticked(on: Boolean) = Box(Modifier.size(24.dp)) { if (on) Pic(Icons.check, size = 24.dp, tint = if (ink.chaos) ink.ink else ink.accent) }

/** The list and, for a new wishlist, its name. */
@Composable
internal fun ConnectChoice(c: Connecting, hint: String) {
    ConnectList(c.id, c.id == null) { c.id = it }
    if (c.id == null) Box1(c.name, { c.name = it.take(60) }, hint, Modifier.padding(top = 6.dp), label = tr("Name of the new wishlist"))
}

internal val groupSees get() = tr("Everyone in the group can see this wishlist. Your private wishes stay hidden.")
internal val giverSees get() = tr("Only the person buying for you can see this wishlist. Your private wishes stay hidden.")
internal val noLuck get() = tr("Couldn’t do that. Check your connection.")

/** Joining: who invited you to what, then the wishlist you connect. [join] gives an error to show, or null. */
@Composable
internal fun JoinSheet(name: String, about: String, note: String, onNo: (() -> Unit)?, onClose: () -> Unit, join: suspend (String) -> String?) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = rememberConnecting()
    val app = LocalApp.current
    var busy by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf<String?>(null) }
    Sheet(onClose, tr("Join %s", name), pinned = {
        wrong?.let { Wrong(it) }
        BigButton(tr("Join"), busy = busy) {
            busy = true; wrong = null
            scope.launch {
                wrong = try { join(c.take(ctx, name)).also { if (it == null) app.scope.launch { c.done(ctx) } } } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; tr("Couldn’t join. Check your connection and try again.") }
                busy = false
            }
        }
        if (onNo != null) PlainButton(tr("Decline"), Modifier.padding(top = 2.dp), onTap = onNo)
    }) {
        Small(about, size = 15f)
        Head(tr("Choose the wishlist to connect"), size = 16f)
        ConnectChoice(c, name)
        Small(note, Modifier.padding(top = 8.dp, bottom = 10.dp))
    }
}

/** An invitation that is still loading, doesn't work any more, or can't be reached ([state]). */
@Composable
internal fun JoinWait(state: String, onAgain: () -> Unit, onClose: () -> Unit) = Sheet(onClose) {
    when (state) {
        "loading" -> Box(Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) { Spinner(30.dp) }
        "gone" -> { Title(tr("This invitation doesn’t work any more"), size = 22f); Small(tr("Ask for a new one."), Modifier.padding(top = 6.dp), size = 15f); BigButton(tr("Close"), Modifier.padding(top = 18.dp)) { onClose() } }
        "missing" -> { Title(notYet(), size = 20f); BigButton(tr("Close"), Modifier.padding(top = 18.dp)) { onClose() } }
        else -> { Title(tr("Couldn’t open the invitation"), size = 22f); Small(tr("Check your connection and try again."), Modifier.padding(top = 6.dp), size = 15f); BigButton(tr("Try again"), Modifier.padding(top = 18.dp), onTap = onAgain) }
    }
}

/** "Change your connected wishlist": a tap connects it at once. */
@Composable
internal fun ChangeConnected(now: String?, note: String, otherwise: String, onClose: () -> Unit, connect: suspend (String) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val c = remember { Connecting(now) }
    var fresh by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf(false) }
    Sheet(onClose, tr("Change your connected wishlist")) { st ->
        fun go() {
            if (busy) return
            busy = true; wrong = false
            scope.launch {
                try { connect(c.take(ctx, otherwise)); c.done(ctx); st.close() } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; wrong = true }
                busy = false
            }
        }
        ConnectList(if (busy) c.id else now, fresh) { id -> if (!busy) { c.id = id; fresh = id == null; if (id != null && id != now) go() else if (id != null) st.close() } }
        if (fresh) {
            Box1(c.name, { c.name = it.take(60) }, otherwise, Modifier.padding(top = 6.dp), label = tr("Name of the new wishlist"))
            BigButton(tr("Connect"), Modifier.padding(top = 12.dp), busy = busy) { go() }
        }
        if (wrong) Wrong(noLuck)
        Small(note, Modifier.padding(top = 8.dp))
    }
}

/** At the bottom of a group or gift exchange: which wishlist of yours is connected. */
@Composable
internal fun ConnectedLine(name: String?, onChange: () -> Unit) {
    val k = ink
    Column(Modifier.padding(top = 26.dp)) {
        if (!k.chaos) Box(Modifier.fillMaxWidth().height(1.dp).background(k.line))
        Row(Modifier.fillMaxWidth().padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) {
                Small(tr("Your connected wishlist"))
                Name(name ?: tr("None yet"), size = 17f, max = 2, color = if (name == null) k.danger else k.ink)
            }
            Pill(if (name == null) tr("Choose") else tr("Change"), onTap = onChange)
        }
    }
}

/** Friends to invite one by one, and the link for everyone else. [invite] is false when it couldn't be sent. */
@Composable
internal fun InviteSheet(title: String, inIt: Set<String>, invited: Set<String>, words: String, link: String, onClose: () -> Unit, snack: SnackbarHostState, invite: suspend (String) -> Boolean) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val app = LocalApp.current
    val friends = friendsByRecent(Friends.state?.friends.orEmpty(), Chat.conversations).filter { it.id !in inIt }
    var asked by remember { mutableStateOf(setOf<String>()) }
    var busy by remember { mutableStateOf(setOf<String>()) }
    var wrong by remember { mutableStateOf<String?>(null) }
    Sheet(onClose, title) { st ->
        friends.forEachIndexed { i, p ->
            val name = p.name.ifBlank { tr("Someone") }
            val on = p.id in invited || p.id in asked
            RowItem(name, i = i, minHeight = 62.dp, lead = { Face(Friends.photos[p.id], p.name, 44.dp) }, end = {
                if (p.id in busy) Spinner(20.dp) else if (on) Small(tr("Invited"), size = 15f)
                else Pill(tr("Invite"), over = true) {
                    busy = busy + p.id; wrong = null
                    scope.launch {
                        val ok = try { invite(p.id) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; false }
                        busy = busy - p.id
                        if (ok) asked = asked + p.id else wrong = tr("Couldn’t invite %s. Check your connection.", name)
                    }
                }
            }, onTap = null)
        }
        if (friends.isEmpty() && !Friends.state?.friends.isNullOrEmpty()) Small(tr("All your friends are in it."), size = 15f)
        wrong?.let { Wrong(it) }
        Head(tr("Invite with a link"), size = 16f)
        Small(tr("Anyone with this link can join, even without the app."), size = 14.5f)
        Two(Modifier.padding(top = 12.dp),
            a = { m -> BigButton(tr("Copy link"), m, Icons.link, soft = true) { NameGate.ensure { st.close(); app.scope.launch { copyLink(ctx, link, snack) } } } },
            b = { m -> BigButton(tr("Share"), m, Icons.share, soft = true) { NameGate.ensure { sendText(ctx, words + " " + link); st.close() } } })
    }
}

/** The cover in a settings sheet, with "Change cover photo" in its middle; [pics]: what shows without a photo. */
@Composable
internal fun CoverInMiddle(own: String, pics: List<String>, busy: Boolean, onTap: () -> Unit) {
    val k = ink
    Box(Modifier.fillMaxWidth().padding(top = 4.dp).tap(label = tr("Change cover photo"), onTap = onTap), contentAlignment = Alignment.Center) {
        Cover(pics, own = own, height = 168.dp, first = 22.dp, rest = 16.dp)
        Row(Modifier.block(k, round(20.dp), k.raised, 4.dp).heightIn(min = 40.dp).padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (busy) Spinner(18.dp) else Pic(Icons.photo, size = 18.dp)
            Words(tr("Change cover photo"), size = 14.5f, weight = W6)
        }
    }
}

/** The photo of a group or gift exchange: choose, move, save; or take it away. [save] null: no photo any more. */
@Composable
internal fun SharedCover(own: String, pics: List<String>, snack: SnackbarHostState, save: suspend (String?) -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var moving by remember { mutableStateOf<String?>(null) }
    val f = rememberFold()
    val pick = rememberPhotoPick { if (it == null) scope.launch { snack.showToast(tr("Couldn’t use that photo. Try another one.")) } else moving = it }
    fun put(src: String?) {
        busy = true
        scope.launch {
            try { save(src) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; snack.showToast(noLuck) }
            busy = false
            if (src != null) ImageStore.delete(ctx, src)
        }
    }
    Box(Modifier.foldsFrom(f)) { CoverInMiddle(own, pics, busy) { if (!busy) f.toggle() } }
    Fold(f, listOfNotNull(
        Choice(tr("Choose a photo"), Icons.photo) { pick.choose() }, Choice(tr("Take a photo"), Icons.camera) { pick.take() },
        if (own.isNotBlank()) Choice(tr("Remove photo"), Icons.bin, danger = true, line = true) { put(null) } else null
    ))
    moving?.let { src -> PhotoEditor(src, PhotoFor.COVER, onCancel = { moving = null; ImageStore.delete(ctx, src) }) { out -> moving = null; if (out != src) ImageStore.delete(ctx, src); put(out) } }
}

/** The height of a cover for its width (the photo is already cut like this). */
internal const val COVER_SHAPE = 300f / 158f

/** Choosing who manages it next: faces with a tick. */
@Composable
internal fun WhoNext(people: List<Triple<String, String, String?>>, chosen: String?, onPick: (String) -> Unit) = Column(Modifier.selectableGroup()) {
    people.forEachIndexed { i, (id, name, photo) ->
        RowItem(name.ifBlank { tr("Someone") }, i = i, minHeight = 60.dp, modifier = Modifier.semanticsSelected(chosen == id), lead = { Face(photo, name, 42.dp) }, end = { Ticked(chosen == id) }) { onPick(id) }
    }
}
