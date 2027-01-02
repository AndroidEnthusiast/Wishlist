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

import java.time.LocalDate

/* A gift exchange's settings (organiser), a new one, and joining one. */

@Composable
internal fun ExchangeSettings(a: AppState, x: Exchange, snack: SnackbarHostState, ex: ExchangeModel, onClose: () -> Unit, onGone: () -> Unit) {
    val ctx = LocalContext.current
    val me = Exchanges.myId(ctx)
    val cur = x.currency.ifBlank { "EUR" }
    var name by remember { mutableStateOf(x.name) }
    var day by remember { mutableStateOf(x.day) }
    var budget by remember { mutableStateOf(gxBudgetText(x.budget)) }
    var about by remember { mutableStateOf(x.message) }
    var ask by remember { mutableStateOf<String?>(null) }
    var out by remember { mutableStateOf<GxMember?>(null) }
    var handing by remember { mutableStateOf(false) }
    val others = x.members.filter { it.id != me }
    val now = listOf(name.trim().ifBlank { x.name }, budget, day?.toString().orEmpty(), about.trim()).joinToString("\u0000")
    var saved by remember { mutableStateOf(now) }
    Sheet(onClose, if (handing) null else tr("Gift exchange settings")) { st ->
        BackHandler(handing) { handing = false }
        if (handing) { HandOver(x, others, ex, { handing = false }) { said -> st.close(); a.scope.launch { snack.showToast(said) } }; return@Sheet }
        SharedCover(Exchanges.photos[x.id].orEmpty(), listOf("", "", ""), snack) { ex.setPhoto(x.id, it, HeroEdit(), COVER_SHAPE) }
        BigField(name, { name = it.take(60) }, tr("Name of the gift exchange"), Modifier.padding(top = 10.dp, bottom = 12.dp), size = 22f, error = if (name.isBlank()) tr("A gift exchange needs a name, so the old one stays.") else null)
        DayAndBudget(day, { day = it }, budget, { budget = it }, cur)
        Typing(about, { about = it.take(300) }, tr("Add a description"), ink.words(15.5f), Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 14.dp), label = tr("Description"), lines = 4, action = androidx.compose.ui.text.input.ImeAction.Done)
        SelfSaving(now, saved) { v ->
            try { ex.saveSettings(x.id, name.trim().ifBlank { x.name }, gxBudget(budget), cur, day, x.theme, about.trim()); saved = v }
            catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; snack.showToast(noLuck) }
        }
        if (others.isNotEmpty()) Head(tr("People"), size = 16f)
        others.forEachIndexed { i, m -> RowItem(m.name.ifBlank { tr("Someone") }, i = i, minHeight = 62.dp, lead = { gxFace(m.id, m.name) }, end = { Pill(tr("Remove"), over = true) { out = m } }, onTap = null) }
        Gap(8.dp)
        if (others.isNotEmpty()) ValueLine(tr("Choose another organiser")) { handing = true }
        // Together with the reminders on the server (supabase-exchange.sql).
        if (x.reminded != null) ValueLine(tr("Replace invite link")) { ask = "link" }
        ValueLine(tr("Delete gift exchange"), danger = true) { ask = "delete" }
    }
    out?.let { m ->
        val n = m.name.ifBlank { tr("Someone") }
        Ask(tr("Remove %s?", n), if (x.drawn && !m.waiting) tr("%1\$s gets a message. Whoever was buying for %1\$s gets someone else to buy for.", n) else tr("%s gets a message and keeps their own wishlist.", n), tr("Remove"), onNo = { out = null }) {
            out = null
            a.scope.launch { snack.showToast(try { ex.remove(x.id, m.id); tr("%s was removed from the gift exchange", n) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; noLuck }) }
        }
    }
    if (ask == "link") Ask(tr("Replace the invite link?"), tr("The old link stops working. Everyone stays in the gift exchange."), tr("Replace"), danger = false, onNo = { ask = null }) {
        ask = null
        a.scope.launch { snack.showToast(try { ex.newLink(x.id); tr("Invite link replaced") } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; noLuck }) }
    }
    if (ask == "delete") DeleteExchange(x, a, snack, ex, { ask = null }) { ask = null; onGone() }
}

@Composable
private fun HandOver(x: Exchange, others: List<GxMember>, ex: ExchangeModel, onBack: () -> Unit, onDone: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    var next by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf(false) }
    Step(tr("Choose another organiser"), onBack = onBack)
    Small(tr("They can invite people, start the draw and change the settings. You stay in the gift exchange."), size = 15f)
    WhoNext(others.filter { !it.web }.map { Triple(it.id, it.name, Friends.photos[it.id] ?: Groups.faces[it.id]) }, next) { next = it }
    if (wrong) Wrong(noLuck)
    BigButton(tr("Save"), Modifier.padding(top = 12.dp), enabled = next != null, busy = busy) {
        val id = next ?: return@BigButton
        busy = true; wrong = false
        scope.launch { try { ex.handover(x.id, id); onDone(tr("%s is the organiser now", x.nameOf(id))) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; wrong = true }; busy = false }
    }
}

/** "New gift exchange", on one sheet. */
@Composable
internal fun NewExchange(a: AppState, snack: SnackbarHostState, onClose: () -> Unit) {
    val ex = rememberExchange()
    val cur = remember { CurrencyChoice.chosen.ifEmpty { countryCurrency() } }
    var day by remember { mutableStateOf<LocalDate?>(null) }
    var budget by remember { mutableStateOf("") }
    NewShared(
        tr("New gift exchange"), tr("Everyone draws a name and buys one gift, for that person only."), tr("Family Christmas"), giverSees, onClose,
        { DayAndBudget(day, { day = it }, budget, { budget = it }, cur, Modifier.padding(top = 18.dp)) }
    ) { name, list, friends ->
        val gx = ex.create(name, list, gxBudget(budget), cur, day, "plain", "")
        val missed = if (friends.isEmpty()) 0 else Exchanges.get(gx)?.let { ex.invite(it, friends) } ?: friends.size
        val after = { a.openExchange(gx, invite = friends.isEmpty()); a.scope.launch { snack.showToast(if (missed > 0) tr("Gift exchange created. Some invitations couldn’t be sent: tap Invite to try again.") else tr("Gift exchange created")) }; Unit }
        after
    }
}

/** Joining from a link or an invitation; already in it: it opens. */
@Composable
internal fun JoinExchange(a: AppState, link: String?, gx: String?, snack: SnackbarHostState, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val ex = rememberExchange()
    val invite = Exchanges.invites.firstOrNull { it.gx == gx }
    var preview by remember { mutableStateOf<GxPreview?>(null) }
    var state by remember { mutableStateOf("loading") }
    var tick by remember { mutableIntStateOf(0) }
    fun open(id: String) { onClose(); a.openExchange(id) }
    LaunchedEffect(tick) {
        state = "loading"
        // Offline is not the same as an invitation that is gone.
        val reached = try { Exchanges.refresh(ctx); true } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; false }
        Exchanges.list.firstOrNull { it.id == gx || (link != null && it.link == link) }?.let { open(it.id); return@LaunchedEffect }
        state = try {
            if (link != null) { preview = Exchanges.preview(link); if (preview == null) "gone" else "ok" } else if (Exchanges.invites.any { it.gx == gx }) "ok" else if (reached) "gone" else "offline"
        } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; if (gxMissing(e)) "missing" else "offline" }
        preview?.let { p -> if (Exchanges.get(p.id) != null) open(p.id) }
    }
    if (state != "ok") { JoinWait(state, { tick++ }, onClose); return }
    val name = preview?.name ?: invite?.name.orEmpty()
    val by = (invite?.byName ?: preview?.organiser).orEmpty()
    val about = listOfNotNull(
        if (by.isBlank()) null else if (invite != null) tr("%s invited you.", by) else tr("%s is the organiser.", by),
        tr("You draw a name and buy one gift, for that person only."),
        (preview?.budget ?: invite?.budget)?.let { tr("Budget %s.", budgetWords(it, preview?.currency ?: invite?.currency.orEmpty())) },
        (preview?.day ?: invite?.day)?.let { tr("It’s on %s.", dayWords(it)) },
        if (preview?.drawn == true) tr("The draw has already started, so you’ll be added to it.") else null
    ).joinToString(" ")
    JoinSheet(name, about, giverSees, if (invite != null) ({ onClose(); a.scope.launch { ex.decline(invite.gx) } }) else null, onClose) { list ->
        val id = ex.join(link, if (link == null) gx else null, list)
        if (id == null) tr("This invitation doesn’t work any more. Ask for a new one.")
        else { onClose(); a.openExchange(id); a.scope.launch { snack.showToast(tr("You joined %s", name)) }; null }
    }
}
