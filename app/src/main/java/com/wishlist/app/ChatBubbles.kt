package com.wishlist.app

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.launch

/*
 * Messages (see MessagesList.kt): a chat's bubbles in Quiet (big round, owner 5 December 2026,
 * docs/decisions/design-reset.md "Chat"): "Calm bubbles, grouped" (yours in your colour, theirs white, dark grey at
 * night; messages in a row sit close, the time small and grey only under the last of a group), dates as "Plain grey
 * words", and a wish or an invitation as "A white card", the same on both sides. Gen Z chaos keeps its bubbles
 * (old/ChatBubbles.kt). The cards are in ChatCards.kt.
 */

/** "Today", "Yesterday", "Friday 5 December", with the year when it isn't this year. */
internal fun dayWords(t: Long, now: Long = System.currentTimeMillis()): String {
    val zone = java.time.ZoneId.systemDefault()
    val d = java.time.Instant.ofEpochMilli(t).atZone(zone).toLocalDate()
    val today = java.time.Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    if (d == today) return tr("Today")
    if (d == today.minusDays(1)) return tr("Yesterday")
    val day = d.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, Locale.UK)
    val month = d.month.getDisplayName(java.time.format.TextStyle.FULL, Locale.UK)
    return "$day ${d.dayOfMonth} $month" + if (d.year != today.year) " ${d.year}" else ""
}

/** Two messages sit together: the same person, the same day, within five minutes. */
internal fun together(a: ChatMessage?, b: ChatMessage?) =
    a != null && b != null && a.mine == b.mine && kotlin.math.abs(a.at - b.at) < 5 * 60_000L && dayWords(a.at) == dayWords(b.at)

/** The kinds drawn as a white card rather than a bubble. */
internal fun isCard(m: ChatMessage) = m.content.readable && m.content.kind in setOf("wish", "list", "group", "exchange", "giftlist")

/**
 * One message, with the day above it when a new day starts and the time under it when it is the last of its group.
 * [next]: the message after it (null for the newest).
 */
@Composable
internal fun ChatRow(
    m: ChatMessage, prev: ChatMessage?, peerName: String, onLongPress: (() -> Unit)?, onReply: (() -> Unit)?,
    onOpenPhoto: (File) -> Unit, next: ChatMessage? = null
) {
    if (LocalLook.current.design != "quiet") {
        com.wishlist.app.old.ChatRow(m, prev, peerName, onLongPress, onReply, onOpenPhoto)
        return
    }
    val first = !together(prev, m)
    val last = !together(m, next)
    val newDay = prev == null || dayWords(prev.at) != dayWords(m.at)
    if (newDay) Text(
        dayWords(m.at), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = if (prev == null) 4.dp else 18.dp, bottom = 8.dp)
    )
    // Swipe a message to the right to reply to it (owner, 2.128); it springs back.
    val density = androidx.compose.ui.platform.LocalDensity.current
    val limit = with(density) { 72.dp.toPx() }
    val drag = remember(m.id) { androidx.compose.animation.core.Animatable(0f) }
    val scope = rememberCoroutineScope()
    Column(
        Modifier.fillMaxWidth().then(
            if (onReply != null) Modifier.pointerInput(m.id) {
                detectHorizontalDragGestures(
                    onDragEnd = {
                        if (drag.value > limit * 0.8f) onReply()
                        scope.launch { drag.animateTo(0f) }
                    },
                    onDragCancel = { scope.launch { drag.animateTo(0f) } }
                ) { change, d ->
                    change.consume()
                    scope.launch { drag.snapTo((drag.value + d).coerceIn(0f, limit)) }
                }
            } else Modifier
        ).offset { androidx.compose.ui.unit.IntOffset(drag.value.toInt(), 0) }
            .padding(top = if (first && !newDay) 10.dp else 2.dp)
    ) {
        Bubble(m, first, last, peerName, onLongPress, onOpenPhoto)
        val side = if (m.mine) Arrangement.End else Arrangement.Start
        // The reactions under the bubble, on its side.
        val emojis = listOf(m.reactTheirs, m.react).filter { it.isNotEmpty() }
        if (emojis.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 2.dp, start = 6.dp, end = 6.dp), horizontalArrangement = side) {
            Text(
                emojis.joinToString(" "), fontSize = 16.sp,
                modifier = Modifier.clip(RoundedCornerShape(12.dp)).background(LocalLook.current.pageGroupFill()).padding(horizontal = 8.dp, vertical = 2.dp)
            )
        }
        // A message still on the phone always shows its clock or "Not sent" (ChatOutbox.kt); a tap on "Not sent"
        // offers Try again or Delete.
        val failed = m.state == ChatOutbox.FAILED
        if (last || m.state.isNotEmpty()) Row(
            Modifier.fillMaxWidth().then(
                if (failed && onLongPress != null) Modifier.heightIn(min = 48.dp).clickable(onClickLabel = tr("Try again or delete"), onClick = onLongPress) else Modifier
            ).padding(top = 3.dp, start = 6.dp, end = 6.dp),
            horizontalArrangement = side, verticalAlignment = Alignment.CenterVertically
        ) {
            TimeAndTicks(m)
        }
    }
}

/** Small and grey under the last bubble of a group: the time, and on yours one tick (sent) or two (read). */
@Composable
private fun TimeAndTicks(m: ChatMessage) {
    val cs = MaterialTheme.colorScheme
    if (m.state == ChatOutbox.FAILED) {
        Text(tr("Not sent. Tap to try again."), color = cs.error, style = MaterialTheme.typography.labelSmall)
        return
    }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Text(SimpleDateFormat("HH:mm", Locale.UK).format(Date(m.at)), color = cs.onSurfaceVariant, style = MaterialTheme.typography.labelSmall)
        // Waiting on the phone for a connection: a small clock instead of the tick (drawn here, Rule 7).
        if (m.state == ChatOutbox.WAITING) {
            ClockMark(cs.onSurfaceVariant, Modifier.padding(start = 4.dp).size(11.dp).semantics { contentDescription = tr("Waiting to send") })
            return@Row
        }
        // The two read ticks sit close together, overlapping a little (owner, 2.102); read ones in your colour.
        if (m.mine) Text(
            if (m.read) "✓✓" else "✓", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold,
            letterSpacing = (-4).sp, color = if (m.read) cs.primary else cs.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, end = if (m.read) 4.dp else 0.dp).semantics {
                contentDescription = if (m.read) tr("Read") else tr("Sent")
            }
        )
    }
}

/**
 * A message: a bubble (yours on the right in your colour, theirs on the left in white), or a white card for a wish, a
 * wishlist or an invitation. Its corners on the sender's side are smaller where it touches the next one in its group.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Bubble(m: ChatMessage, first: Boolean, last: Boolean, peerName: String, onLongPress: (() -> Unit)?, onOpenPhoto: (File) -> Unit) {
    val go = LocalGo.current
    val look = LocalLook.current
    val cs = MaterialTheme.colorScheme
    val uri = rememberShopLinks()
    val ctx = LocalContext.current
    // A photo: this phone's copy, fetched and unlocked the first time (null while loading or when it is gone).
    var photo by remember(m.id) { mutableStateOf<File?>(null) }
    var photoState by remember(m.id) { mutableStateOf("loading") } // loading | ok | gone | offline
    var photoTry by remember(m.id) { mutableStateOf(0) }
    if (m.content.readable && m.content.kind == "photo") LaunchedEffect(m.id, photoTry) {
        photoState = "loading"
        photoState = try {
            ChatPhotos.load(ctx, m.content)?.let { photo = it; "ok" } ?: "gone"
        } catch (e: Exception) {
            "offline"
        }
    }
    val card = isCard(m)
    val r = 20.dp
    val near = 6.dp
    val top = if (first) r else near
    val bottom = if (last) r else near
    val shape = if (card) RoundedCornerShape(18.dp)
    else if (m.mine) RoundedCornerShape(topStart = r, topEnd = top, bottomEnd = bottom, bottomStart = r)
    else RoundedCornerShape(topStart = top, topEnd = r, bottomEnd = r, bottomStart = bottom)
    val fill = if (m.mine && !card) look.accent else look.pageGroupFill()
    val ink = if (m.mine && !card) look.onAccent else cs.onSurface
    val open: () -> Unit = {
        // A wish card opens the wish in its list (owner, 20 November 2026); an older card without its list still
        // opens the shop (only an http(s) link: it comes from another phone).
        when (m.content.kind) {
            "wish" -> if (m.content.code.isNotEmpty() && m.content.wishId > 0L) go(Deep.WishIn(m.content.code, m.content.wishId))
                else ChatWish.safeLink(m.content.url).takeIf { it.isNotEmpty() }?.let { u -> uri.openUri(u) }
            // A group invitation (2.108): the join screen, or the group when you are in it already.
            "group" -> go(Deep.Group(m.content.text, Groups.parseLink(m.content.url)))
            // A gift exchange invitation (2.129).
            "exchange" -> go(Deep.Exchange(m.content.text, Exchanges.parseLink(m.content.url)))
            // A gift list invitation (2.142): the invitation (or the list when you are on it already).
            "giftlist" -> if (!m.mine) go(Deep.GiftInvite(m.content.text))
            // A whole wishlist (owner, 24 November 2026): your friend's list for them, your own for you.
            "list" -> if (m.content.text.isNotEmpty()) go(Deep.FriendList(m.content.text))
            "photo" -> if (photoState == "ok") photo?.let(onOpenPhoto) else if (photoState == "offline") photoTry++
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (m.mine) Arrangement.End else Arrangement.Start) {
        if (m.mine) Spacer(Modifier.widthIn(min = 48.dp))
        Column(
            Modifier.widthIn(max = if (card) 260.dp else 300.dp).then(if (card) Modifier.cardPress() else Modifier).clip(shape).background(fill)
                .then(if (card) Modifier.border(1.dp, look.pageGroupLine(), shape) else Modifier)
                .combinedClickable(onClick = open, onLongClick = onLongPress)
                .padding(if (card) PaddingValues(0.dp) else PaddingValues(horizontal = 14.dp, vertical = 9.dp))
        ) {
            if (card) { ChatCard(m); return@Column }
            // The message this one answers: who wrote it and its first words, with a bar on the left.
            if (m.content.replyTo > 0L) Row(
                Modifier.padding(bottom = 6.dp).clip(RoundedCornerShape(10.dp)).background(ink.copy(alpha = 0.10f)).height(IntrinsicSize.Min)
            ) {
                Box(Modifier.width(3.dp).fillMaxHeight().background(ink.copy(alpha = 0.5f)))
                Column(Modifier.padding(horizontal = 8.dp, vertical = 4.dp)) {
                    Text(
                        if (m.content.replyBy == Chat.me(ctx)) tr("You") else peerName,
                        color = ink, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold
                    )
                    Text(m.content.replyText, color = ink.copy(alpha = 0.85f), style = MaterialTheme.typography.bodySmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
            }
            when {
                !m.content.readable -> Text(
                    tr("This message can’t be read on this phone"), color = ink.copy(alpha = 0.75f),
                    style = MaterialTheme.typography.bodyMedium, fontStyle = androidx.compose.ui.text.font.FontStyle.Italic
                )
                m.content.kind == "photo" -> {
                    // The photo in its own shape (wide or tall), at most 240 dp wide; grey shapes while it comes.
                    val ratio = if (m.content.w > 0 && m.content.h > 0) (m.content.w.toFloat() / m.content.h).coerceIn(0.6f, 1.8f) else 1f
                    Box(
                        Modifier.width(240.dp).aspectRatio(ratio).clip(RoundedCornerShape(14.dp))
                            .then(if (photoState == "loading") Modifier.shimmer() else Modifier.background(ink.copy(alpha = 0.10f))),
                        contentAlignment = Alignment.Center
                    ) {
                        when (photoState) {
                            "ok" -> AsyncImage(model = photo, contentDescription = tr("Photo"), contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                            "loading" -> Unit
                            else -> Text(
                                if (photoState == "gone") tr("This photo is no longer available") else tr("Couldn’t load the photo. Tap to try again."),
                                color = ink.copy(alpha = 0.8f), textAlign = TextAlign.Center, style = MaterialTheme.typography.bodySmall,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                else -> {
                    // "Chat about this wish" (owner, 20 November 2026): the wish above the text; a tap opens it in its list.
                    m.content.about?.let { a ->
                        Box(
                            Modifier.padding(bottom = 6.dp).clip(RoundedCornerShape(12.dp)).background(ink.copy(alpha = 0.10f))
                                .clickable(onClickLabel = tr("See it on the list")) { go(Deep.WishIn(a.code, a.id)) }.padding(6.dp)
                        ) { ChatWishRow(a.title, a.price, a.cur, a.img, ink, hint = tr("See it on the list")) }
                    }
                    Text(m.content.text, color = ink, style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
        if (!m.mine) Spacer(Modifier.widthIn(min = 48.dp))
    }
}

/** A wish in a chat: its photo on white, name, price, and a small line saying what a tap does. */
@Composable
internal fun ChatWishRow(title: String, price: Double?, cur: String, img: String, ink: Color, hint: String?) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)).background(Color.White), contentAlignment = Alignment.Center) {
            if (img.isNotBlank()) WishImage(img, Modifier.fillMaxSize().padding(3.dp)) else GiftIcon(Color(0xFF8A8A92), 26.dp)
        }
        Column(Modifier.padding(start = 10.dp).widthIn(max = 200.dp)) {
            Text(title, color = ink, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            price?.let { Text(money(it, cur), color = ink, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold) }
            if (hint != null) Text(hint, color = ink.copy(alpha = 0.8f), style = MaterialTheme.typography.labelSmall)
        }
    }
}

/** A small clock: a ring with two hands, for a message that waits to be sent. */
@Composable
private fun ClockMark(color: androidx.compose.ui.graphics.Color, modifier: Modifier) {
    androidx.compose.foundation.Canvas(modifier) {
        val r = size.minDimension / 2f
        val w = r * 0.22f
        drawCircle(color, r - w / 2f, style = androidx.compose.ui.graphics.drawscope.Stroke(w))
        drawLine(color, center, center.copy(y = center.y - r * 0.55f), w, androidx.compose.ui.graphics.StrokeCap.Round)
        drawLine(color, center, center.copy(x = center.x + r * 0.45f), w, androidx.compose.ui.graphics.StrokeCap.Round)
    }
}
