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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items

/* Messages (owner, 2 January 2027: "the calm list, with all chats in it"): friends and the nameless chats of gift exchanges. */

/** The last thing said in a gift exchange's nameless chats, for Messages: kept per "exchange:side". */
internal object NamelessTalks {
    var last by mutableStateOf<Map<String, GxMsg>>(emptyMap())
    suspend fun refresh(c: android.content.Context) {
        Exchanges.load(c)
        for (x in Exchanges.list.filter { it.drawn }) for (side in listOf("santa", "giftee")) {
            if (side == "giftee" && !x.me.seen) continue
            val k = x.id + ":" + side
            Exchanges.chat(c, x.id, side, last[k]?.id ?: 0L).lastOrNull()?.let { last = last + (k to it) }
        }
    }
}

/** When a message of a nameless chat was sent, in milliseconds (the server sends it as text). */
internal fun timeOf(s: String): Long = try { java.time.OffsetDateTime.parse(s.replace(' ', 'T')).toInstant().toEpochMilli() } catch (_: java.time.DateTimeException) { try { java.time.Instant.parse(s).toEpochMilli() } catch (_: java.time.DateTimeException) { 0L } }

/** One row of Messages. */
internal class Talk(val key: String, val name: String, val line: String, val at: Long, val unread: Int, val photo: String? = null, val pic: String = "", val nameless: Boolean = false)

/** Every chat, newest first. */
internal fun talks(c: android.content.Context, chats: List<Conversation>, exchanges: List<Exchange>, last: Map<String, GxMsg>): List<Talk> = (
    chats.map { v ->
        val m = v.last
        Talk(v.id, v.name.ifBlank { tr("Someone") }, if (m == null) "" else if (m.mine && m.content.kind != "text") lineOf(m) else if (m.mine) tr("You: %s", Chat.preview(m.content)) else Chat.preview(m.content), m?.at ?: 0L, v.unread, Friends.photos[v.id],
            if (m?.content?.kind == "wish") m.content.img else "")
    } + exchanges.flatMap { x ->
        listOf("santa" to x.me.unreadSanta, "giftee" to x.me.unreadGiftee).mapNotNull { (side, n) ->
            val m = last[x.id + ":" + side] ?: return@mapNotNull null
            Talk("gx:" + x.id + ":" + side, if (side == "santa") tr("The person buying for you") else tr("The person you’re buying for"), if (m.mine) tr("You: %s", m.body) else m.body, timeOf(m.at), n, nameless = true)
        }
    }).sortedByDescending { it.at }

private fun lineOf(m: ChatMessage) = when (m.content.kind) { "wish" -> tr("You sent a wish"); "photo" -> tr("You sent a photo"); "list" -> tr("You sent a wishlist"); "group", "exchange", "giftlist" -> tr("You sent an invitation"); else -> tr("You: %s", Chat.preview(m.content)) }

/** The Messages tab: all chats, or the one that is open. */
@Composable
internal fun MessagesPage(a: AppState, snack: SnackbarHostState) {
    val places = LocalPlaces.current
    val open = places.chat
    if (open == null) { BackHandler { a.goHome() }; AllTalks(a, snack); return }
    val back = { places.chat = null }
    BackHandler(onBack = back)
    key(open) { if (open.startsWith("gx:")) NamelessChat(open.removePrefix("gx:").substringBeforeLast(':'), open.substringAfterLast(':'), snack, back) else FriendChat(open, snack, back) }
}

@Composable
private fun AllTalks(a: AppState, snack: SnackbarHostState) {
    val places = LocalPlaces.current
    val ctx = LocalContext.current
    Friends.load(ctx)
    var loaded by remember { mutableStateOf(Chat.conversations.isNotEmpty()) }
    var problem by remember { mutableStateOf(false) }
    var tick by remember { mutableIntStateOf(0) }
    var starting by remember { mutableStateOf(false) }
    LaunchedEffect(tick) {
        Live.follow(Chat.liveTopic(ctx), 8000) {
            problem = try { Chat.refresh(ctx); false } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; true }
            loaded = true
            try { NamelessTalks.refresh(ctx) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e }
        }
    }
    val list = talks(ctx, Chat.conversations, Exchanges.list, NamelessTalks.last)
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(start = 20.dp, end = 20.dp, bottom = UnderBar)) {
        item(key = "top") {
            TabTop(a)
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                Title(tr("Messages"), Modifier.weight(1f), size = 28f)
                if (list.isNotEmpty()) Pill(tr("New chat"), icon = Icons.plus) { starting = true }
            }
            when {
                list.isNotEmpty() -> Unit
                problem && Chat.conversations.isEmpty() && Friends.hasProfile(ctx) -> Empty(Icons.offline, tr("Couldn’t load your messages"), tr("Check your connection and try again."), button = tr("Try again")) { tick++ }
                !loaded && Friends.hasProfile(ctx) -> Box(Modifier.fillMaxWidth().padding(top = 90.dp), contentAlignment = Alignment.Center) { Spinner(30.dp) }
                else -> Empty(null, tr("No chats yet"), tr("Ask a friend about a wish, or just say hello."), button = tr("New chat"), top = { Faces(listOf(null to " ", null to "  a", null to " b"), 62.dp) }) { starting = true }
            }
        }
        items(list, key = { it.key }) { t -> TalkRow(t, list.indexOf(t)) { places.chat = t.key } }
    }
    if (starting) NewChat { id -> starting = false; if (id != null) places.chat = id }
}

@Composable
private fun TalkRow(t: Talk, i: Int, onTap: () -> Unit) {
    val k = ink
    val new = t.unread > 0
    RowItem(t.name, i = i, minHeight = 78.dp, lead = { if (t.nameless) Face(null, "?") else Face(t.photo, t.name) }, under = {
        if (t.line.isNotEmpty()) Small(t.line, Modifier.padding(top = 2.dp), size = 15f, max = 1, color = if (new) k.ink else k.muted, weight = if (new) W6 else W4)
    }, end = {
        if (t.pic.isNotBlank()) Photo(t.pic, Modifier.size(42.dp, 46.dp), 12.dp, cut = true, line = 2.dp)
        Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
            if (t.at > 0) Small(chatDate(t.at), size = 13f, color = if (new) k.accent else k.muted)
            if (new) Box(Modifier.heightIn(min = 22.dp).widthIn(min = 22.dp).clip(CircleShape).background(if (k.chaos) Loud.hot else k.accent).padding(horizontal = 6.dp).semantics { contentDescription = tr("%d new", t.unread) }, contentAlignment = Alignment.Center) {
                Words(t.unread.toString(), size = 13f, weight = W7, color = if (k.chaos) Loud.ink else k.page, line = 1.2f)
            }
        }
    }, onTap = onTap)
}

/** "New chat": your friends, and adding one. */
@Composable
internal fun NewChat(onDone: (String?) -> Unit) {
    val go = LocalGo.current
    val friends = Friends.state?.friends.orEmpty().sortedBy { it.name.lowercase() }
    Sheet({ onDone(null) }, tr("New chat")) { st ->
        if (friends.isEmpty()) Small(tr("Add a friend first, then you can chat here."), Modifier.padding(bottom = 8.dp), size = 15.5f)
        friends.forEachIndexed { n, f -> RowItem(f.name.ifBlank { tr("Someone") }, i = n, minHeight = 62.dp, lead = { Face(Friends.photos[f.id], f.name, 44.dp) }) { onDone(f.id) } }
        ValueLine(tr("Add a friend"), icon = Icons.plus, more = false) { st.close(); go(Deep.FriendsTab) }
    }
}
