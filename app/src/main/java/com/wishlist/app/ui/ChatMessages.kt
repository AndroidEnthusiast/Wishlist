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
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/*
 * The messages of a chat (owner, 2 January 2027): yours in a light tint, theirs in grey; a wish, photo or wishlist is a
 * loose photo without a box; the time once per group and "Read" in words.
 */

/** What a chat shows beside its messages: who wrote, and whether they can still be answered. */
internal class TalkWith(val name: String, val canAnswer: Boolean, val nameless: Boolean = false)

/** One message with the day above it when a new one starts. */
@Composable
internal fun MessageRow(m: ChatMessage, prev: ChatMessage?, next: ChatMessage?, lastMine: Boolean, who: TalkWith, hold: HoldState, onReply: (() -> Unit)?, onPhoto: (File) -> Unit, onRetry: () -> Unit) {
    val k = ink
    val first = !together(prev, m)
    val last = !together(m, next)
    val newDay = prev == null || dayWords(prev.at) != dayWords(m.at)
    if (newDay) Stamp(dayWords(m.at), Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 10.dp), size = 13f, align = TextAlign.Center)
    val limit = with(LocalDensity.current) { 72.dp.toPx() }
    val drag = remember(m.id) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val emojis = listOf(m.reactTheirs, m.react).filter { it.isNotEmpty() }
    Column(
        Modifier.fillMaxWidth().then(if (onReply == null) Modifier else Modifier.pointerInput(m.id) {
            detectHorizontalDragGestures(
                onDragEnd = { if (drag.value > limit * 0.8f) onReply(); scope.launch { drag.animateTo(0f) } }, onDragCancel = { scope.launch { drag.animateTo(0f) } }
            ) { c, d -> c.consume(); scope.launch { drag.snapTo((drag.value + d).coerceIn(0f, limit)) } }
        }).offset { androidx.compose.ui.unit.IntOffset(drag.value.toInt(), 0) }.padding(top = if (first && !newDay) 14.dp else 3.dp),
        horizontalAlignment = if (m.mine) Alignment.End else Alignment.Start
    ) {
        val open = rememberOpening(m, onPhoto)
        Box(Modifier.holdable(hold, m.id, enabled = m.state.isEmpty() || m.state == ChatOutbox.FAILED, onTap = open)) { MessageBody(m, last, who, open) }
        if (emojis.isNotEmpty()) Box(Modifier.offset(x = if (m.mine) (-10).dp else 10.dp, y = (-6).dp).then(if (k.chaos) Modifier.block(k, RoundedCornerShape(10.dp), k.card, 2.dp, 2.dp) else Modifier.clip(CircleShape).background(k.raised)).padding(horizontal = 8.dp, vertical = 3.dp)) { Words(emojis.joinToString(" "), size = 14f, line = 1.2f) }
        if (m.state == ChatOutbox.FAILED) Box(Modifier.heightIn(min = 48.dp).tap(onTap = onRetry).semantics { liveRegion = LiveRegionMode.Polite }.padding(horizontal = 6.dp), contentAlignment = Alignment.Center) { Small(tr("Not sent. Tap to try again"), color = k.danger, size = 13f, weight = W6) }
        else if (m.state == ChatOutbox.WAITING) Small(tr("Sends when you’re connected"), Modifier.padding(start = 6.dp, end = 6.dp, top = 4.dp), size = 12.5f)
        else if (last) Small(SimpleDateFormat("HH:mm", Locale.UK).format(Date(m.at)) + if (lastMine && m.read) " · " + tr("Read") else "", Modifier.padding(start = 6.dp, end = 6.dp, top = 4.dp), size = 12.5f)
    }
}

/** What a tap on a message does: opens the wish, the wishlist, the invitation or the photo. */
@Composable
internal fun rememberOpening(m: ChatMessage, onPhoto: (File) -> Unit): () -> Unit {
    val go = LocalGo.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val uri = rememberShopLinks()
    val c = m.content
    return {
        when (c.kind) {
            "wish" -> if (c.code.isNotEmpty() && c.wishId > 0L) go(Deep.WishIn(c.code, c.wishId)) else ChatWish.safeLink(c.url).takeIf { it.isNotEmpty() }?.let { uri.openUri(it) }
            "group" -> go(Deep.Group(c.text, Groups.parseLink(c.url)))
            "exchange" -> go(Deep.Exchange(c.text, Exchanges.parseLink(c.url)))
            "giftlist" -> if (!m.mine) go(Deep.GiftInvite(c.text))
            "list" -> if (c.text.isNotEmpty()) go(Deep.FriendList(c.text))
            "photo" -> scope.launch { try { ChatPhotos.load(ctx, c)?.let(onPhoto) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e } }
            else -> c.about?.let { go(Deep.WishIn(it.code, it.id)) }
        }
    }
}

/** The message itself: a bubble, or a loose photo with its name. [onOpen]: for the Join button. */
@Composable
internal fun MessageBody(m: ChatMessage, last: Boolean, who: TalkWith, onOpen: () -> Unit) {
    val c = m.content
    when {
        !c.readable -> Bubble(m, last, faint = true) { Small(tr("This message can’t be read on this phone"), size = 15f) }
        c.kind == "wish" -> LoosePhoto(c.img, c.title, c.price?.let { money(it, c.cur) }, m.mine)
        c.kind == "list" -> LoosePhoto(c.img, c.title, tr("Wishlist") + " · " + wishesLabel(c.count), m.mine)
        c.kind == "photo" -> SentPhoto(m)
        c.kind in setOf("group", "exchange", "giftlist") -> Invitation(m, last, onOpen)
        else -> Column(horizontalAlignment = if (m.mine) Alignment.End else Alignment.Start, verticalArrangement = Arrangement.spacedBy(3.dp)) {
            c.about?.let { LoosePhoto(it.img, it.title, it.price?.let { p -> money(p, it.cur) }, m.mine) }
            val ctx = LocalContext.current
            Bubble(m, last) {
                val k = ink
                val on = if (m.mine && k.chaos) k.onButton else k.ink
                if (c.replyTo > 0L) Row(Modifier.padding(bottom = 6.dp, top = 1.dp).height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                    Box(Modifier.width(3.dp).fillMaxHeight().background(if (k.chaos) on else k.accent))
                    Column { Name(if (c.replyBy == Chat.me(ctx)) tr("You") else who.name, size = 14f, max = 1, color = on); Small(c.replyText, max = 2, color = if (k.chaos) on else k.muted) }
                }
                Words(c.text, size = 16f, color = on, line = 1.4f)
            }
        }
    }
}

@Composable
private fun Bubble(m: ChatMessage, last: Boolean, faint: Boolean = false, width: androidx.compose.ui.unit.Dp = 300.dp, content: @Composable ColumnScope.() -> Unit) {
    val k = ink
    val r = if (k.chaos) 16.dp else 22.dp
    val near = if (last) 7.dp else r
    val shape = if (m.mine) RoundedCornerShape(r, r, near, r) else RoundedCornerShape(r, r, r, near)
    val base = Modifier.widthIn(max = width)
    Column((if (k.chaos) base.block(k, shape, if (m.mine && !faint) k.button else k.card, 3.dp) else if (faint) base.insideLine(1.5.dp, k.edge, shape) else base.clip(shape).background(if (m.mine) k.tint else k.soft)).padding(horizontal = 16.dp, vertical = 11.dp), content = content)
}

/** A wish or a wishlist: its photo, its name and what it costs (or how many wishes). Chaos: on its own crooked card. */
@Composable
private fun LoosePhoto(img: String, name: String, line: String?, mine: Boolean) {
    val k = ink
    Column(Modifier.width(196.dp).padding(bottom = if (k.chaos) 6.dp else 0.dp).loudCard(k, if (mine) 1 else 2).padding(if (k.chaos) 9.dp else 0.dp)) {
        Photo(img, Modifier.fillMaxWidth().height(if (k.chaos) 180.dp else 210.dp), if (k.chaos) 14.dp else 26.dp, i = if (mine) 1 else 2)
        Name(name, Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp), size = 15f)
        if (line != null) Small(line, Modifier.padding(start = 4.dp, end = 4.dp, bottom = 2.dp), size = 15f)
    }
}

/** A photo from someone's phone: fetched the first time. */
@Composable
private fun SentPhoto(m: ChatMessage) {
    val k = ink
    val ctx = LocalContext.current
    val c = m.content
    var file by remember(m.id) { mutableStateOf<File?>(null) }
    var state by remember(m.id) { mutableStateOf("loading") }
    LaunchedEffect(m.id, LocalOnline.current) { if (file == null) state = try { ChatPhotos.load(ctx, c)?.let { file = it; "ok" } ?: "gone" } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; "offline" } }
    val ratio = if (c.w > 0 && c.h > 0) (c.w.toFloat() / c.h).coerceIn(0.6f, 1.8f) else 1f
    val f = file
    Box(Modifier.width(if (ratio > 1f) 240.dp else 196.dp).aspectRatio(ratio), contentAlignment = Alignment.Center) {
        if (f != null) Photo(android.net.Uri.fromFile(f).toString(), Modifier.matchParentSize(), 26.dp, label = tr("Photo"), cut = true)
        else Box(Modifier.matchParentSize().clip(RoundedCornerShape(26.dp)).background(k.soft), contentAlignment = Alignment.Center) {
            if (state == "loading") Spinner(24.dp) else Small(if (state == "gone") tr("This photo is no longer available") else tr("Couldn’t load the photo. Check your connection."), Modifier.padding(16.dp), align = TextAlign.Center)
        }
    }
}

/** An invitation to a wishlist group, a gift exchange or a wishlist, with its Join button. */
@Composable
private fun Invitation(m: ChatMessage, last: Boolean, onOpen: () -> Unit) {
    val k = ink
    val c = m.content
    val inside = when (c.kind) { "group" -> Groups.group(c.text) != null; "exchange" -> Exchanges.get(c.text) != null; else -> Shared.lists.any { it.code == c.text } }
    val plain = m.copy(mine = m.mine && !k.chaos)
    Bubble(plain, last, width = 266.dp) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RoundIcon(when (c.kind) { "group" -> Icons.group; "exchange" -> Icons.swap; else -> Icons.bag }, 48.dp)
            Column(Modifier.weight(1f)) {
                Name(c.title)
                Small(when {
                    m.mine -> when (c.kind) { "group" -> tr("You sent an invitation to this wishlist group"); "exchange" -> tr("You sent an invitation to this gift exchange"); else -> tr("You sent an invitation to this wishlist") }
                    inside -> when (c.kind) { "group" -> tr("You joined this wishlist group"); "exchange" -> tr("You joined this gift exchange"); else -> tr("You joined this wishlist") }
                    else -> when (c.kind) { "group" -> tr("Join my wishlist group"); "exchange" -> tr("Join my gift exchange"); else -> tr("Make this wishlist with me") }
                })
            }
        }
        if (!m.mine && !inside) BigButton(tr("Join"), Modifier.padding(top = 12.dp), onTap = onOpen)
    }
}
