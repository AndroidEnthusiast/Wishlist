package com.wishlist.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wishlist.app.*
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import kotlinx.coroutines.launch

/** The three answers to "Who can see this wishlist". */
internal val WHO = listOf(Who.ME, Who.FRIENDS, Who.LINK)
internal fun whoWords(w: Who): String = when (w) { Who.ME -> tr("Only me"); Who.FRIENDS -> tr("My friends"); Who.LINK -> tr("Anyone with the link") }

/** What a new wishlist still opens inside its sheet. */
private enum class NewStep { FORM, ABOUT, WHO, WISHES }

/** A new wishlist: its name, for yourself or together, and everything that can wait under it. */
@Composable
internal fun NewWishlist(a: AppState, together: Boolean, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val model = rememberSharedList()
    val k = ink
    var name by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf<String?>(null) }
    var with by remember { mutableStateOf(together) }
    var chosen by remember { mutableStateOf(listOf<String>()) }
    var about by remember { mutableStateOf("") }
    var who by remember { ListVisibility.loadDefault(ctx); mutableStateOf(ListVisibility.newDefault) }
    var copy by remember { mutableStateOf(listOf<Wish>()) }
    var busy by remember { mutableStateOf(false) }
    var at by remember { mutableStateOf(NewStep.FORM) }
    val friends = friendsByRecent(Friends.state?.friends.orEmpty(), Chat.conversations)
    fun make(st: SheetState) {
        if (name.isBlank()) { wrong = tr("What is this wishlist called?"); return }
        if (!with) { val id = createOwnWishlist(ctx, name.trim(), about, null, copy, who); st.unsaved = false; onClose(); a.openMine(id); return }
        busy = true
        scope.launch {
            val code = try { model.create(name.trim(), Shared.lastName, about, null) } catch (e: Exception) {
                if (e is kotlinx.coroutines.CancellationException) throw e
                busy = false; wrong = tr("Couldn’t make it. Check your connection and try again."); return@launch
            }
            val missed = model.inviteFriends(code, chosen)
            if (missed > 0) toast(ctx, coopInviteFailed(missed), long = true)
            onClose()
            if (chosen.isEmpty()) a.sharedMade(code) else a.openGroup(code)
        }
    }
    Sheet(onClose, full = true, title = if (at == NewStep.FORM) tr("New wishlist") else null, pinned = { st ->
        if (at == NewStep.FORM) BigButton(tr("Create"), busy = busy) { make(st) } else BigButton(tr("Done")) { at = NewStep.FORM }
    }) { st ->
        SideEffect { st.unsaved = !busy && (name.isNotBlank() || about.isNotBlank() || copy.isNotEmpty()) }
        androidx.activity.compose.BackHandler(at != NewStep.FORM) { at = NewStep.FORM }
        when (at) {
            NewStep.FORM -> {
                val f = remember { FocusRequester() }
                FocusSoon(f, name.isEmpty())
                BigField(name, { name = it.take(60); wrong = null }, tr("Name your wishlist"), error = wrong, focus = f, onDone = { make(st) })
                if (Config.enabled) Row(Modifier.fillMaxWidth().height(IntrinsicSize.Min).padding(top = 20.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    val me = listOf<Pair<String?, String>>(Friends.myPhoto to Shared.lastName)
                    ForWhom(tr("Just for me"), tr("Only you add wishes"), !with, 0, Modifier.weight(1f), { Faces(me, 40.dp) }) { with = false }
                    ForWhom(tr("Make a wishlist together"), tr("With friends, family or your partner"), with, 1, Modifier.weight(1f), { Row(horizontalArrangement = Arrangement.spacedBy((-10).dp)) { Faces(me, 40.dp); RoundIcon(Icons.plus, 40.dp) } }) { with = true }
                }
                if (with && friends.isNotEmpty()) {
                    Head(tr("Invite friends"), size = 16f)
                    FacesToTap(friends, chosen) { p -> chosen = if (p.id in chosen) chosen - p.id else chosen + p.id }
                } else if (with) Small(tr("You get a link to invite people after this."), Modifier.padding(top = 14.dp), size = 15f)
                Gap(14.dp)
                if (!with && Config.enabled) ValueLine(tr("Who can see this wishlist"), whoWords(who)) { at = NewStep.WHO }
                ValueLine(tr("Description"), about.ifBlank { tr("Add") }) { at = NewStep.ABOUT }
                if (!with && canCopyFromOthers(ctx, null)) ValueLine(tr("Wishes from your other wishlists"), if (copy.isEmpty()) tr("Add") else wishesLabel(copy.size)) { at = NewStep.WISHES }
                if (!with) ValueLine(tr("Wishes from another app"), tr("Import")) { onClose(); a.importing = "" }
            }
            NewStep.WHO -> { Step(tr("Who can see this wishlist")) { at = NewStep.FORM }; Answers(WHO.map { whoWords(it) }, WHO.indexOf(who)) { who = WHO[it]; at = NewStep.FORM } }
            NewStep.ABOUT -> {
                Step(tr("Description")) { at = NewStep.FORM }
                val f = remember { FocusRequester() }
                FocusSoon(f)
                Box1(about, { about = it.take(ABOUT_MAX) }, tr("What is this wishlist for?"), lines = 6, minHeight = 130.dp, focus = f)
                Small(tr("Everyone who can see the wishlist can read this."), Modifier.padding(top = 8.dp))
            }
            NewStep.WISHES -> { Step(tr("Wishes from your other wishlists")) { at = NewStep.FORM }; PickWishes(copy) { copy = it } }
        }
    }
}

@Composable
private fun ForWhom(title: String, text: String, on: Boolean, i: Int, modifier: Modifier, top: @Composable () -> Unit, onTap: () -> Unit) {
    val k = ink
    val shape = androidx.compose.foundation.shape.RoundedCornerShape(if (k.chaos) 18.dp else 24.dp)
    Column(
        modifier.fillMaxHeight().crooked(k, i).tap(role = androidx.compose.ui.semantics.Role.RadioButton, onTap = onTap).semanticsSelected(on)
            .block(k, shape, if (on) k.tint else if (k.chaos) k.card else k.softRaised, if (k.chaos) 4.dp else 0.dp)
            .insideLine(if (on && !k.chaos) 2.dp else 0.dp, k.accent, shape).padding(14.dp)
    ) {
        top()
        val c = if (on && k.chaos) Loud.ink else k.ink
        Name(title, Modifier.padding(top = 12.dp), size = 15.5f, color = c, max = 3)
        Small(text, Modifier.padding(top = 3.dp), size = 13.5f, color = if (on && k.chaos) Loud.ink else k.muted)
    }
}

internal fun Modifier.semanticsSelected(on: Boolean) = semantics { selected = on }

/** Wishes of your own wishlists to tick, grouped by wishlist. */
@Composable
internal fun PickWishes(chosen: List<Wish>, except: String? = null, onChange: (List<Wish>) -> Unit) {
    val ctx = LocalContext.current
    val lists = remember { Repo.allMine(ctx).map { d -> d to d.wishes.filter { it.bin == 0L && !it.got } }.filter { it.first.id != except && it.second.isNotEmpty() } }
    lists.forEach { (d, ws) ->
        Head(Repo.mineName(d.id), size = 16f)
        ws.forEachIndexed { i, w ->
            val on = chosen.any { it.id == w.id }
            RowItem(w.label, sub = w.price?.let { money(it, w.currency) }, i = i, minHeight = 64.dp, lead = { Thumb(w) }, end = { TickMark(on) }, modifier = Modifier.semanticsSelected(on)) {
                onChange(if (on) chosen.filter { it.id != w.id } else chosen + w)
            }
        }
    }
}
