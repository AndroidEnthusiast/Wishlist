package com.wishlist.app.ui

import androidx.compose.material3.SnackbarResult
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wishlist.app.*
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import kotlinx.coroutines.launch

/* Wishlist settings (⋮): the cover, the name, the description, who can see it, and leaving or deleting. */

private enum class SetStep { MAIN, COVER, LEAVE }

@Composable
internal fun ListSettings(a: AppState, snack: SnackbarHostState, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val shared = Shared.current
    val key = if (shared != null) "s:${shared.code}" else "m:${Repo.openMine}"
    val here = remember { key }
    if (key != here) { LaunchedEffect(Unit) { onClose() }; return }
    var at by remember { mutableStateOf(SetStep.MAIN) }
    var deleting by remember { mutableStateOf(false) }
    var making by remember { mutableStateOf(false) }
    var moving by remember { mutableStateOf<String?>(null) }
    val pick = rememberPhotoPick { if (it == null) a.scope.launch { snack.showToast(tr("Couldn’t use that photo. Try another one.")) } else moving = it }
    Sheet(onClose, if (at == SetStep.MAIN) tr("Wishlist settings") else null) { st ->
        androidx.activity.compose.BackHandler(at != SetStep.MAIN) { at = SetStep.MAIN }
        when (at) {
            SetStep.MAIN -> {
                CoverButton(key) { at = SetStep.COVER }
                NameAndAbout(shared != null)
                if (shared == null && Config.enabled) WhoCanSee(Repo.openMine, snack)
                if (shared != null) {
                    ValueLine(tr("Invite people"), icon = Icons.people) { st.close(); a.inviteDlg = true }
                    if (shared.owner.isNotEmpty()) ValueLine(tr("Make a new invite link"), icon = Icons.link, more = false) { making = true }
                }
                if (shared != null) ValueLine(if (shared.owner.isNotEmpty()) tr("Leave or delete") else tr("Leave this wishlist"), danger = true) { at = SetStep.LEAVE }
                else if (Repo.mineIds.size > 1) ValueLine(tr("Delete this wishlist"), danger = true) { deleting = true }
            }
            SetStep.COVER -> CoverStep(key, pick, onBack = { at = SetStep.MAIN })
            SetStep.LEAVE -> shared?.let { LeaveStep(it, onBack = { at = SetStep.MAIN }) { said -> onClose(); a.goHome(); a.scope.launch { snack.showToast(said) } } }
        }
    }
    moving?.let { src ->
        PhotoEditor(src, PhotoFor.COVER, onCancel = { moving = null; ImageStore.delete(ctx, src) }) { out ->
            moving = null; ListCovers.set(ctx, key, src, HeroEdit(), out); at = SetStep.MAIN
        }
    }
    if (making) {
        val model = rememberSharedList()
        Ask(tr("Make a new invite link?"), tr("The old link stops working. Everyone who uses this wishlist gets the new one from you."), tr("Make new link"), danger = false, onNo = { making = false }) {
            making = false
            a.scope.launch { snack.showToast(try { model.resetKey(); tr("The new invite link is ready") } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; tr("Couldn’t do that. Check your connection.") }) }
        }
    }
    if (deleting) {
        val id = Repo.openMine; val name = Repo.listName; val n = Repo.wishes.size
        val seen = ListVisibility.of(ctx, id) != Who.ME
        Ask(
            tr("Delete “%s”?", name),
            (if (n == 0) tr("There are no wishes on it.") else tr("Its wishes move to the bin. You can put them back for 30 days.")) + (if (seen) " " + tr("Your friends won’t see this wishlist any more.") else "") + groupNote(ctx, id),
            tr("Delete"), onNo = { deleting = false }
        ) {
            deleting = false; onClose()
            a.scope.launch { Sync.dropOnline(ctx, Repo.mine(ctx, id)); a.goHome(); Repo.deleteMine(ctx, id)
                // Undo puts it back whole, like the bin does.
                if (snack.showToast(tr("%s deleted", name), if (n > 0) tr("Undo") else null) == SnackbarResult.ActionPerformed) Repo.goneLists().firstOrNull { it.name == name }?.let { Repo.restoreList(ctx, it) }
            }
        }
    }
}

/** The cover with "Change cover photo" in its middle. */
@Composable
private fun CoverButton(key: String, onTap: () -> Unit) {
    val k = ink
    val c = coverOf(LocalContext.current, key, Repo.wishes)
    Box(Modifier.fillMaxWidth().padding(top = 4.dp).tap(label = tr("Change cover photo"), onTap = onTap), contentAlignment = Alignment.Center) {
        Cover(c.pics, own = c.own, height = 168.dp, first = 22.dp, rest = 16.dp)
        Row(Modifier.block(k, round(20.dp), k.raised, 4.dp).heightIn(min = 40.dp).padding(horizontal = 15.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            Pic(Icons.photo, size = 18.dp); Words(tr("Change cover photo"), size = 14.5f, weight = W6)
        }
    }
}

/** Both save while you type; an empty name is never saved. */
@Composable
private fun NameAndAbout(together: Boolean) {
    val ctx = LocalContext.current
    var name by remember { mutableStateOf(Repo.listName) }
    var about by remember { mutableStateOf(Repo.about) }
    val k = ink
    fun keep() { if (name.isNotBlank() && name.trim() != Repo.listName) Repo.setListName(ctx, name.trim()); if (about.trim() != Repo.about.trim()) Repo.setAbout(ctx, about.trim()) }
    LaunchedEffect(name, about) { kotlinx.coroutines.delay(700); keep() }
    DisposableEffect(Unit) { onDispose { keep() } }
    BigField(name, { name = it.take(60) }, tr("Name of the wishlist"), Modifier.padding(top = 10.dp), size = 22f, error = if (name.isBlank()) tr("A wishlist needs a name, so the old one stays.") else null)
    if (together) Small(tr("Everyone on this wishlist sees the new name."), Modifier.padding(top = 6.dp), size = 13.5f)
    Typing(about, { about = it.take(ABOUT_MAX) }, tr("Add a description"), k.words(15.5f), Modifier.fillMaxWidth().heightIn(min = 52.dp).padding(vertical = 14.dp), label = tr("Description"), lines = 5, action = ImeAction.Done)
}

/** "Who can see this wishlist": three answers, saved at once. */
@Composable
internal fun WhoCanSee(id: String, snack: SnackbarHostState, heading: Boolean = true, onChosen: () -> Unit = {}) {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val now = remember(id, ListVisibility.version, Repo.mineVersion, Repo.shareCode, ListLink.off) { ListVisibility.of(ctx, id) }
    var going by remember { mutableStateOf<Who?>(null) }
    var ask by remember { mutableStateOf(false) }
    fun set(w: Who) {
        going = w
        app.scope.launch {
            val ok = try { ListVisibility.set(ctx, id, w); true } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; false }
            going = null
            if (ok) onChosen() else snack.showToast(tr("Couldn’t change it. Check your connection."))
        }
    }
    if (heading) Head(tr("Who can see this wishlist"), size = 16f)
    Answers(WHO.map { whoWords(it) }, WHO.indexOf(going ?: now)) { n ->
        val w = WHO[n]
        if (going != null) return@Answers
        if (w == now) onChosen() else if (w == Who.ME) ask = true else set(w)
    }
    if (now != Who.ME && Sync.photoStatus.isNotEmpty()) Small(Sync.photoStatus, Modifier.padding(top = 8.dp))
    Gap(8.dp)
    if (ask) Ask(tr("Hide this wishlist from everyone?"), tr("Your friends can’t see it any more and its link stops working. Gifts that were reserved are free again."), tr("Hide"), onNo = { ask = false }) { ask = false; set(Who.ME) }
}

/** Up to three wishes for the cover, or a photo of your own. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CoverStep(key: String, pick: PhotoPick, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val k = ink
    val all = Repo.wishes.filter { it.image.isNotBlank() }
    val own = ListCovers.get(ctx, key)?.let { it.cut.ifEmpty { it.image } }.orEmpty()
    var useOwn by remember(own) { mutableStateOf(own.isNotBlank()) }
    var picks by remember { mutableStateOf(CoverPicks.get(ctx, key).filter { id -> all.any { it.id == id } }) }
    var choosing by remember { mutableStateOf(false) }
    Step(tr("Cover photo"), tr("Back to settings"), onBack)
    Cover(coverPics(Repo.wishes, picks), own = if (useOwn) own else "", height = 176.dp, first = 22.dp, rest = 16.dp)
    if (choosing) { PhotoButtons(pick, Modifier.padding(top = 14.dp)); PlainButton(tr("Cancel")) { choosing = false }; return }
    BigButton(if (own.isBlank()) tr("Use a photo of your own") else tr("Use another photo of your own"), Modifier.padding(top = 14.dp), Icons.photo, soft = true) { choosing = true }
    if (all.isNotEmpty()) {
        Small(tr("Or tap up to three wishes. The first is the biggest."), Modifier.padding(top = 14.dp, bottom = 10.dp), size = 15f)
        all.chunked(4).forEach { row ->
            Row(Modifier.fillMaxWidth().padding(bottom = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                row.forEach { w ->
                    val n = if (useOwn) -1 else picks.indexOf(w.id)
                    Box(Modifier.weight(1f).tap { useOwn = false; picks = if (n >= 0) picks - w.id else (if (useOwn) emptyList() else picks.take(2)) + w.id }.semanticsSelected(n >= 0).semantics { contentDescription = w.label }) {
                        Photo(w.image, Modifier.fillMaxWidth().aspectRatio(0.86f), 15.dp)
                        if (n >= 0) Box(Modifier.align(Alignment.TopEnd).padding(5.dp).size(24.dp).block(k, androidx.compose.foundation.shape.CircleShape, if (k.chaos) Loud.lime else k.accent, 0.dp, 2.dp), contentAlignment = Alignment.Center) { Words("${n + 1}", size = 13f, weight = W7, color = if (k.chaos) Loud.ink else k.onButton) }
                    }
                }
                repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
            }
        }
    }
    BigButton(tr("Save"), Modifier.padding(top = 8.dp)) { CoverPicks.set(ctx, key, picks); if (!useOwn && own.isNotBlank()) ListCovers.remove(ctx, key); onBack() }
}

/** Leaving a wishlist you make together. The person who made it hands it over first, or deletes it for everyone. */
@Composable
private fun LeaveStep(l: SharedList, onBack: () -> Unit, onGone: (String) -> Unit) {
    val scope = rememberCoroutineScope()
    val model = rememberSharedList()
    val mine = l.owner.isNotEmpty()
    var others by remember { mutableStateOf<List<Member>?>(if (mine) null else emptyList()) }
    var offline by remember { mutableStateOf(false) }
    var again by remember { mutableIntStateOf(0) }
    var to by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var sure by remember { mutableStateOf(false) }
    if (mine) LaunchedEffect(again) { offline = false; try { others = model.members(l) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; offline = true } }
    fun run(said: String, what: suspend () -> Unit) { busy = true; failed = false; scope.launch { try { what(); onGone(said) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; busy = false; failed = true } } }
    Step(if (mine) tr("Leave or delete") else tr("Leave this wishlist?"), tr("Back to settings"), onBack)
    val o = others
    when {
        offline -> { Small(tr("You need a connection for this."), size = 15f); BigButton(tr("Try again"), Modifier.padding(top = 14.dp), soft = true) { again++ } }
        o == null -> Box(Modifier.fillMaxWidth().height(90.dp), contentAlignment = Alignment.Center) { Spinner() }
        !mine -> {
            Small(tr("It goes from your phone. Everyone else keeps it, and you can come back with the invite link."), size = 15f)
            BigButton(tr("Leave"), Modifier.padding(top = 16.dp), danger = true) { model.leave(l.code); onGone(tr("You left %s", l.name)) }
        }
        else -> {
            Small(
                if (o.isEmpty()) tr("Nobody else is on this wishlist, so you can only delete it.")
                else if (o.size == 1) tr("Leave, and %s keeps the wishlist. Delete, and it’s gone for both of you. Only you can delete it, because you made it.", o[0].name.ifBlank { tr("the other person") })
                else tr("Leave, and someone else looks after the wishlist. Delete, and it’s gone for everyone. Only you can delete it, because you made it."), size = 15f
            )
            if (o.size > 1) { Head(tr("Who looks after it when you leave?"), size = 16f); Answers(o.map { it.name.ifBlank { tr("Someone") } }, to) { to = it } }
            if (o.isNotEmpty()) BigButton(tr("Leave this wishlist"), Modifier.padding(top = 16.dp), busy = busy) { run(tr("You left %s", l.name)) { model.handOverAndLeave(l, o[to.coerceIn(o.indices)].id) } }
            BigButton(tr("Delete for everyone"), Modifier.padding(top = 10.dp), danger = true, enabled = !busy) { sure = true }
        }
    }
    if (failed) Wrong(tr("That didn’t work. Check your connection and try again."))
    if (sure) Ask(tr("Delete “%s” for everyone?", l.name), tr("You can’t undo this."), tr("Delete"), onNo = { sure = false }) { sure = false; run(tr("%s deleted", l.name)) { model.deleteForEveryone() } }
}
