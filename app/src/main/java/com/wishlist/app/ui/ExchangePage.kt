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

import androidx.compose.ui.unit.Dp
import androidx.compose.runtime.saveable.rememberSaveable
import java.time.LocalDate

/* A gift exchange (owner, 2 January 2027: "your person first"): who you buy for leads, the rest is rows under it. */

/** What a gift exchange shows now. */
internal enum class GxStage { BEFORE, WAITING, READY, DRAWN, OVER }

internal fun stageOf(x: Exchange): GxStage = when {
    !x.drawn -> GxStage.BEFORE
    x.revealed -> GxStage.OVER
    x.me.waiting -> GxStage.WAITING
    !x.me.seen || x.me.giftee == null -> GxStage.READY
    else -> GxStage.DRAWN
}

/** Who hasn't drawn a name yet; only the organiser gets to know (empty for everyone else). */
internal fun notDrawn(x: Exchange, me: String): List<GxMember> = if (!x.drawn || x.organiser != me) emptyList() else x.members.filter { !it.waiting && it.seen == false && it.id != me }

internal fun countNotDrawn(n: Int) = if (n == 1) tr("1 person hasn’t drawn a name yet") else tr("%d people haven’t drawn a name yet", n)

/** The pairs who don't buy for each other, each once. */
internal fun pairsOf(x: Exchange): List<Pair<String, String>> = x.excl.map { (a, b) -> if (a < b) a to b else b to a }.distinct()

@Composable
internal fun gxFace(id: String, name: String, size: Dp = 44.dp) {
    val me = Exchanges.myId(LocalContext.current)
    Face(if (id == me) Friends.myPhoto else Friends.photos[id] ?: Groups.faces[id], if (id == me) Shared.lastName else name, size, me = id == me)
}

@Composable
internal fun ExchangePage(a: AppState, snack: SnackbarHostState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val places = LocalPlaces.current
    val gid = places.exchange
    if (gid == null) { LaunchedEffect(Unit) { onBack() }; return }
    val x = Exchanges.get(gid)
    val ex = rememberExchange()
    var at by remember(gid) { mutableStateOf<String?>(null) }
    var party by remember { mutableIntStateOf(0) }
    var chat by rememberSaveable(gid) { mutableStateOf<String?>(null) }
    var theirs by rememberSaveable(gid) { mutableStateOf(false) }
    LaunchedEffect(gid) { while (true) { try { Exchanges.refresh(ctx); NamelessTalks.refresh(ctx) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e }; delay(20_000) } }
    LaunchedEffect(gid, places.inviteNow) { if (places.inviteNow == gid) { places.inviteNow = null; if (Exchanges.get(gid)?.invited.isNullOrEmpty()) at = "invite" } }
    LaunchedEffect(gid, places.remindNow) { if (places.remindNow == gid) { places.remindNow = null; at = "rem" } }
    LaunchedEffect(x, places.askFocus) { val code = places.askFocus?.code ?: return@LaunchedEffect; if (x?.me?.giftee?.list?.code == code && x.me.seen) theirs = true }
    if (x == null) { Column { Bar(onBack); Empty(Icons.swap, tr("This gift exchange isn’t there any more"), tr("It was deleted, or you’re not in it any more."), button = tr("Back"), onTap = onBack) }; return }
    chat?.let { side -> NamelessChat(gid, side, snack) { chat = null }; return }
    val giftee = x.me.giftee?.takeIf { x.me.seen }
    if (theirs && giftee != null) { GifteePage(x, giftee, snack, { chat = "giftee" }) { theirs = false }; return }
    val stage = stageOf(x)
    val boss = Exchanges.isOrganiser(ctx, x)
    Box(Modifier.fillMaxSize()) {
        Column(Modifier.fillMaxSize()) {
            ExchangeBar(x, boss, onBack) { at = it }
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 36.dp)) {
                Title(x.name, size = if (x.name.length > 14) 28f else 32f, max = 3)
                Small(exchangeLine(x), Modifier.padding(top = 4.dp), size = 15f)
                if (x.message.isNotBlank() && stage == GxStage.BEFORE) Words(x.message, Modifier.padding(top = 5.dp), size = 15f)
                when (stage) {
                    GxStage.BEFORE -> Before(x, boss) { at = it }
                    GxStage.WAITING -> Note(Modifier.padding(top = 20.dp)) { Name(tr("You joined after the draw"), size = 17f); Small(tr("You’ll get a notification when %s has added you.", x.organiserName.ifBlank { tr("the organiser") }), Modifier.padding(top = 3.dp), size = 15f) }
                    GxStage.READY -> { Nag(x, boss) { at = it }; Ready(x, snack) { party++ }; PeopleRow(x, boss) { at = "ppl" } }
                    GxStage.DRAWN -> { Nag(x, boss) { at = it }; giftee?.let { Yours(x, it, snack, { chat = "giftee" }) { theirs = true } } }
                    GxStage.OVER -> WhoForWhom(x)
                }
                if (x.drawn && x.me.hasSanta) ReplyRow(x) { chat = "santa" }
                if (stage == GxStage.DRAWN || stage == GxStage.WAITING) PeopleRow(x, boss) { at = "ppl" }
                if (stage != GxStage.OVER) ConnectedLine(Exchanges.myListId(ctx, x)?.let { Repo.mineName(it) }) { at = "change" }
            }
            if (stage == GxStage.BEFORE) Column(Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 14.dp).navigationBarsPadding(), horizontalAlignment = Alignment.CenterHorizontally) {
                if (boss) {
                    x.blocked?.let { Wrong(stuckWords(it)) }
                    BigButton(tr("Start the draw"), enabled = x.blocked == null) { at = "draw" }
                } else Name(tr("You’ll get a notification when you can draw a name."), size = 14.5f, align = TextAlign.Center)
            }
        }
        Party(party)
    }
    ExchangeSheets(a, x, at, snack, ex, onBack) { at = it }
}

@Composable
private fun ExchangeBar(x: Exchange, boss: Boolean, onBack: () -> Unit, go: (String) -> Unit) {
    val fold = rememberFold()
    Bar(onBack) { IconTap(Icons.more, tr("More options"), Modifier.foldsFrom(fold)) { fold.toggle() } }
    val may = x.day == null || !x.day.isAfter(LocalDate.now())
    Fold(fold, listOfNotNull(
        if (boss && !x.revealed) Choice(tr("Invite people"), Icons.plus) { go("invite") } else null,
        if (!x.revealed) Choice(tr("Change connected wishlist"), Icons.bag) { go("change") } else null,
        if (boss) Choice(tr("Gift exchange settings"), Icons.settings) { go("set") } else null,
        if (boss && x.drawn && !x.revealed && may) Choice(tr("Show who bought for whom"), Icons.eye) { go("show") } else null,
        Choice(tr("Leave gift exchange"), Icons.leave, danger = true, line = true) { go("leave") }
    ), 300.dp)
}

/** Before the draw: who is in it, and (organiser) who shouldn't buy for each other. */
@Composable
private fun Before(x: Exchange, boss: Boolean, go: (String) -> Unit) {
    val me = Exchanges.myId(LocalContext.current)
    Row(Modifier.fillMaxWidth().padding(top = 18.dp, bottom = 4.dp).heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Title(tr("People"), Modifier.weight(1f), size = 18f)
        if (boss) Pill(tr("Invite"), icon = Icons.plus) { go("invite") }
    }
    val all = x.members.sortedBy { if (it.id == me) 0 else 1 }
    all.forEachIndexed { i, m -> RowItem(if (m.id == me) tr("You") else m.name.ifBlank { tr("Someone") }, sub = if (m.id == x.organiser) tr("Organiser") else tr("Joined"), i = i, minHeight = 62.dp, lead = { gxFace(m.id, m.name) }, onTap = null) }
    x.invited.forEachIndexed { i, (id, name) -> RowItem(name.ifBlank { tr("Someone") }, Modifier.alpha6(), sub = tr("Hasn’t joined yet"), i = all.size + i, minHeight = 62.dp, lead = { gxFace(id, name) }, onTap = null) }
    if (boss && x.members.size > 1) {
        val p = pairsOf(x)
        RowItem(tr("Who shouldn’t buy for each other"), Modifier.padding(top = 10.dp), sub = if (p.isEmpty()) tr("Nobody") else p.joinToString(", ") { (a, b) -> tr("%1\$s and %2\$s", x.nameOf(a), x.nameOf(b)) }, i = 1, minHeight = 64.dp, end = { Go() }) { go("avoid") }
    }
}

@Composable
internal fun Go() = Pic(Icons.next, size = 20.dp, tint = ink.muted)

/** The organiser: some people haven't drawn a name yet. */
@Composable
private fun Nag(x: Exchange, boss: Boolean, go: (String) -> Unit) {
    if (!boss) return
    val n = notDrawn(x, Exchanges.myId(LocalContext.current)).size
    if (n == 0) return
    Note(Modifier.padding(top = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(Modifier.weight(1f)) { Name(countNotDrawn(n), size = 15f, max = 3); if (x.reminded == true) Small(tr("Reminder sent today")) }
            if (x.reminded != true) Pill(tr("Send reminder"), strong = true) { go("rem") }
        }
    }
}

/** The box with the name in it. */
@Composable
private fun Ready(x: Exchange, snack: SnackbarHostState, onDrawn: () -> Unit) {
    val ex = rememberExchange()
    val scope = rememberCoroutineScope()
    var opening by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    fun draw() {
        if (busy) return
        busy = true
        scope.launch {
            // The name is asked for first: offline the box stays shut.
            try { opening = true; val t = System.currentTimeMillis(); ex.open(x.id); onDrawn(); delay((550 - (System.currentTimeMillis() - t)).coerceAtLeast(0)) }
            catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; snack.showToast(tr("Couldn’t draw a name. Check your connection.")); opening = false }
            busy = false
        }
    }
    Column(Modifier.fillMaxWidth().padding(top = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        GiftBox(opening, Modifier.tap(label = tr("Draw a name"), role = androidx.compose.ui.semantics.Role.Button) { draw() }.semantics { contentDescription = tr("Draw a name") })
        Title(tr("You can draw a name now"), Modifier.padding(top = 20.dp), size = 24f)
        Small(tr("You’ll see who you’re buying a gift for."), Modifier.padding(top = 6.dp), size = 15.5f, align = TextAlign.Center)
        Pill(tr("Draw a name"), Modifier.padding(top = 16.dp), strong = true, enabled = !busy) { draw() }
    }
}

/** Who you buy for, big, and their wishes. */
@Composable
private fun Yours(x: Exchange, g: GxGiftee, snack: SnackbarHostState, onAsk: () -> Unit, onAll: () -> Unit) {
    val ctx = LocalContext.current
    val name = g.name.ifBlank { tr("Someone") }
    Column(Modifier.fillMaxWidth().padding(top = 22.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        gxFace(g.id, g.name, 104.dp)
        Small(tr("You’re buying for"), Modifier.padding(top = 14.dp), size = 16f)
        Title(name, Modifier.padding(top = 2.dp, bottom = 14.dp), size = 30f, max = 2)
        Pill(tr("Ask an anonymous question"), icon = Icons.chat, onTap = onAsk)
    }
    if (g.list == null) Small(tr("%s hasn’t connected a wishlist yet.", name) + " " + tr("You can ask an anonymous question."), Modifier.fillMaxWidth().padding(top = 18.dp), size = 15f, align = TextAlign.Center)
    else Strip(g.name, null, g.list, 0, snack, null, { Exchanges.gifteeList(ctx, x.id) }, head = tr("%s’s wishes", name), secret = true, onOpen = onAll)
}

/** Everything on the wishlist of the person you buy for; they never learn it is you. */
@Composable
private fun GifteePage(x: Exchange, g: GxGiftee, snack: SnackbarHostState, onAsk: () -> Unit, onBack: () -> Unit) {
    val ctx = LocalContext.current
    BackHandler(onBack = onBack)
    TheirPage(
        Them(g.name, Friends.photos[g.id] ?: Groups.faces[g.id]), listOfNotNull(g.list?.let { l -> TheirList(l.code, l.name) { Exchanges.gifteeList(ctx, x.id) } }), snack, onBack, emptyList(),
        reactions = false, over = { w -> Exchanges.overBudget(x, w) }, chat = false,
        top = { Row(Modifier.padding(top = 14.dp)) { Pill(tr("Ask an anonymous question"), icon = Icons.chat, onTap = onAsk) } }
    )
}

/** The chat with whoever buys for you: the last thing said in it. */
@Composable
private fun ReplyRow(x: Exchange, onTap: () -> Unit) {
    val last = NamelessTalks.last[x.id + ":santa"]
    val n = x.me.unreadSanta
    RowItem(
        if (last == null) tr("Message the person buying for you") else tr("Reply to the person buying for you"), Modifier.padding(top = 20.dp), max = 2, i = 2, minHeight = 64.dp,
        sub = if (last == null) tr("You don’t know who it is") else if (last.mine) tr("You: %s", last.body) else tr("“%s”", last.body), subColor = if (n > 0) ink.ink else androidx.compose.ui.graphics.Color.Unspecified,
        lead = { RoundIcon(Icons.chat, 46.dp) }, end = { if (n > 0) Count(n) else Go() }, onTap = onTap
    )
}

@Composable
private fun Count(n: Int) = Box(Modifier.heightIn(min = 22.dp).widthIn(min = 22.dp).clip(CircleShape).background(ink.accent).padding(horizontal = 6.dp), contentAlignment = Alignment.Center) { Words("$n", size = 13f, weight = W7, color = ink.page) }

@Composable
private fun PeopleRow(x: Exchange, boss: Boolean, onTap: () -> Unit) {
    val all = x.members.filter { !it.waiting }
    val name = if (boss) tr("%1\$d of %2\$d people have drawn a name", all.count { it.seen == true }, all.size) else tr("%d people", x.members.size)
    val sub = if (boss) tr("Only you can see this") else tr("%s is the organiser", x.organiserName.ifBlank { tr("Someone") })
    RowItem(name, Modifier.padding(top = 12.dp), sub = sub, i = 3, minHeight = 64.dp, lead = { RoundIcon(Icons.people, 46.dp) }, end = { Go() }, onTap = onTap)
}

@Composable
private fun WhoForWhom(x: Exchange) {
    val me = Exchanges.myId(LocalContext.current)
    Head(tr("Who bought for whom"))
    x.members.filter { it.gaveTo != null }.sortedBy { if (it.id == me) 0 else 1 }.forEachIndexed { i, m ->
        val to = m.gaveTo!!
        fun name(id: String) = if (id == me) tr("You") else x.nameOf(id)
        Row(Modifier.fillMaxWidth().padding(bottom = if (ink.chaos) 12.dp else 0.dp).loudCard(ink, i).heightIn(min = 66.dp).padding(horizontal = if (ink.chaos) 12.dp else 0.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            gxFace(m.id, m.name); Name(name(m.id), Modifier.weight(1f))
            Pic(Icons.forward, label = tr("bought for"), size = 20.dp, tint = ink.muted)
            gxFace(to, x.nameOf(to)); Name(name(to), Modifier.weight(1f))
        }
    }
}

/** Why the draw can't work with these pairs. */
internal fun stuckWords(s: GxStuck): String = tr("%s would have nobody left to buy for. Remove a pair under “Who shouldn’t buy for each other”.", joinNames(s.names.ifEmpty { listOf(tr("Someone")) }))
