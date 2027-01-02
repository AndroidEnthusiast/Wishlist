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


/* A gift exchange's sheets for everyone: inviting, connecting, the people, the reminder, the draw, leaving. Settings: ExchangeSettings.kt. */

/** [at]: "invite", "change", "set", "avoid", "draw", "ppl", "rem", "show" or "leave". */
@Composable
internal fun ExchangeSheets(a: AppState, x: Exchange, at: String?, snack: SnackbarHostState, ex: ExchangeModel, onBack: () -> Unit, go: (String?) -> Unit) {
    val ctx = LocalContext.current
    val say: (String) -> Unit = { a.scope.launch { snack.showToast(it) } }
    val shut = { go(null) }
    val me = Exchanges.myId(ctx)
    when (at) {
        "invite" -> InviteSheet(tr("Invite to %s", x.name), x.members.map { it.id }.toSet(), x.invited.map { it.first }.toSet(), tr("Join my gift exchange “%s”:", x.name), Exchanges.link(x.link), shut, snack) { id -> ex.invite(x, listOf(id)) == 0 }
        "change" -> ChangeConnected(Exchanges.myListId(ctx, x), giverSees, x.name, shut) { id -> ex.setList(x.id, id); say(tr("“%s” is connected to the gift exchange", Repo.mineName(id))) }
        "set" -> ExchangeSettings(a, x, snack, ex, shut) { shut(); onBack() }
        "avoid" -> Avoid(x, ex, shut)
        "draw" -> StartDraw(x, ex, snack, a, shut)
        "ppl" -> ThePeople(x, ex, snack, { go("rem") }, shut)
        "rem" -> Remind(x, ex, snack, a, shut)
        "show" -> Ask(tr("Show who bought for whom?"), tr("Everyone in the gift exchange will see it. You can’t undo this."), tr("Show everyone"), danger = false, onNo = shut) {
            shut(); a.scope.launch { try { if (!ex.reveal(x.id)) snack.showToast(tr("You can show this from the day of the gift exchange.")) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; snack.showToast(noLuck) } }
        }
        "leave" -> {
            val others = x.members.filter { it.id != me }
            val boss = x.organiser == me
            if (boss && others.isEmpty()) DeleteExchange(x, a, snack, ex, shut) { shut(); onBack() }
            else LeaveSheet(
                tr("Leave %s?", x.name), if (!x.drawn || x.revealed) tr("You keep your wishlist.") else tr("Whoever is buying for you gets someone else to buy for. You keep your wishlist."),
                if (boss) tr("Who will be the organiser?") else null, others.map { Triple(it.id, it.name, Friends.photos[it.id] ?: Groups.faces[it.id]) }, shut
            ) { next ->
                ex.leave(x.id, next); shut(); onBack()
                say(others.firstOrNull { it.id == next }?.let { tr("You left. %s is the organiser now", it.name.ifBlank { tr("Someone") }) } ?: tr("You left the gift exchange"))
            }
        }
    }
}

@Composable
internal fun DeleteExchange(x: Exchange, a: AppState, snack: SnackbarHostState, ex: ExchangeModel, onNo: () -> Unit, onGone: () -> Unit) =
    Ask(tr("Delete “%s”?", x.name), tr("The gift exchange is deleted for everyone. Nobody loses their wishlist."), tr("Delete"), onNo = onNo) {
        a.scope.launch { try { ex.cancel(x.id); onGone(); snack.showToast(tr("Gift exchange deleted")) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; onNo(); snack.showToast(noLuck) } }
    }

/** "Who shouldn't buy for each other?": tap two people to make a pair, both ways. */
@Composable
private fun Avoid(x: Exchange, ex: ExchangeModel, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var one by remember { mutableStateOf<GxMember?>(null) }
    var wrong by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    fun run(f: suspend () -> String?) { if (busy) return; busy = true; wrong = null; scope.launch { wrong = try { f() } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; noLuck }; busy = false } }
    Sheet(onClose, tr("Who shouldn’t buy for each other?"), pinned = { st -> BigButton(tr("Done"), busy = busy) { st.close() } }) {
        Small(tr("Useful for couples, for example. Only you can see this."), size = 15f)
        pairsOf(x).forEachIndexed { i, (p, q) ->
            val words = tr("%1\$s and %2\$s", x.nameOf(p), x.nameOf(q))
            RowItem(words, i = i, max = 2, minHeight = 62.dp, lead = { Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) { gxFace(p, x.nameOf(p), 38.dp); gxFace(q, x.nameOf(q), 38.dp) } }, end = {
                Pill(tr("Remove"), over = true) { run { if ((p to q) in x.excl) ex.removeRule(x.id, p, q, (q to p) in x.excl) else ex.removeRule(x.id, q, p, false); null } }
            }, onTap = null)
        }
        Head(one?.let { tr("%s and who else?", it.name.ifBlank { tr("Someone") }) } ?: tr("Tap two people to add a pair"), size = 16f)
        FacesToTap(x.members.map { Person(it.id, it.name, it.pv) }, listOfNotNull(one?.id)) { p ->
            val m = x.members.first { it.id == p.id }
            val o = one
            when {
                o == null -> { one = m; wrong = null }
                o.id == m.id -> one = null
                pairsOf(x).any { it == (o.id to m.id) || it == (m.id to o.id) } -> { one = null; wrong = tr("%1\$s and %2\$s are already a pair.", o.name, m.name) }
                else -> { one = null; run { if (ex.addRule(x.id, o.id, m.id, true) == null) null else tr("With this pair, someone would have nobody left to buy for.") } }
            }
        }
        wrong?.let { Wrong(it) }
        Gap(8.dp)
    }
}

/** "Start the draw?", naming who hasn't joined yet. */
@Composable
private fun StartDraw(x: Exchange, ex: ExchangeModel, snack: SnackbarHostState, a: AppState, onClose: () -> Unit) {
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    val late = x.invited.map { it.second.ifBlank { tr("Someone") } }
    val few = x.members.size < 3
    Sheet(onClose) { st ->
        Title(if (few) tr("You need at least 3 people") else if (late.isEmpty()) tr("Start the draw?") else tr("Start the draw without %s?", joinNames(late)), size = 24f, max = 4)
        Small(
            if (few) tr("Invite more people first. People count when they have joined.")
            else if (late.isEmpty()) tr("Everyone gets a notification and can draw a name.")
            else (if (late.size == 1) tr("%s hasn’t joined yet.", late[0]) else tr("%s haven’t joined yet.", joinNames(late))) + " " + tr("If they join later, you can still add them."), Modifier.padding(top = 8.dp), size = 15.5f
        )
        if (few) { BigButton(tr("Close"), Modifier.padding(top = 18.dp)) { st.close() }; return@Sheet }
        BigButton(tr("Start the draw"), Modifier.padding(top = 18.dp), busy = busy) {
            busy = true
            scope.launch {
                val said = try {
                    val r = ex.draw(x.id, true)
                    when { r.ok -> null; r.few -> tr("You need at least 3 people to start the draw."); r.stuck != null -> stuckWords(r.stuck); else -> noLuck }
                } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; noLuck }
                busy = false; st.close()
                if (said != null) a.scope.launch { snack.showToast(said) }
            }
        }
        PlainButton(if (late.isEmpty()) tr("Cancel") else tr("Wait until they join"), Modifier.padding(top = 2.dp)) { st.close() }
    }
}

/** Everyone in it; the organiser sees who has drawn a name, never which. */
@Composable
private fun ThePeople(x: Exchange, ex: ExchangeModel, snack: SnackbarHostState, onRemind: () -> Unit, onClose: () -> Unit) {
    val me = Exchanges.myId(LocalContext.current)
    val app = LocalApp.current
    val boss = x.organiser == me
    var adding by remember { mutableStateOf<GxMember?>(null) }
    Sheet(onClose, tr("%d people", x.members.size), pinned = if (boss && notDrawn(x, me).isNotEmpty() && x.reminded != true) ({ BigButton(tr("Send reminder"), onTap = onRemind) }) else null) {
        x.members.sortedBy { if (it.id == me) 0 else 1 }.forEachIndexed { i, m ->
            val sub = when {
                m.waiting -> tr("Joined after the draw")
                !boss -> if (m.id == x.organiser) tr("Organiser") else null
                m.id == me -> if (x.me.seen) tr("You have drawn a name") else tr("You haven’t drawn a name yet")
                else -> if (m.seen == true) tr("Has drawn a name") else tr("Hasn’t drawn a name yet")
            }
            RowItem(if (m.id == me) tr("You") else m.name.ifBlank { tr("Someone") }, sub = sub, i = i, minHeight = 62.dp, lead = { gxFace(m.id, m.name) }, end = {
                if (boss && m.waiting && m.id != me) Pill(tr("Add to the draw"), over = true) { adding = m }
            }, onTap = null)
        }
        Small(if (boss) tr("Only you can see who has drawn a name. Nobody can see which name someone drew.") else tr("Nobody can see which name someone drew."), Modifier.padding(top = 8.dp, bottom = 8.dp))
    }
    adding?.let { m ->
        val name = m.name.ifBlank { tr("Someone") }
        Ask(tr("Add %s to the draw?", name), tr("One person gets %s to buy for instead. They get a notification.", name), tr("Add"), danger = false, onNo = { adding = null }) {
            adding = null; app.scope.launch { try { ex.addLate(x.id, m.id); snack.showToast(tr("%s can draw a name now", name)) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; snack.showToast(noLuck) } }
        }
    }
}

/** The organiser's reminder: who gets it, and a link for people without the app. */
@Composable
private fun Remind(x: Exchange, ex: ExchangeModel, snack: SnackbarHostState, a: AppState, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val late = notDrawn(x, Exchanges.myId(ctx))
    val app = late.filter { !it.web }.map { it.name.ifBlank { tr("Someone") } }
    var busy by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf<String?>(null) }
    Sheet(onClose, if (late.isEmpty()) tr("Everyone has drawn a name") else countNotDrawn(late.size)) { st ->
        if (late.isEmpty()) { Small(tr("You don’t need to send a reminder."), size = 15f); BigButton(tr("Close"), Modifier.padding(top = 16.dp)) { st.close() }; return@Sheet }
        Small(tr("Only they get your reminder."), size = 15f)
        late.forEachIndexed { i, m ->
            RowItem(m.name.ifBlank { tr("Someone") }, sub = if (m.web) tr("Doesn’t have the app") else null, i = i, minHeight = 62.dp, lead = { gxFace(m.id, m.name) }, end = {
                if (m.web) Pill(tr("Share link"), over = true) { sendText(ctx, tr("You can draw a name for %1\$s now: %2\$s", x.name, Exchanges.link(x.link))) }
            }, onTap = null)
        }
        wrong?.let { Wrong(it) }
        if (app.isEmpty()) return@Sheet
        if (x.reminded == null) { Small(notYet(), Modifier.padding(top = 10.dp)); return@Sheet }
        BigButton(if (x.reminded) tr("Reminder sent today") else tr("Send reminder to %s", joinNames(app)), Modifier.padding(top = 12.dp), enabled = !x.reminded, busy = busy) {
            busy = true; wrong = null
            scope.launch {
                try { val sent = ex.remind(x.id); st.close(); a.scope.launch { snack.showToast(if (sent) tr("Reminder sent to %s", joinNames(app)) else tr("You already sent a reminder today. You can send another one tomorrow.")) } }
                catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; wrong = tr("Couldn’t send. Check your connection.") }
                busy = false
            }
        }
        if (x.reminded) Small(tr("You can send another one tomorrow."), Modifier.fillMaxWidth().padding(top = 8.dp), align = TextAlign.Center)
    }
}
