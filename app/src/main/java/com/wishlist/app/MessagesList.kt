package com.wishlist.app

import kotlinx.coroutines.launch
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.semantics.Role
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale



/*
 * Messages (2.98, owner): a list of conversations like WhatsApp (picture, name, last message, time, unread bubble,
 * newest on top, + to start a chat with a friend), and a conversation with bubbles, ticks (one sent, two read), wishes
 * as cards, and long press on your own message to delete it for both. Everything in the selected style. Encrypted
 * end to end (Chat.kt, ChatCrypto.kt). Split up in the rebuild (owner, 19 November 2026; MAP "How a screen is built"):
 * this file has the conversations; one chat is ChatScreen.kt with its state holder ChatModel.kt, its bubbles in
 * ChatBubbles.kt and the typing bar, wish picker and photos in ChatParts.kt.
 */

/** A speech bubble: the Messages icon, from the app's own icons (2.210); [filled] for the chosen tab. */
@Composable
fun ChatIcon(tint: Color, size: Dp = 24.dp, filled: Boolean = false) {
    Icon(if (filled) AppIcons.ChatFilled else AppIcons.Chat, null, tint = tint, modifier = Modifier.size(size))
}

/** A paper plane: send. */
@Composable
internal fun SendIcon(tint: Color) {
    Canvas(Modifier.size(22.dp)) {
        val u = size.width / 24f
        val p = Path().apply {
            moveTo(3f * u, 11f * u); lineTo(21f * u, 3f * u); lineTo(14f * u, 21f * u); lineTo(11f * u, 13f * u); close()
        }
        drawPath(p, tint)
    }
}

/** "14:05" today, "Yesterday", or "02-11-26". */
internal fun shortTime(t: Long): String {
    val now = Calendar.getInstance()
    val then = Calendar.getInstance().apply { timeInMillis = t }
    val sameDay = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) && now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    if (sameDay) return SimpleDateFormat("HH:mm", Locale.UK).format(Date(t))
    now.add(Calendar.DAY_OF_YEAR, -1)
    val yesterday = now.get(Calendar.YEAR) == then.get(Calendar.YEAR) && now.get(Calendar.DAY_OF_YEAR) == then.get(Calendar.DAY_OF_YEAR)
    return if (yesterday) tr("Yesterday") else SimpleDateFormat("dd-MM-yy", Locale.UK).format(Date(t))
}

internal fun dayLabel(t: Long): String {
    val s = shortTime(t)
    return if (s.contains(':')) tr("Today") else s
}

@Composable
fun MessagesScreen(snack: SnackbarHostState, onProfile: () -> Unit) {
    val places = LocalPlaces.current
    val peer = places.chat
    // The chat slides in over the list and back (Motion.kt); another chat straight from a notification fades through.
    // Back (the phone's, its swipe dragging the chat along) goes to the list.
    Moving(peer, depth = { if (it != null) 1 else 0 }, back = if (peer != null) Back<String?>(null) { places.chat = null } else null) { p ->
        if (p != null) ChatScreen(p, snack) else WithBar { ConversationList(snack, onProfile) }
    }
}

/** The time next to a chat in Quiet: "14:05", "Yesterday", "28 Nov", another year "28 Nov 2025" (owner, 23 December 2026). */
internal fun chatDate(t: Long, now: Long = System.currentTimeMillis()): String {
    fun day(at: Long) = java.time.Instant.ofEpochMilli(at).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
    val d = day(t)
    val today = day(now)
    return when {
        d == today -> SimpleDateFormat("HH:mm", Locale.UK).format(Date(t))
        d == today.minusDays(1) -> tr("Yesterday")
        else -> SimpleDateFormat(if (d.year == today.year) "d MMM" else "d MMM yyyy", Locale.UK).format(Date(t))
    }
}

/**
 * The list of chats in Quiet (big round, owner 5 December 2026): the screen top with the big title, the chats straight on
 * the page (owner, 23 December 2026: no boxes around people, no "1 chat"), and a pencil in the bar to start a chat ("Move it into the top bar": nothing floats over the rows).
 * Gen Z chaos keeps its list (old/MessagesList.kt).
 */
@Composable
private fun ConversationList(snack: SnackbarHostState, onProfile: () -> Unit) {
    if (LocalLook.current.design != "quiet") { com.wishlist.app.old.ConversationList(snack, onProfile); return }
    val places = LocalPlaces.current
    val go = LocalGo.current
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var problem by remember { mutableStateOf(false) }
    var loaded by remember { mutableStateOf(Chat.conversations.isNotEmpty()) }
    var picking by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    var nameGone by remember { mutableStateOf(false) }
    var barBottom by remember { mutableStateOf(0f) }
    Friends.load(ctx)
    // Live (ROADMAP S3.2, Live.kt): fetched again when a message comes or goes; without the live connection every
    // 8 seconds, as before.
    LaunchedEffect(Unit) {
        Live.follow(Chat.liveTopic(ctx), 8000) {
            problem = !refreshed(ctx)
            loaded = true
        }
    }
    val list = Chat.conversations
    val retry = androidx.compose.runtime.rememberCoroutineScope()
    Scaffold(
        containerColor = cs.background,
        topBar = {
            Box(Modifier.onGloballyPositioned { barBottom = it.boundsInRoot().bottom }) {
                ScreenTop(title = tr("Messages"), titleShown = if (nameGone) 1f else 0f, back = { MenuSlot(back = false) }) {
                    // Start a chat: only once there is one (before that, the empty page has the same as its button).
                    if (Config.enabled && list.isNotEmpty()) IconButton(onClick = { picking = true }) { Icon(AppIcons.Edit, tr("Start a chat")) }
                    ProfileButton(onProfile)
                }
            }
        },
        snackbarHost = { AppSnackbarHost(snack) }
    ) { pad ->
        LazyColumn(Modifier.padding(pad).fillMaxSize(), contentPadding = PaddingValues(bottom = 24.dp)) {
            item(key = "title") {
                Box(Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp)) {
                    BigTitle(tr("Messages"), "", null, null, emptyList(), barBottom) { nameGone = it }
                }
            }
            when {
                !Config.enabled || !Friends.hasProfile(ctx) && list.isEmpty() -> item(key = "empty") {
                    Empty(tr("Your chats with friends show up here. Add a friend to start."), fill = false) {
                        EmptyAction(tr("Add friends")) { go(Deep.FriendsAsLeft) }
                    }
                }
                list.isEmpty() && !loaded -> item(key = "waiting") { WaitingRows() }
                // With a next step (owner, 6 December 2026): Try again asks the server at once.
                list.isEmpty() && problem -> item(key = "problem") {
                    Empty(tr("Couldn’t reach the server. Check your connection."), fill = false) {
                        EmptyAction(tr("Try again")) {
                            retry.launch { problem = !refreshed(ctx) }
                        }
                    }
                }
                list.isEmpty() -> item(key = "empty") {
                    Empty(tr("No chats yet. Say hello to a friend."), fill = false) { EmptyAction(tr("Start a chat")) { picking = true } }
                }
                else -> {
                    items(list, key = { it.id }) { cv -> ConversationRow(cv) { places.chat = cv.id } }
                    item(key = "lock") {
                        Text(
                            tr("Messages are end-to-end encrypted: only you and your friend can read them."),
                            style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(start = 32.dp, end = 32.dp, top = 14.dp)
                        )
                    }
                }
            }
        }
    }
    if (picking) FriendPicker(onPick = { id -> picking = false; places.chat = id }, onClose = { picking = false })
}

/**
 * Your friends to start a chat with, in the app's picker sheet (big round, owner 5 December 2026; PickSheet.kt): one
 * white group of people. Kept on the phone, so it also opens offline (the chat then says it sends once you're back
 * online). No friends yet: says so, with "Add a friend". Gen Z chaos keeps its sheet (old/MessagesList.kt).
 */
@Composable
internal fun FriendPicker(onPick: (String) -> Unit, onClose: () -> Unit) {
    val go = LocalGo.current
    val friends = Friends.state?.friends.orEmpty().sortedBy { it.name.lowercase() }
    PickSheet(tr("Start a chat"), onClose, note = if (friends.isEmpty()) tr("No friends yet. Add a friend, then chat with them here.") else null) {
        if (friends.isEmpty()) Button(onClick = { onClose(); go(Deep.FriendsAsLeft) }, modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)) {
            Text(tr("Add a friend"))
        } else Column(Modifier.heightIn(max = 520.dp).verticalScroll(androidx.compose.foundation.rememberScrollState())) {
            SheetGroup(friends.map { f ->
                {
                    SheetRow(
                        { Avatar(Friends.photos[f.id], f.name, 32.dp, ring = Iconic.ringFor(f.id)) }, f.name.ifBlank { tr("Someone") },
                        { onPick(f.id) }, tile = false
                    )
                }
            })
        }
    }
}

/** Asks the server for the conversations; false when it couldn't be reached (the last list stays on screen). */
private suspend fun refreshed(ctx: android.content.Context): Boolean = try {
    Chat.refresh(ctx)
    true
} catch (e: Exception) {
    false
}

@Composable
private fun Empty(text: String, fill: Boolean = true, extra: @Composable () -> Unit = {}) {
    val look = LocalLook.current
    Column((if (fill) Modifier.fillMaxSize() else Modifier.fillMaxWidth()).padding(32.dp), verticalArrangement = Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        // Quiet (2.207): the icon in a soft circle of your colour, like every empty page.
        if (look.design == "quiet") Box(
            Modifier.size(88.dp).clip(CircleShape).background(look.scheme.primaryContainer), contentAlignment = Alignment.Center
        ) { ChatIcon(look.scheme.onPrimaryContainer, 40.dp) }
        else ChatIcon(look.textAccent, 56.dp)
        Text(
            text, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 16.dp)
        )
        extra()
    }
}

/** The one thing to do on an empty page: a filled button in every style (owner, 21 November 2026; EmptyState.kt). */
@Composable
private fun EmptyAction(label: String, onClick: () -> Unit) {
    Button(onClick = onClick, modifier = Modifier.padding(top = 16.dp)) { Text(label) }
}

/** One conversation, straight on the page: picture, name, last message, time and the unread count. */
@Composable
private fun ConversationRow(cv: Conversation, onOpen: () -> Unit) {
    val look = LocalLook.current
    val cs = MaterialTheme.colorScheme
    val unread = cv.unread > 0
    Row(
        Modifier.fillMaxWidth().heightIn(min = 76.dp).clickable(role = Role.Button, onClick = onOpen).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Avatar(Friends.photos[cv.id], cv.name, 56.dp, ring = Iconic.ringFor(cv.id))
        Column(Modifier.weight(1f).padding(start = 16.dp, end = 8.dp)) {
            Text(
                cv.name.ifBlank { tr("Someone") }, style = MaterialTheme.typography.bodyLarge, color = cs.onSurface,
                fontWeight = if (unread) FontWeight.Bold else FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis
            )
            cv.last?.let { m ->
                Text(
                    (if (m.mine) tr("You: ") else "") + Chat.preview(m.content), style = MaterialTheme.typography.bodySmall,
                    color = if (unread) cs.onSurface else cs.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis
                )
            }
        }
        Column(horizontalAlignment = Alignment.End) {
            cv.last?.let { Text(chatDate(it.at), style = MaterialTheme.typography.bodySmall, color = if (unread) cs.primary else cs.onSurfaceVariant) }
            if (unread) Box(
                Modifier.padding(top = 4.dp).heightIn(min = 22.dp).widthIn(min = 22.dp).clip(CircleShape).background(look.accent).padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center
            ) { Text(cv.unread.toString(), color = look.onAccent, style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold) }
        }
    }
}
