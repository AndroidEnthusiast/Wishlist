package com.wishlist.app

import androidx.compose.material3.LocalTextStyle
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.imePadding
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * The rows and cards of the Friends tab (split out of FriendsUi.kt in the rebuild, owner 19 November 2026; MAP "How a screen is built"): a notice, your
 * friend code (and its Copy / Make a new code dialog), a request, a friend with their menu.
 */

/** A white block on the page with a line and its button (Quiet, big round; Gen Z chaos: old/FriendsRows.kt). */
@Composable
internal fun Notice(text: String, button: String, onClick: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clip(Squircle(18.dp)).background(LocalLook.current.pageGroupFill()).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(text, color = MaterialTheme.colorScheme.onSurface, style = MaterialTheme.typography.bodyMedium)
        Button(onClick = onClick) { Text(button) }
    }
}

/**
 * Your friend code with Share, a soft shape under the people (owner, 23 December 2026: friends first, then "Add a
 * friend", then your code); a tap on the code opens Copy / Make a new code (owner, 18 November 2026). Grey shapes
 * while the code comes; [offline]: says so, with Try again.
 */
@Composable
internal fun CodeCard(code: String, offline: Boolean, onRetry: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    var codeMenu by remember { mutableStateOf(false) }
    if (codeMenu) CodeDialog(code) { codeMenu = false }
    Row(
        Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 20.dp, bottom = 8.dp).clip(Squircle(24.dp)).background(LocalLook.current.softFill()),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            Modifier.weight(1f).heightIn(min = 72.dp)
                .then(if (code.isNotEmpty()) Modifier.clickable(onClickLabel = tr("Copy or make a new code"), role = Role.Button) { codeMenu = true } else Modifier)
                .padding(start = 20.dp, top = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(tr("Your friend code"), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface)
            when {
                code.isNotEmpty() -> Text(Friends.pretty(code), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                offline -> Text(tr("Couldn’t reach the server. Check your connection."), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                else -> Box(Modifier.padding(top = 4.dp).width(96.dp).height(16.dp).clip(RoundedCornerShape(8.dp)).shimmer())
            }
        }
        Spacer(Modifier.width(8.dp))
        if (code.isEmpty() && offline) TextButton(onClick = onRetry, modifier = Modifier.padding(end = 14.dp)) { Text(tr("Try again")) }
        else if (code.isNotEmpty()) TextButton(onClick = { Friends.shareCode(ctx, code) }, modifier = Modifier.padding(end = 14.dp)) { Text(tr("Share")) }
    }
}

/** A small grey heading above people on the page ("Your friends", only when something else is above them). */
@Composable
internal fun PeopleLabel(text: String) {
    Text(
        text, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 4.dp)
    )
}

/** "Add a friend" as the last person in the list: a + in a soft circle of your colour. */
@Composable
internal fun AddFriendRow(onAdd: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().heightIn(min = 76.dp).clickable(role = Role.Button, onClick = onAdd).padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(56.dp).clip(androidx.compose.foundation.shape.CircleShape).background(cs.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(AppIcons.Add, null, tint = cs.primary, modifier = Modifier.size(26.dp))
        }
        Text(
            tr("Add a friend"), style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface,
            modifier = Modifier.padding(start = 16.dp)
        )
    }
}

/** Nobody yet: the soft icon, one line and one big "Add a friend" (your code stands under it). */
@Composable
internal fun NoFriends(onAdd: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.fillMaxWidth().padding(start = 32.dp, end = 32.dp, top = 40.dp, bottom = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Box(Modifier.size(88.dp).clip(androidx.compose.foundation.shape.CircleShape).background(cs.primaryContainer), contentAlignment = Alignment.Center) {
            Icon(AppIcons.Friends, null, tint = cs.primary, modifier = Modifier.size(40.dp))
        }
        Text(
            tr("No friends here yet. Share your friend code, or add someone with theirs."), style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant, textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
        Button(onClick = onAdd) { Text(tr("Add a friend")) }
    }
}

/** Your friend code: Copy, or Make a new code (the old one stops working; friends stay). */
@Composable
internal fun CodeDialog(code: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val people = rememberPeople()
    val clip = LocalClipboardManager.current
    val scope = rememberCoroutineScope()
    var sure by remember { mutableStateOf(false) }
    var msg by remember { mutableStateOf<String?>(null) }
    AlertDialog(
        onDismissRequest = onClose,
        title = { Text(if (sure) tr("Make a new code?") else Friends.pretty(code)) },
        text = {
            Text(
                msg ?: if (sure) tr("Your old code stops working. Friends you already have stay.") else tr("Your friend code."),
                style = MaterialTheme.typography.bodyMedium
            )
        },
        confirmButton = {
            if (sure) TextButton(onClick = {
                scope.launch {
                    msg = try { people.newCode(); null } catch (e: Exception) { tr("Couldn’t reach the server. Check your connection.") }
                    if (msg == null) onClose()
                }
            }) { Text(tr("Make a new code")) }
            else TextButton(onClick = { clip.setText(AnnotatedString(Friends.pretty(code))); onClose() }) { Text(tr("Copy")) }
        },
        // The dialog rule (docs/STYLE.md, owner 21 November 2026): a second choice is the outlined button, the way out
        // plain words at the bottom.
        secondButton = if (sure) null else ({ TextButton(onClick = { sure = true }) { Text(tr("Make a new code")) } }),
        dismissButton = { TextButton(onClick = onClose) { Text(if (sure) tr("Cancel") else tr("Close")) } }
    )
}

/** Someone in a request, straight on the page: picture, name, a line, and the buttons under the name. */
@Composable
internal fun PersonRow(p: Person, line: String, meeting: (() -> Unit)? = null, buttons: @Composable () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Approve (owner, 25 November 2026): your picture slides in until it overlaps theirs, with a small bump,
            // then [meeting] goes on (the request becomes a friend).
            if (meeting != null) MeetingPictures(p, meeting) else Avatar(Friends.photos[p.id], p.name, 56.dp, ring = Iconic.ringFor(p.id))
            // The name steps aside while the pictures meet, so yours never slides over it.
            val words by androidx.compose.animation.core.animateFloatAsState(if (meeting != null) 0f else 1f, androidx.compose.animation.core.tween(120), label = "words")
            Column(Modifier.weight(1f).padding(start = 16.dp).graphicsLayer { alpha = words }) {
                Text(p.name.ifBlank { tr("Someone") }, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(line, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
            }
        }
        Row(Modifier.fillMaxWidth().padding(start = 72.dp, top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { buttons() }
    }
}

/** What a friend's row says under their name: a birthday within 60 days, new wishes, or how many wishlists. */
internal fun friendLine(f: Person, days: Int?, fresh: Int): String {
    val parts = mutableListOf<String>()
    if (days != null && days <= 60) parts += "🎂 " + when (days) { 0 -> tr("Birthday today!"); 1 -> tr("Birthday tomorrow"); else -> tr("Birthday in %d days", days) }
    if (fresh > 0) parts += if (fresh == 1) tr("1 new wish") else tr("%d new wishes", fresh)
    if (parts.isEmpty()) parts += when (f.lists.size) { 0 -> tr("No wishlists to see yet"); 1 -> tr("1 wishlist"); else -> tr("%d wishlists", f.lists.size) }
    return parts.joinToString(" · ")
}

/**
 * A friend, straight on the page (owner, 23 December 2026: no box, a bigger picture): tap opens their page; long press or ⋮ opens a small menu (Unfriend, Block,
 * Report). New wishes show in bold (owner, 2.139; no red dot, owner 23 November 2026).
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun FriendRow(f: Person, onOpen: () -> Unit, onUnfriend: () -> Unit, onBlock: () -> Unit, onReport: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    var menu by remember { mutableStateOf(false) }
    val fresh = FriendNews.counts[f.id] ?: 0
    Box {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier.weight(1f).heightIn(min = 76.dp).combinedClickable(role = Role.Button, onClick = onOpen, onLongClick = { menu = true })
                    .padding(start = 16.dp, top = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Avatar(Friends.photos[f.id], f.name, 56.dp, ring = Iconic.ringFor(f.id))
                Column(Modifier.weight(1f).padding(start = 16.dp)) {
                    Text(f.name.ifBlank { tr("Someone") }, style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.SemiBold, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        friendLine(f, Friends.daysUntil(f.birthday), fresh), style = MaterialTheme.typography.bodySmall,
                        fontWeight = if (fresh > 0) FontWeight.SemiBold else null, color = if (fresh > 0) cs.onSurface else cs.onSurfaceVariant,
                        maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.width(8.dp))
            IconButton(onClick = { menu = true }, modifier = Modifier.padding(end = 8.dp)) { Icon(AppIcons.MoreVert, tr("More"), tint = cs.onSurfaceVariant) }
        }
        Box(Modifier.align(Alignment.TopEnd)) {
            DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                DropdownMenuItem(text = { Text(tr("Unfriend")) }, leadingIcon = { Icon(AppIcons.Close, null) }, danger = true, onClick = { menu = false; onUnfriend() })
                DropdownMenuItem(text = { Text(tr("Block")) }, leadingIcon = { Icon(AppIcons.Block, null) }, danger = true, onClick = { menu = false; onBlock() })
                DropdownMenuItem(text = { Text(tr("Report")) }, leadingIcon = { Icon(AppIcons.Flag, null) }, onClick = { menu = false; onReport() })
            }
        }
    }
}

/** Their picture, and yours sliding in from the right until the two overlap; then [done]. */
@Composable
private fun MeetingPictures(p: Person, done: () -> Unit) {
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val x = remember { androidx.compose.animation.core.Animatable(1f) }
    val bump = remember { androidx.compose.animation.core.Animatable(1f) }
    androidx.compose.runtime.LaunchedEffect(Unit) {
        if (!animationsOff(ctx)) {
            kotlinx.coroutines.delay(100)
            x.animateTo(0f, androidx.compose.animation.core.tween(380, easing = androidx.compose.animation.core.FastOutSlowInEasing))
            bump.snapTo(1.12f)
            bump.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.4f, stiffness = androidx.compose.animation.core.Spring.StiffnessMedium))
            kotlinx.coroutines.delay(250)
        }
        done()
    }
    Box(Modifier.width(56.dp + 38.dp)) {
        Box(Modifier.graphicsLayer { scaleX = bump.value; scaleY = bump.value }) { Avatar(Friends.photos[p.id], p.name, 56.dp, ring = Iconic.ringFor(p.id)) }
        Box(
            Modifier.offset { androidx.compose.ui.unit.IntOffset(((38.dp + 90.dp * x.value).toPx()).toInt(), 0) }
                .graphicsLayer { alpha = ((1f - x.value) * 1.6f).coerceIn(0f, 1f); scaleX = bump.value; scaleY = bump.value }
                // A ring in the page's colour sets your picture apart where the two overlap.
                .border(3.dp, LocalLook.current.page, androidx.compose.foundation.shape.CircleShape)
        ) { Avatar(Friends.myPhoto, Shared.lastName, 56.dp, ring = Iconic.myRing) }
    }
}
