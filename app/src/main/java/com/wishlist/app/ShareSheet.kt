package com.wishlist.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Share (design reset part 8, owner 4 December 2026; docs/decisions/design-reset.md "Part 8", SPEC "Share (sheet)"):
 * the list on top, "Send to a friend" with round photos (only when you have friends), "Who can see it", the main button
 * (Copy link, or Send to Alex) and "More ways to share". One sheet for your own lists and Co-op lists; what it does is
 * ShareState (ShareModel.kt).
 */

/** The Share sheet of your own list [id]. */
@Composable
fun ListShareDialog(id: String, snack: SnackbarHostState, onClose: () -> Unit) {
    if (id !in Repo.mineIds) { LaunchedEffect(id) { onClose() }; return }
    val st = rememberShareState(id, null, snack, onClose)
    FormSheetHost(onClose, menu = true) { ShareSheetBody(st, false, snack) }
    // Over the sheet, not inside it (like "Discard what you typed?").
    st.state.ask?.let { AskToShow(st.state, it) }
}

/** The sheet's state, made outside the sheet so its question can sit on top; [closer] slides the sheet down. */
internal class ShareHolder(val state: ShareState, val closer: Array<() -> Unit>)

@Composable
private fun rememberShareState(mineId: String?, coop: SharedList?, snack: SnackbarHostState, onClose: () -> Unit): ShareHolder {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    return remember {
        val closer = arrayOf(onClose)
        ShareHolder(ShareState(ctx, mineId, coop, scope, snack) { closer[0]() }, closer)
    }
}

/** The Share sheet of a Co-op list: the open one, or [list]; [justMade]: right after making it. */
@Composable
fun SharedShareDialog(list: SharedList? = null, justMade: Boolean = false, snack: SnackbarHostState, onClose: () -> Unit) {
    val l = list ?: Shared.current ?: return
    val st = rememberShareState(null, l, snack, onClose)
    FormSheetHost(onClose, menu = true) { ShareSheetBody(st, justMade, snack) }
    st.state.ask?.let { AskToShow(st.state, it) }
}

@Composable
private fun ShareSheetBody(holder: ShareHolder, justMade: Boolean, snack: SnackbarHostState) {
    val ctx = LocalContext.current
    val host = LocalFormHost.current
    val st = holder.state
    val mineId = st.mineId
    val coop = st.coop
    // Closing after sending or copying slides the sheet down first.
    androidx.compose.runtime.SideEffect { host?.let { h -> holder.closer[0] = h.close } }
    if (coop != null) LaunchedEffect(st.peopleTry) { st.loadPeople() }
    val cs = MaterialTheme.colorScheme
    val d = mineId?.let { remember(it, Repo.mineVersion, Repo.myWishes, ListVisibility.version) { Repo.mine(ctx, it) } }
    val wishes = (d?.wishes ?: if (coop != null && Shared.active == coop.code) Shared.content.wishes else emptyList())
        .filter { !it.priv && it.bin == 0L }
    val rawName = d?.name ?: coop?.name?.ifBlank { Repo.listName }.orEmpty()
    val name = if (rawName == "My wishlist") tr(rawName) else rawName
    val unnamed = d != null && (d.name == "My wishlist" || d.name == tr("My wishlist"))

    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 22.dp)
            .navigationBarsPadding()
    ) {
        // The list on top.
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, end = 4.dp, top = 10.dp, bottom = 16.dp), verticalAlignment = Alignment.CenterVertically) {
            ShareCollage(wishes, (mineId ?: coop?.code).hashCode().toLong())
            Column(Modifier.padding(start = 14.dp).weight(1f)) {
                Text(
                    if (justMade) tr("“%s” is ready", name) else tr("Share %s", name), fontSize = 18.sp, fontWeight = FontWeight.Bold,
                    color = cs.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis
                )
                val line = if (d == null && Shared.active != coop?.code) tr("Everyone on it can add, edit and reserve gifts.")
                    else listOfNotNull(wishesLabel(wishes.size), totalValue(wishes)).joinToString(" · ")
                Text(line, fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
            }
        }
        coop?.let { Shared.forName(ctx, it.code) }?.takeIf { it.isNotBlank() }?.let {
            Text(tr("Don’t share it with %s: it’s a surprise.", it), fontSize = 13.sp, color = cs.error, modifier = Modifier.padding(start = 4.dp, bottom = 10.dp))
        }
        when {
            !Config.enabled -> Text(tr("Online sharing isn’t set up in this build yet."), color = cs.onSurfaceVariant, modifier = Modifier.padding(4.dp))
            unnamed && d != null -> NameFirst(d.id)
            else -> ShareChoices(st, mineId, coop, snack)
        }
    }
}

/** A list still called "My wishlist" is named first, so friends know whose it is (owner, 2.135). */
@Composable
private fun NameFirst(id: String) {
    val ctx = LocalContext.current
    var newName by remember(id) { mutableStateOf(if (Shared.lastName.isNotBlank()) tr("%s’s wishlist", Shared.lastName.trim()) else "") }
    Text(tr("Give your wishlist a name first, so friends know whose it is."), color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(4.dp))
    OutlinedTextField(
        newName, { newName = it.take(60) }, singleLine = true, label = { Text(tr("Wishlist name*")) },
        keyboardOptions = Capitalised, modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
    )
    Button(
        enabled = newName.isNotBlank() && newName.trim() != tr("My wishlist"), onClick = { Repo.renameMine(ctx, id, newName.trim()) },
        modifier = Modifier.padding(top = 16.dp).fillMaxWidth().height(52.dp)
    ) { Text(tr("Save name")) }
}

@Composable
private fun ShareChoices(st: ShareState, mineId: String?, coop: SharedList?, snack: SnackbarHostState) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val offered = st.offered()
    // Send to a friend: only when you have friends (owner, 4 December 2026). Recent chats first, four, then More.
    if (offered.isNotEmpty()) {
        Text(tr("Send to a friend"), fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
        val first = offered.take(4)
        val shown = first + offered.filter { it.id in st.chosen && it !in first }
        Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            shown.take(5).forEach { p -> FriendCircle(p, p.id in st.chosen) { st.toggle(p.id) } }
            if (offered.size > 4) MoreCircle { st.allFriends = true }
        }
    }
    // Who can see it.
    val who = mineId?.let { remember(it, ListVisibility.version, Repo.mineVersion, ListLink.off) { ListVisibility.of(ctx, it) } }
    val detail = when (who) {
        null -> tr("The people on this list")
        Who.ME -> tr("Only you")
        Who.FRIENDS -> tr("Your friends in the app")
        Who.LINK -> tr("Your friends and anyone with the link")
    }
    Row(
        Modifier.padding(top = 18.dp).fillMaxWidth().heightIn(min = 56.dp).clip(RoundedCornerShape(16.dp)).background(LocalLook.current.groupFill())
            .then(if (mineId != null) Modifier.clickable(onClickLabel = tr("Change who can see it")) { st.who = true } else Modifier)
            .padding(14.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PrivacyEye(false, cs.primary, Modifier.size(20.dp))
        Column(Modifier.weight(1f)) {
            Text(tr("Who can see it"), fontSize = 15.sp, color = cs.onSurface)
            Text(detail, fontSize = 13.sp, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 2.dp))
        }
        if (mineId != null) Icon(AppIcons.Chevron, null, tint = cs.outline, modifier = Modifier.size(18.dp))
    }
    if (st.failed.isNotEmpty()) Text(
        if (coop != null) tr("Couldn’t invite %s. Check your connection.", whoList(st.failed)) else tr("Couldn’t send to %s. Check your connection.", whoList(st.failed)),
        fontSize = 13.sp, color = cs.error, modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 12.dp)
    )
    ShareMainButton(st, coop != null)
    LinkButton(onClick = { st.go(ShareThen.MORE) }, modifier = Modifier.padding(top = 6.dp).fillMaxWidth().height(48.dp)) {
        Text(tr("More ways to share"), fontWeight = FontWeight.SemiBold)
    }
    if (coop != null) CoopPeople(st)
    Text(
        if (coop != null) tr("Only share the link with people you trust.") else tr("Don’t open your own link: you’d see what’s reserved."),
        fontSize = 12.sp, color = cs.onSurfaceVariant, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
    )
    if (st.who && mineId != null) WhoSheet(mineId, snack) { st.who = false }
    if (st.allFriends) AllFriendsSheet(offered, st) { st.allFriends = false }
}

/** Copy link (green with a tick for a moment once copied), Send to Alex, Sending…, Try again. */
@Composable
private fun ShareMainButton(st: ShareState, coop: Boolean) {
    val names = st.chosen.map { id -> Friends.state?.friends?.firstOrNull { it.id == id }?.name?.ifBlank { null } ?: tr("Someone") }
    val label = when {
        st.sending -> tr("Sending…")
        st.failed.isNotEmpty() -> tr("Try again")
        else -> shareLabel(names, st.copied, coop)
    }
    val m = Modifier.padding(top = 16.dp).fillMaxWidth().height(52.dp)
    if (st.copied) Row(
        m.clip(RoundedCornerShape(26.dp)).background(ShareGreen), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically
    ) {
        val pop = remember { Animatable(0.4f) }
        LaunchedEffect(Unit) { pop.animateTo(1f, tween(260, easing = Motion.ease)) }
        Icon(AppIcons.Check, null, tint = Color.White, modifier = Modifier.size(20.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value })
        Text(label, color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.padding(start = 8.dp))
    }
    else androidx.compose.runtime.CompositionLocalProvider(LocalInFormSheet provides true) {
        Button(onClick = { st.main() }, enabled = !st.sending, modifier = m) { Text(label) }
    }
}

/** The prototype's green for "Link copied". */
internal val ShareGreen = Color(0xFF1E8E3E)

/** A friend's round photo and name; chosen: a blue ring and a tick that pops. */
@Composable
private fun FriendCircle(p: Person, chosen: Boolean, onTap: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(
        Modifier.width(60.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onTap)
            .semantics { selected = chosen; contentDescription = p.name.ifBlank { tr("Someone") } },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(Modifier.size(56.dp)) {
            Box(Modifier.fillMaxSize().then(if (chosen) Modifier.border(3.dp, cs.primary, CircleShape).padding(5.dp) else Modifier), contentAlignment = Alignment.Center) {
                Avatar(Friends.photos[p.id], p.name, if (chosen) 46.dp else 56.dp, ring = Iconic.ringFor(p.id))
            }
            if (chosen) {
                val pop = remember { Animatable(0.4f) }
                LaunchedEffect(Unit) { pop.animateTo(1f, tween(260, easing = Motion.ease)) }
                Box(
                    Modifier.align(Alignment.BottomEnd).offset(x = 2.dp, y = 2.dp).size(22.dp).graphicsLayer { scaleX = pop.value; scaleY = pop.value }
                        .clip(CircleShape).background(cs.surface).padding(2.dp).clip(CircleShape).background(cs.primary),
                    contentAlignment = Alignment.Center
                ) { Icon(AppIcons.Check, null, tint = cs.onPrimary, modifier = Modifier.size(12.dp)) }
            }
        }
        Text(
            p.name.ifBlank { tr("Someone") }, fontSize = 13.sp, color = cs.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

/** "More": every friend, in a sheet. */
@Composable
private fun MoreCircle(onTap: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.width(60.dp).clip(RoundedCornerShape(12.dp)).clickable(onClick = onTap), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.size(56.dp).clip(CircleShape).background(LocalLook.current.groupFill()), contentAlignment = Alignment.Center) {
            Icon(AppIcons.Chevron, null, tint = cs.onSurfaceVariant, modifier = Modifier.size(22.dp))
        }
        Text(tr("More"), fontSize = 13.sp, color = cs.onSurface, maxLines = 1, modifier = Modifier.padding(top = 6.dp))
    }
}

/** The list's newest photos, up to four, in a 64 dp square (the prototype's). */
@Composable
private fun ShareCollage(wishes: List<Wish>, seed: Long) {
    val look = LocalLook.current
    val pics = wishes.filter { it.image.isNotBlank() }.sortedByDescending { it.id }.map { it.image }.distinct().take(4)
    Column(Modifier.size(64.dp).clip(RoundedCornerShape(16.dp)), verticalArrangement = Arrangement.spacedBy(2.dp)) {
        for (r in 0..1) Row(Modifier.weight(1f), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
            for (c in 0..1) {
                val i = r * 2 + c
                Box(Modifier.weight(1f).fillMaxSize().background(look.photoSurface(seed + i))) {
                    pics.getOrNull(i)?.let { WishImage(it, Modifier.fillMaxSize(), ContentScale.Crop) }
                }
            }
        }
    }
}

/** "Let them see it?": nothing changes without your OK; offline it says so (owner, 4 December 2026). */
@Composable
private fun AskToShow(st: ShareState, need: ShareAsk) {
    val friends = need == ShareAsk.FRIENDS
    AlertDialog(
        onDismissRequest = { if (!st.asking) st.ask = null },
        title = { Text(if (friends) tr("Your friends can’t see this list yet") else tr("A link won’t open this list yet")) },
        text = {
            Text(
                if (st.askOffline) tr("You’re offline. Connect and try again.")
                else if (friends) tr("Let your friends in the app see it? Then it goes to them.")
                else tr("Let anyone with the link see it? Your friends in the app see it too.")
            )
        },
        confirmButton = {
            TextButton(enabled = !st.asking, onClick = { st.allow() }) {
                Text(if (st.askOffline) tr("Try again") else if (friends) tr("Let friends see it") else tr("Let them see it"))
            }
        },
        dismissButton = { TextButton(onClick = { st.ask = null }) { Text(tr("Cancel")) } }
    )
}

/** Who can see it: the three choices (WhoChoices), in their own sheet over this one. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WhoSheet(id: String, snack: SnackbarHostState, onClose: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(tr("Who can see it"), style = MaterialTheme.typography.titleLarge, fontWeight = LocalLook.current.titleWeight, modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp))
            WhoChoices(id, snack, sheet = true, onChosen = onClose)
        }
    }
}

/** Every friend you can send to, tap to choose; Done goes back to the Share sheet. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AllFriendsSheet(offered: List<Person>, st: ShareState, onClose: () -> Unit) {
    ModalBottomSheet(onDismissRequest = onClose, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().heightIn(max = 560.dp).verticalScroll(rememberScrollState()).navigationBarsPadding().padding(bottom = 16.dp)) {
            Text(tr("Send to a friend"), style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(start = 24.dp, end = 24.dp, bottom = 8.dp))
            SheetGroup(offered.map { p ->
                @Composable {
                    SheetRow({ Avatar(Friends.photos[p.id], p.name, 32.dp, ring = Iconic.ringFor(p.id)) }, p.name.ifBlank { tr("Someone") }, { st.toggle(p.id) }, chosen = p.id in st.chosen, tile = false)
                }
            })
            Button(onClick = onClose, modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp).fillMaxWidth().height(52.dp)) { Text(tr("Done")) }
        }
    }
}

/** Co-op: the people on the list and who's invited (26 November 2026 kept), under the friends. */
@Composable
private fun CoopPeople(st: ShareState) {
    val people = st.people
    Text(tr("On this list"), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = 18.dp, bottom = 4.dp))
    when {
        st.peopleFailed -> {
            Text(tr("Couldn’t reach the server. Check your connection."), fontSize = 13.sp, color = MaterialTheme.colorScheme.error, modifier = Modifier.padding(4.dp))
            TextButton(onClick = { st.peopleTry++ }) { Text(tr("Try again")) }
        }
        people == null -> WaitingRows()
        people.isEmpty() -> Text(tr("Nobody else yet."), fontSize = 13.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(4.dp))
        else -> SheetGroup(people.map { p ->
            @Composable {
                SheetRow(
                    { Avatar(Friends.photos[p.id], p.name, 32.dp, ring = Iconic.ringFor(p.id)) }, p.name.ifBlank { tr("Someone") }, {},
                    detail = if (p.joined) tr("On the list") else tr("Invited"), tile = false
                )
            }
        })
    }
}
