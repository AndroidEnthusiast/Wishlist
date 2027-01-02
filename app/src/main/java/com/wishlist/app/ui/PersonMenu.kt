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

/* What you can do with a person: chat, a private note, report, block, unfriend. */

/** What is open about a person: the sheet or the question. One per screen; [PersonAsks] draws it. */
internal class PersonMenu {
    var at by mutableStateOf<Pair<String, String>?>(null)
    fun ask(what: String, id: String) { at = what to id }
}

/** The choices behind ⋮ on a person's page, or when you hold them on Friends ([chat] then). */
@Composable
internal fun personChoices(p: Person, m: PersonMenu, chat: Boolean): List<Choice> {
    val go = LocalGo.current
    val name = p.name.ifBlank { tr("your friend") }
    return listOf(
        if (chat) Choice(tr("Chat with %s", name), Icons.chat) { go(Deep.Chat(p.id)) } else Choice(tr("Private note"), Icons.lock) { m.ask("note", p.id) },
        Choice(tr("Report"), Icons.flag, line = true) { m.ask("report", p.id) },
        Choice(tr("Block"), Icons.block, danger = true) { m.ask("block", p.id) },
        Choice(tr("Unfriend"), Icons.unfriend, danger = true) { m.ask("unfriend", p.id) }
    )
}

/** The face and the name above the menu of someone you hold. */
@Composable
internal fun PersonHead(p: Person) = Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)) {
    Face(Friends.photos[p.id], p.name, 34.dp); Name(p.name.ifBlank { tr("Someone") }, size = 16f, max = 1)
}

@Composable
internal fun PersonAsks(m: PersonMenu, snack: SnackbarHostState, onGone: () -> Unit = {}) {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val people = rememberPeople()
    val (what, id) = m.at ?: return
    val p = Friends.state?.friends?.firstOrNull { it.id == id } ?: Person(id, tr("Someone"), 0)
    val name = p.name.ifBlank { tr("Someone") }
    val stop = { m.at = null }
    fun act(done: String, block: suspend () -> Unit) {
        stop()
        app.scope.launch {
            try { block(); onGone(); snack.showToast(done) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; snack.showToast(tr("Couldn’t do that. Check your connection.")) }
        }
    }
    when (what) {
        "unfriend" -> Ask(tr("Unfriend %s?", name), tr("You’ll stop seeing each other’s wishlists. They won’t be told, and you can add each other again later."), tr("Unfriend"), onNo = stop) { act(tr("You and %s are no longer friends", name)) { people.unfriend(id) } }
        "block" -> Ask(tr("Block %s?", name), tr("You’re no longer friends, they can’t send you a request, and your chat is hidden. They aren’t told."), tr("Block"), onNo = stop) { act(tr("%s is blocked", name)) { Safety.block(ctx, id) } }
        "report" -> ReportSheet(id, name, snack, stop)
        "note" -> NoteSheet(p, stop)
    }
}

/** "Report Ben": why, in your own words; the last 20 messages go along (it says so). */
@Composable
internal fun ReportSheet(id: String, name: String, snack: SnackbarHostState, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val kinds = listOf("spam" to tr("Spam"), "hurtful" to tr("Hurtful or threatening"), "other" to tr("Something else"))
    var reason by remember { mutableIntStateOf(-1) }
    var note by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf<String?>(null) }
    Sheet(onClose, tr("Report %s", name), pinned = { st ->
        BigButton(tr("Send report"), busy = busy) {
            when {
                reason < 0 -> wrong = tr("Choose what it is about.")
                !Safety.noteOk(note) -> wrong = tr("Tell us what happened, in at least 5 characters.")
                else -> {
                    busy = true
                    app.scope.launch {
                        try { Safety.report(ctx, id, kinds[reason].first, note); st.close(); snack.showToast(tr("Thanks. Your report was sent.")) }
                        catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; busy = false; wrong = tr("Couldn’t send. Check your connection.") }
                    }
                }
            }
        }
    }) { st ->
        st.unsaved = note.isNotBlank() && !busy
        Small(tr("They aren’t told. The last 20 messages of your chat are sent along, so we can see what happened."), Modifier.padding(bottom = 14.dp), size = 15f)
        Answers(kinds.map { it.second }, reason) { reason = it; wrong = null }
        Field(tr("What happened?"), note, { note = it.take(2000); wrong = null }, Modifier.padding(top = 14.dp), lines = 3)
        wrong?.let { Wrong(it) }
    }
}

/** Your private note about a friend: on this phone only, saved as you type. */
@Composable
internal fun NoteSheet(p: Person, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val people = rememberPeople()
    var note by remember { mutableStateOf(Friends.note(ctx, p.id)) }
    Sheet(onClose, tr("Private note about %s", p.name.ifBlank { tr("your friend") }), pinned = { st -> BigButton(tr("Done")) { st.close() } }) {
        Small(tr("Only you see this."), Modifier.padding(bottom = 12.dp), size = 15f)
        Box1(note, { note = it.take(500); people.saveNote(p.id, note); notes++ }, tr("For example: loves tea, no candles"), lines = 4)
    }
}

/** Goes up when a private note changes, so the page shows it. */
internal var notes by mutableIntStateOf(0)
