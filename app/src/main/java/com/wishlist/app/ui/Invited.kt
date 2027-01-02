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

import com.wishlist.app.ChatAboutFlow
import com.wishlist.app.ChatPeopleModel
import com.wishlist.app.GiftInviteState
import com.wishlist.app.SharedPeople
import com.wishlist.app.notYet
import com.wishlist.app.rememberGroup
import com.wishlist.app.rememberSharedList

/* Invitations to a shared wishlist (a link, or from a friend), taking your browser wishlist along, and choosing who to chat with about a wish. */

private val together get() = tr("Everyone on it can add wishes and reserve gifts.")

/** A link to a shared wishlist. */
@Composable
internal fun JoinShared(key: String, onJoined: (String) -> Unit, onClose: () -> Unit) {
    val model = rememberSharedList()
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var state by remember { mutableStateOf("loading") }
    var tick by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(tick) {
        state = "loading"
        state = try { val n = model.inviteName(key); name = n.orEmpty(); if (n == null) "gone" else "ok" } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; "offline" }
    }
    if (state != "ok") { JoinWait(state, { tick++ }, onClose); return }
    Sheet({ if (!busy) onClose() }, tr("Join “%s”?", name)) { st ->
        Small(together, Modifier.padding(bottom = 16.dp), size = 15.5f)
        wrong?.let { Wrong(it, Modifier.padding(bottom = 10.dp)) }
        BigButton(tr("Join"), busy = busy) {
            busy = true; wrong = null
            scope.launch {
                try { val l = model.join(key, Shared.lastName); if (l == null) state = "gone" else onJoined(l.code) }
                catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; wrong = tr("You haven’t joined yet. Check your connection and try again.") }
                busy = false
            }
        }
        if (!busy) PlainButton(tr("Not now")) { st.close() }
    }
}

/** An invitation from a friend: its photos, who is on it, Join or Decline. */
@Composable
internal fun JoinFromFriend(code: String, onJoined: (String) -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val s = remember { GiftInviteState(ctx, code, scope) }
    LaunchedEffect(s.attempt) { if (Shared.lists.any { it.code == code }) onJoined(code) else s.load() }
    val i = s.info
    if (s.state != "ok" || i == null) { JoinWait(s.state, { s.attempt++ }, onClose); return }
    val by = i.by.ifBlank { tr("Someone") }
    Sheet({ if (!s.busy) onClose() }) {
        if (i.images.isNotEmpty()) Cover(i.images, height = 170.dp, first = 22.dp, rest = 16.dp)
        Title(tr("%s invited you to “%s”", by, i.name), Modifier.padding(top = 16.dp), size = 23f)
        val n = if (i.count == 1) tr("1 wish") else tr("%d wishes", i.count)
        Small(if (i.givers.isEmpty()) n else n + " · " + tr("With %s", joinNames(if (i.givers.size > 3) i.givers.take(2) + tr("%d others", i.givers.size - 2) else i.givers)), Modifier.padding(top = 4.dp), size = 15.5f)
        Small(together, Modifier.padding(top = 10.dp, bottom = 16.dp), size = 15.5f, color = ink.ink)
        if (s.err.isNotEmpty()) Wrong(s.err, Modifier.padding(bottom = 10.dp))
        Two(Modifier, { m -> BigButton(tr("Join"), m, busy = s.busy) { s.join(onJoined) } }, { m -> BigButton(tr("Decline"), m, soft = true, enabled = !s.busy) { s.decline(onClose) } })
    }
}

/** "My link" of someone who used Wishlist in the browser, opened in the app. */
@Composable
internal fun BringFromBrowser(me: Triple<String, String, String>, snack: SnackbarHostState, onDone: (String?) -> Unit, onClose: () -> Unit) {
    val model = rememberGroup()
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf<String?>(null) }
    Sheet({ if (!busy) onClose() }, tr("Move your wishlist to the app?")) { st ->
        Small(tr("The wishlist you made in the browser, your wishlist groups and your reservations move to the app. Your browser link stops working."), Modifier.padding(bottom = 16.dp), size = 15.5f)
        wrong?.let { Wrong(it, Modifier.padding(bottom = 10.dp)) }
        BigButton(tr("Move to the app"), busy = busy) {
            busy = true; wrong = null
            scope.launch {
                try { val id = model.takeover(me.first, me.second, me.third); onDone(id); app.scope.launch { snack.showToast(tr("Your wishlist is in the app now")) } }
                catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; busy = false; wrong = tr("Nothing was moved. Check your connection, or the link was already used.") }
            }
        }
        if (!busy) PlainButton(tr("Not now")) { st.close() }
    }
}

/** Who on a shared wishlist to chat with about a wish; straight to the chat when there is one other person and you are friends. */
@Composable
internal fun ChatAbout(snack: SnackbarHostState, go: (Deep) -> Unit) {
    val (code, wish) = ChatAboutFlow.asking ?: return
    val list = Shared.lists.firstOrNull { it.code == code }
    if (list == null) { LaunchedEffect(code) { ChatAboutFlow.asking = null }; return }
    key(code, wish.id) { ChatWith(list, wish, snack, go) }
}

@Composable
private fun ChatWith(list: SharedList, wish: ChatWish, snack: SnackbarHostState, go: (Deep) -> Unit) {
    val ctx = LocalContext.current
    val k = ink
    val scope = rememberCoroutineScope()
    val m = remember { ChatPeopleModel(ctx, list, scope) }
    LaunchedEffect(Unit) { m.load() }
    fun chat(id: String) { ChatAboutFlow.asking = null; go(Deep.Chat(id, wish)) }
    val people = m.people
    val one = people?.let { SharedPeople.direct(it) }
    if (one != null) { LaunchedEffect(one) { chat(one) }; return }
    Sheet({ ChatAboutFlow.asking = null }, tr("Chat about this wish with")) {
        when {
            people == null && m.status == "loading" -> repeat(2) { Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(58.dp).waiting(it)) }
            people == null -> { Small(if (m.status == "old") notYet() else tr("Couldn’t load who is on this wishlist. Check your connection."), Modifier.padding(bottom = 16.dp), size = 15.5f); BigButton(tr("Try again")) { m.load() } }
            people.isEmpty() -> Small(tr("Nobody else on this wishlist has opened it in the app yet."), size = 15.5f)
            else -> people.forEachIndexed { i, p ->
                val name = p.name.ifBlank { tr("Someone") }
                val asked = p.friend == "asked" || p.id in m.sent
                RowItem(name, i = i, sub = if (p.isFriend) null else if (asked) tr("Friend request sent") else tr("You can chat once you’re friends"), minHeight = 62.dp, lead = { Face(Friends.photos[p.id], name, 44.dp) },
                    end = { if (!p.isFriend && !asked) Pill(tr("Add as friend")) { m.befriend(p, snack) } else if (p.isFriend) Pic(Icons.next, size = 18.dp, tint = k.muted) }, onTap = if (p.isFriend) ({ chat(p.id) }) else null)
            }
        }
    }
}
