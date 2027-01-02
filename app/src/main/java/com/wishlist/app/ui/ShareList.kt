package com.wishlist.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wishlist.app.*
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.focus.FocusRequester
import kotlinx.coroutines.launch

/**
 * Sharing one of your wishlists ([mineId]), or inviting people to one you make together ([coop]): the wishlist as a
 * card, your friends' faces to tick, a link and other apps. When fewer people may see it than you send it to, it asks
 * first. What it does is [ShareState].
 */
@Composable
internal fun ShareListSheet(mineId: String?, coop: SharedList?, snack: SnackbarHostState, justMade: Boolean = false, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val app = LocalApp.current
    if (mineId != null && mineId !in Repo.mineIds) { LaunchedEffect(mineId) { onClose() }; return }
    val shut = remember { arrayOf(onClose) }
    val s = remember { ShareState(ctx, mineId, coop, app.scope, snack) { shut[0]() } }
    if (coop != null) LaunchedEffect(s.peopleTry) { s.loadPeople() }
    var who by remember { mutableStateOf(false) }
    Sheet(onClose) { st ->
        SideEffect { shut[0] = { st.close() } }
        val ask = s.ask
        androidx.activity.compose.BackHandler(ask != null || who) { if (who) who = false else s.ask = null }
        if (ask != null) { AskFirst(s, ask); return@Sheet }
        if (who) {
            if (mineId != null) { Step(tr("Who can see this wishlist"), tr("Back to sharing")) { who = false }; WhoCanSee(mineId, snack, heading = false) { who = false } }
            else { Step(tr("On this wishlist"), tr("Back to inviting")) { who = false }; OnIt(s) }
            return@Sheet
        }
        Title(if (justMade) tr("Your wishlist is ready") else if (coop != null) tr("Invite people") else tr("Share your wishlist"), size = 24f)
        Card(mineId, coop, s)
        coop?.let { Shared.forName(ctx, it.code) }?.takeIf { it.isNotBlank() }?.let { Small(tr("Don’t send it to %s: it’s a surprise.", it), Modifier.padding(top = 10.dp), color = ink.danger) }
        if (!Config.enabled) { Small(notYet(), Modifier.padding(top = 12.dp)); return@Sheet }
        val offered = s.offered()
        if (offered.isNotEmpty()) FacesToTap(offered, s.chosen, Modifier.padding(top = 14.dp)) { s.toggle(it.id) }
        if (s.failed.isNotEmpty()) Wrong(if (coop != null) tr("Couldn’t invite %s. Check your connection.", whoList(s.failed)) else tr("Couldn’t send to %s. Check your connection.", whoList(s.failed)))
        val names = s.chosen.map { id -> offered.firstOrNull { it.id == id }?.name?.ifBlank { null } ?: tr("Someone") }
        if (names.isNotEmpty()) BigButton(if (s.failed.isNotEmpty()) tr("Try again") else if (coop != null) tr("Invite %s", whoList(names)) else tr("Send to %s", whoList(names)), Modifier.padding(top = 12.dp), busy = s.sending) { s.go(ShareThen.SEND) }
        else Two(Modifier.padding(top = 12.dp),
            a = { BigButton(if (s.copied) tr("Link copied") else tr("Copy link"), it, if (s.copied) Icons.check else Icons.link, soft = true) { s.go(ShareThen.COPY) } },
            b = { BigButton(tr("Other apps"), it, Icons.share, soft = true) { s.go(ShareThen.MORE) } })
        Gap(8.dp)
        if (mineId != null) {
            val now = remember(ListVisibility.version, Repo.mineVersion, ListLink.off) { ListVisibility.of(ctx, mineId) }
            ValueLine(tr("Who can see this wishlist"), whoWords(now)) { who = true }
            Small(tr("Friends can reserve a gift, so nobody else buys it. You don’t see what’s reserved, so it stays a surprise. Don’t open your own link."), Modifier.padding(top = 4.dp), size = 13.5f)
        } else ValueLine(tr("On this wishlist"), onItWords(s)) { who = true }
    }
}

/** The wishlist as it arrives: its cover, its name and whose it is. */
@Composable
private fun Card(mineId: String?, coop: SharedList?, s: ShareState) {
    val ctx = LocalContext.current
    val k = ink
    val d = mineId?.let { remember(it, Repo.mineVersion, Repo.myWishes) { Repo.mine(ctx, it) } }
    val ws = (d?.wishes ?: if (coop != null && Shared.active == coop.code) Repo.wishes else emptyList()).filter { !it.priv && it.bin == 0L }
    val c = coverOf(ctx, if (mineId != null) "m:$mineId" else "s:${coop?.code}", ws)
    val name = mineId?.let { Repo.mineName(it) } ?: coop?.name.orEmpty().ifBlank { Repo.listName }
    Column(
        Modifier.fillMaxWidth().padding(top = 12.dp).crooked(k, 1).block(k, androidx.compose.foundation.shape.RoundedCornerShape(if (k.chaos) 18.dp else 26.dp), if (k.chaos) k.card else k.softRaised, 5.dp).padding(12.dp)
    ) {
        Cover(c.pics, own = c.own, height = 150.dp, first = 18.dp, rest = 13.dp, gap = 6.dp, plus = false)
        Title(name, Modifier.padding(top = 12.dp, start = 4.dp, end = 4.dp), size = 20f, max = 2)
        val whose = if (coop != null) onItWords(s) else Shared.lastName.trim().let { if (it.isBlank()) "" else tr("%s’s wishlist", it) }
        Small(listOf(whose, wishesLabel(ws.size)).filter { it.isNotBlank() }.joinToString(" · "), Modifier.padding(start = 4.dp, end = 4.dp, bottom = 4.dp, top = 2.dp))
    }
}

private fun onItWords(s: ShareState): String {
    val n = s.people.orEmpty().filter { it.joined }.map { it.name.ifBlank { tr("Someone") } }
    return if (n.isEmpty()) tr("Just you so far") else if (n.size > 3) tr("You and %d others", n.size) else joinNames(listOf(tr("You")) + n)
}

/** Who is on the wishlist, and who is invited. */
@Composable
private fun OnIt(s: ShareState) {
    RowItem(tr("You"), minHeight = 62.dp, lead = { Face(Friends.myPhoto, Shared.lastName, 44.dp) }, onTap = null)
    val p = s.people
    if (s.peopleFailed) { Small(tr("Couldn’t get the others. Check your connection."), size = 15f); BigButton(tr("Try again"), Modifier.padding(top = 12.dp), soft = true) { s.peopleTry++ } }
    else if (p == null) Box(Modifier.fillMaxWidth().height(70.dp), contentAlignment = Alignment.Center) { Spinner() }
    else p.forEachIndexed { i, x -> RowItem(x.name.ifBlank { tr("Someone") }, sub = if (x.joined) null else tr("Invited"), i = i + 1, minHeight = 62.dp, lead = { Face(Friends.photos[x.id], x.name, 44.dp) }, onTap = null) }
}

/** Fewer people may see it than it is going to: nothing changes without a yes. */
@Composable
private fun AskFirst(s: ShareState, need: ShareAsk) {
    val id = s.mineId ?: return
    val name = Repo.mineName(id)
    val now = ListVisibility.of(LocalContext.current, id)
    val link = need == ShareAsk.LINK
    Title(if (link) tr("Let anyone with the link see it?") else tr("Let your friends see it?"), size = 22f)
    Small(
        if (!link) tr("Now only you can see “%s”. After this, all your friends in the app can.", name)
        else if (now == Who.ME) tr("Now only you can see “%s”. Everyone who gets the link can open it, and so can your friends in the app.", name)
        else tr("Now only your friends can see “%s”. Everyone who gets the link can open it.", name), Modifier.padding(top = 6.dp), size = 15f
    )
    if (s.askOffline) Wrong(tr("Couldn’t change it. Check your connection."))
    BigButton(if (s.askOffline) tr("Try again") else if (link) tr("Yes, let them see it") else tr("Yes, send it"), Modifier.padding(top = 18.dp), busy = s.asking) { s.allow() }
    PlainButton(tr("Cancel"), Modifier.padding(top = 4.dp)) { s.ask = null }
}
