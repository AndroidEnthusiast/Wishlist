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
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.ui.draw.alpha
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import java.io.File

/* A chat with a friend, and the nameless chats of a gift exchange (owner, 2 January 2027). */

@Composable
internal fun FriendChat(peer: String, snack: SnackbarHostState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val places = LocalPlaces.current
    val go = LocalGo.current
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val friend = Friends.state?.friends?.firstOrNull { it.id == peer }
    val name = friend?.name?.ifBlank { null } ?: Chat.conversations.firstOrNull { it.id == peer }?.name?.ifBlank { null } ?: tr("Someone")
    val chat = remember(peer) { ChatModel(ctx, peer, scope, snack) }
    val m = remember { PersonMenu() }
    DisposableEffect(peer) { ChatOnScreen.peer = peer; onDispose { if (ChatOnScreen.peer == peer) ChatOnScreen.peer = null } }
    LaunchedEffect(peer, places.chatAbout) { places.chatAbout?.let { chat.about = it; places.chatAbout = null } }
    LaunchedEffect(peer) { var round = 0; Live.follow(Chat.liveTopic(ctx), 3000) { live -> chat.refresh(live, round); round++ } }
    LaunchedEffect(chat.msgs) { chat.keep() }

    val list = rememberLazyListState(chat.shown.size.coerceAtLeast(0))
    val newest = chat.msgs.lastOrNull { !it.mine }?.id ?: 0L
    SeenAtEnd(list, newest, chat.seenUpTo) { chat.markSeen(newest) }
    val hold = rememberHold()
    var photo by remember { mutableStateOf<File?>(null) }
    val who = TalkWith(name, friend != null)
    val shown = chat.shown.map { x -> val r = chat.reacts[x.id]; x.copy(react = r?.first.orEmpty(), reactTheirs = r?.second.orEmpty()) }

    TalkFrame(
        list, shown.size, chat.placed, { chat.placed = true }, onBack,
        head = { ChatHead(Friends.photos[peer], name, null, if (friend != null) ({ go(Deep.Person(peer, fromChat = true)) }) else null) },
        more = listOfNotNull(
            if (friend != null) Choice(tr("%s’s page", name), Icons.people) { go(Deep.Person(peer, fromChat = true)) } else null,
            Choice(tr("Report"), Icons.flag, line = friend != null) { m.ask("report", peer) }, Choice(tr("Block"), Icons.block, danger = true) { m.ask("block", peer) }
        ),
        bar = { if (friend == null) Small(tr("You and %s are no longer friends, so you can’t send messages.", name), Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 14.dp), size = 15f, align = TextAlign.Center) else ChatBar(chat, name, snack) },
        first = { Lock(tr("Only you and %s can read this", name)) }, loading = chat.loading && shown.isEmpty()
    ) {
        val lastMine = shown.lastOrNull { it.mine }?.id
        items(shown.size, key = { shown[it].id }) { i ->
            val x = shown[i]
            MessageRow(x, shown.getOrNull(i - 1), shown.getOrNull(i + 1), x.id == lastMine, who, hold, if (friend != null && x.state.isEmpty()) ({ chat.replying = x }) else null, { photo = it }) { chat.retry(x) }
        }
    }
    val x = shown.firstOrNull { it.id == hold.key }
    if (hold.key != null && x == null) hold.drop() else if (x != null) MessageMenu(x, hold, who, onReact = { e -> chat.react(x, e.ifEmpty { x.react }) }, onReply = { chat.replying = x }, snack) {
        if (x.state.isNotEmpty()) chat.dropUnsent(x) else {
            chat.hidden = chat.hidden + x.id
            app.scope.launch { if (snack.showToast(tr("Deleted for both of you"), tr("Undo")) == SnackbarResult.ActionPerformed) chat.hidden = chat.hidden - x.id else chat.deleteNow(x) }
        }
    }
    PersonAsks(m, snack, onGone = onBack)
    photo?.let { FullPhoto(it, tr("Photo"), onClose = { photo = null }) }
}

/** A chat where one side has no name: [side] "santa" (who buys for you) or "giftee" (who you buy for). */
@Composable
internal fun NamelessChat(gx: String, side: String, snack: SnackbarHostState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val scope = rememberCoroutineScope()
    val ex = rememberExchange()
    val x = Exchanges.get(gx)
    val key = "$gx:$side"
    var msgs by remember { mutableStateOf<List<GxMsg>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var offline by remember { mutableStateOf(false) }
    var text by remember { mutableStateOf("") }
    var sending by remember { mutableStateOf(false) }
    var placed by remember { mutableStateOf(false) }
    DisposableEffect(key) { GxChatNav.open = key; onDispose { GxChatNav.open = null } }
    suspend fun load() { val got = Exchanges.chat(ctx, gx, side, msgs.lastOrNull()?.id ?: 0L); msgs = (msgs + got).distinctBy { it.id }; msgs.lastOrNull()?.let { NamelessTalks.last = NamelessTalks.last + (key to it) } }
    LaunchedEffect(key) {
        while (true) {
            offline = try { load(); msgs.lastOrNull { !it.mine }?.let { ex.seen(gx, side, it.id) }; false } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; true }
            loading = false
            delay(4000)
        }
    }
    val giftee = x?.me?.giftee
    val name = if (side == "giftee") giftee?.name?.ifBlank { null } ?: tr("Someone") else tr("The person buying for you")
    val list = rememberLazyListState()
    val shown = msgs.map { ChatMessage(it.id, it.mine, ChatContent(true, "text", it.body), timeOf(it.at), it.read) }
    val who = TalkWith(name, true, nameless = true)
    val hold = rememberHold()
    TalkFrame(
        list, shown.size, placed, { placed = true }, onBack,
        head = { ChatHead(if (side == "giftee") giftee?.let { Friends.photos[it.id] ?: Groups.faces[it.id] } else null, if (side == "giftee") name else "?", if (side == "giftee") tr("%s doesn’t see your name", name) else tr("You don’t know who this is"), null, if (side == "giftee") null else name) },
        more = listOf(Choice(tr("Open the gift exchange"), Icons.swap) { app.openExchange(gx) }),
        bar = {
            if (offline && !LocalOnline.current) Small(tr("You need a connection to send this message."), Modifier.padding(horizontal = 14.dp, vertical = 4.dp))
            TypeBar(text, { text = it.take(1000) }, tr("Message"), sending, ready = text.isNotBlank(), onPlus = null) {
                sending = true
                scope.launch {
                    try { if (ex.send(gx, side, text.trim())) { text = ""; load() } else snack.showToast(tr("This chat isn’t open any more.")) }
                    catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; snack.showToast(tr("Couldn’t send. Check your connection.")) }
                    sending = false
                }
            }
        },
        first = { if (side == "giftee" && shown.isEmpty() && !loading) Empty(Icons.chat, tr("Ask an anonymous question"), tr("Sizes, colours, anything. %s doesn’t see your name.", name)) }, loading = loading && shown.isEmpty()
    ) {
        val lastMine = shown.lastOrNull { it.mine }?.id
        items(shown.size, key = { shown[it].id }) { i -> MessageRow(shown[i], shown.getOrNull(i - 1), shown.getOrNull(i + 1), shown[i].id == lastMine, who, hold, null, {}) {} }
    }
    val held = shown.firstOrNull { it.id == hold.key }
    if (held != null) MessageMenu(held, hold, who, null, null, snack, null)
}

/** The bar at the top, the messages and the bar to type in. */
@Composable
private fun TalkFrame(
    list: LazyListState, count: Int, placed: Boolean, onPlaced: () -> Unit, onBack: () -> Unit, head: @Composable RowScope.() -> Unit, more: List<Choice>,
    bar: @Composable ColumnScope.() -> Unit, first: @Composable () -> Unit, loading: Boolean, rows: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    val k = ink
    LaunchedEffect(count) { if (count == 0) return@LaunchedEffect; if (!placed) { list.scrollToItem(count); onPlaced() } else list.animateScrollToItem(count) }
    Column(Modifier.fillMaxSize().imePadding()) {
        val f = rememberFold()
        Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 12.dp, top = 6.dp, bottom = 6.dp), verticalAlignment = Alignment.CenterVertically) {
            IconTap(Icons.back, tr("Back"), onTap = onBack)
            head()
            IconTap(Icons.more, tr("More options"), Modifier.foldsFrom(f)) { f.toggle() }
        }
        Fold(f, more, 250.dp)
        Box(Modifier.weight(1f).fillMaxWidth()) {
            if (loading) Box(Modifier.align(Alignment.Center)) { Spinner(30.dp) }
            else LazyColumn(Modifier.fillMaxSize().alpha(if (placed || count == 0) 1f else 0f), list, PaddingValues(horizontal = 16.dp, vertical = 10.dp), verticalArrangement = Arrangement.Bottom) { item(key = "first") { first() }; rows() }
        }
        Column(Modifier.fillMaxWidth().then(if (k.chaos) Modifier.background(k.ink).padding(top = 3.dp).background(k.page) else Modifier).padding(start = 12.dp, end = 12.dp, top = 8.dp, bottom = 10.dp).navigationBarsPadding(), content = bar)
    }
}

@Composable
private fun RowScope.ChatHead(photo: String?, name: String, sub: String?, onTap: (() -> Unit)?, shown: String? = null) =
    Row(Modifier.weight(1f).clip(RoundedCornerShape(16.dp)).then(if (onTap != null) Modifier.tap(label = tr("Open their page"), onTap = onTap) else Modifier).heightIn(min = 48.dp).padding(end = 6.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        Face(photo, name, 38.dp)
        Column { val n = shown ?: name; Title(n, size = if (n.length > 18) 15f else 18f, max = 1); if (sub != null) Small(sub, size = 13f, max = 1) }
    }

@Composable
private fun Lock(text: String) = Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically) {
    Pic(Icons.lock, size = 15.dp, tint = ink.muted); Small(text, size = 13f)
}

/** "Read" only once you have really looked: the app in front and the end of the chat on screen. */
@Composable
private fun SeenAtEnd(list: LazyListState, newest: Long, seen: Long, mark: suspend () -> Unit) {
    val owner = LocalContext.current as? LifecycleOwner
    var here by remember { mutableStateOf(owner?.lifecycle?.currentState?.isAtLeast(Lifecycle.State.RESUMED) ?: true) }
    DisposableEffect(owner) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) here = true else if (e == Lifecycle.Event.ON_PAUSE) here = false }
        owner?.lifecycle?.addObserver(o)
        onDispose { owner?.lifecycle?.removeObserver(o) }
    }
    val end by remember { derivedStateOf { list.layoutInfo.let { i -> i.totalItemsCount == 0 || (i.visibleItemsInfo.lastOrNull()?.index ?: -1) >= i.totalItemsCount - 1 } } }
    LaunchedEffect(here, end, newest) { if (!here || !end || newest <= seen) return@LaunchedEffect; delay(400); mark() }
}

/** Holding a message: five emojis, Reply, Copy text, and deleting your own. */
@Composable
private fun MessageMenu(m: ChatMessage, hold: HoldState, who: TalkWith, onReact: ((String) -> Unit)?, onReply: (() -> Unit)?, snack: SnackbarHostState, onDelete: (() -> Unit)?) {
    val app = LocalApp.current
    val clip = androidx.compose.ui.platform.LocalClipboardManager.current
    val here = m.state.isEmpty()
    HoldMenu(hold, listOfNotNull(
        if (onReply != null && who.canAnswer && here) Choice(tr("Reply"), Icons.reply, onTap = onReply) else null,
        if (m.content.kind == "text" && m.content.readable) Choice(tr("Copy text"), Icons.copy) { clip.setText(androidx.compose.ui.text.AnnotatedString(m.content.text)); app.scope.launch { snack.showToast(tr("Copied")) } } else null,
        if (m.mine && onDelete != null) Choice(if (here) tr("Delete for both of you") else tr("Delete"), Icons.bin, danger = true, line = here, onTap = onDelete) else null
    ), top = if (onReact == null || !here) null else { close -> ReactRow(m.react.ifEmpty { null }, null, listOf("❤️", "👍", "😂", "😮", "🎉")) { e -> close { onReact(e) } } }) { Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.mine) Arrangement.End else Arrangement.Start) { MessageBody(m, true, who) {} } }
}

/** Typing to a friend: what you answer or ask about above it, and + for a wish, a wishlist or a photo. */
@Composable
private fun ChatBar(chat: ChatModel, name: String, snack: SnackbarHostState) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    fun got(uri: android.net.Uri) { scope.launch { ImageStore.import(ctx, uri)?.let { chat.preview = it } ?: snack.showToast(tr("Couldn’t open that photo.")) } }
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { if (it != null) got(it) }
    val file = remember { File(File(ctx.cacheDir, "share").apply { mkdirs() }, "chat_camera.jpg") }
    val uri = remember { lazy { androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", file) } }
    val take = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { if (it) got(uri.value) }
    val f = rememberFold()
    chat.replying?.let { r -> Attached(if (r.mine) tr("You") else name, Chat.preview(r.content), null, tr("Don’t reply")) { chat.replying = null } }
    chat.about?.let { w -> Attached(w.title, tr("Will be sent with your message"), w.img, tr("Remove the wish")) { chat.about = null } }
    TypeBar(chat.text, { chat.text = it }, if (chat.about != null) tr("Ask something about it") else tr("Message"), chat.sending, ready = chat.text.isNotBlank() || chat.about != null, plus = Modifier.foldsFrom(f), onPlus = { f.toggle() }) { chat.sendText() }
    Fold(f, listOf(
        Choice(tr("A wish"), Icons.gift) { chat.wishPick = true }, Choice(tr("A whole wishlist"), Icons.bag) { chat.listPick = true },
        Choice(tr("Take photo"), Icons.camera, line = true) { try { take.launch(uri.value) } catch (_: RuntimeException) {} },
        Choice(tr("Choose photo"), Icons.photo) { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
    ))
    if (chat.wishPick) SendWish({ chat.wishPick = false }) { w, code -> chat.about = ChatWish.of(w, code.orEmpty()) }
    if (chat.listPick) SendList({ chat.listPick = false }) { chat.sendList(it) }
    chat.askVisible?.let { d -> Ask(tr("Let your friends see “%s”?", tr(d.name)), tr("Only you can see it now. %s can only open it when your friends can see it.", name), tr("Share and send"), danger = false, onNo = { chat.askVisible = null }) { chat.makeVisibleAndSend(d) } }
    chat.preview?.let { img -> FullPhoto(img, tr("Photo"), onClose = { chat.preview = null; ImageStore.delete(ctx, img) }, onSend = { chat.preview = null; chat.sendPhoto(img) }) }
}

@Composable
private fun Attached(name: String, line: String, img: String?, off: String, onOff: () -> Unit) {
    val k = ink
    Row(Modifier.fillMaxWidth().padding(bottom = 8.dp).block(k, RoundedCornerShape(if (k.chaos) 14.dp else 20.dp), if (k.chaos) k.card else k.soft, 3.dp).padding(start = if (img == null) 16.dp else 8.dp, top = 8.dp, bottom = 8.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
        if (img != null) Photo(img, Modifier.size(42.dp, 46.dp), 12.dp, cut = true, line = 2.dp)
        Column(Modifier.weight(1f)) { Name(name, size = 14f, max = 1); Small(line, max = 1) }
        IconTap(Icons.close, off, size = 18.dp, onTap = onOff)
    }
}

/** +, the box that grows with what you type, and Send once there is something to send. */
@Composable
private fun TypeBar(text: String, onText: (String) -> Unit, hint: String, sending: Boolean, ready: Boolean, plus: Modifier = Modifier, onPlus: (() -> Unit)?, onSend: () -> Unit) {
    val k = ink
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        if (onPlus != null) Box(plus.size(50.dp).block(k, CircleShape, if (k.chaos) k.card else k.soft, 0.dp).tap(label = tr("Send a wish or photo"), onTap = onPlus).semantics { contentDescription = tr("Send a wish or photo") }, contentAlignment = Alignment.Center) { Pic(Icons.plus) }
        Box1(text, onText, hint, Modifier.weight(1f), label = tr("Message"), lines = 5, minHeight = 50.dp)
        if (ready) Box(Modifier.size(50.dp).alpha(if (sending) 0.5f else 1f).block(k, CircleShape, if (k.chaos) k.button else k.accent, 0.dp).tap(enabled = !sending, onTap = onSend).semantics { contentDescription = tr("Send") }, contentAlignment = Alignment.Center) { Pic(Icons.send, tint = if (k.chaos) k.onButton else k.page) }
    }
}

/** Your wishes as photos, to send one. */
@Composable
private fun SendWish(onClose: () -> Unit, onPick: (Wish, String?) -> Unit) {
    val ctx = LocalContext.current
    val lists = remember { Repo.allMine(ctx).map { d -> d to d.wishes.filter { !it.priv && it.bin == 0L && !it.got } }.filter { it.second.isNotEmpty() } }
    Sheet(onClose, tr("Send a wish")) { st ->
        if (lists.isEmpty()) Small(tr("You have no wishes to send yet."), size = 15.5f)
        lists.forEach { (d, ws) ->
            if (lists.size > 1) Name(tr(d.name), Modifier.padding(top = 10.dp, bottom = 8.dp))
            ws.chunked(3).forEach { row -> Row(Modifier.padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEachIndexed { n, w -> Box(Modifier.weight(1f).aspectRatio(0.9f).tap { onPick(w, d.code); st.close() }.semantics { contentDescription = w.label }) { Photo(w.image, Modifier.matchParentSize(), 18.dp, i = n, cut = true) } }
                repeat(3 - row.size) { Spacer(Modifier.weight(1f)) }
            } }
        }
    }
}

@Composable
private fun SendList(onClose: () -> Unit, onPick: (MineData) -> Unit) {
    val ctx = LocalContext.current
    val lists = remember { Repo.allMine(ctx).map { d -> d to d.wishes.filter { !it.priv && it.bin == 0L } }.filter { it.second.isNotEmpty() } }
    Sheet(onClose, tr("Send a wishlist")) { st ->
        if (lists.isEmpty()) Small(tr("You have no wishlists with wishes yet."), size = 15.5f)
        lists.forEachIndexed { i, (d, ws) -> RowItem(tr(d.name), sub = wishesLabel(ws.size), i = i, minHeight = 66.dp, lead = { Photo(ws.firstOrNull { it.image.isNotBlank() }?.image.orEmpty(), Modifier.size(48.dp, 52.dp), 13.dp, i = i, cut = true, line = 2.dp) }) { onPick(d); st.close() } }
    }
}
