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


import androidx.compose.ui.text.input.KeyboardCapitalization

/* Adding a friend (owner, 2 January 2027): an invite first, then their code; your own code behind a row at the bottom. */

/** What a friend request with a code led to: what to say, or what is wrong ([bad]). */
internal fun friendAnswer(status: String, who: String): Pair<String, Boolean> {
    val n = who.ifBlank { tr("your friend") }
    return when (status) {
        "sent" -> tr("Request sent to %s", n) to false
        "friends" -> tr("You and %s are friends now", n) to false
        "already" -> tr("You’re already friends with %s, or your request is still waiting.", n) to false
        "self" -> tr("That’s your own code.") to true
        else -> tr("No one has that code. Check it and try again.") to true
    }
}

/** [code] and [from]: filled in by a friend link that was opened. */
@Composable
internal fun AddFriend(code: String, from: String, onClose: () -> Unit, say: (String) -> Unit) {
    val ctx = LocalContext.current
    val people = rememberPeople()
    val scope = rememberCoroutineScope()
    var typed by remember { mutableStateOf(code) }
    var name by remember { mutableStateOf("") }
    val nameless = remember { Shared.lastName.isBlank() }
    var wrong by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var mine by remember { mutableStateOf(false) }
    val own = Friends.state?.code.orEmpty()
    fun send(st: SheetState) {
        val c = codeFrom(typed)
        if (nameless && name.isBlank()) { wrong = tr("Fill in your name, so they know who’s asking."); return }
        if (c.length != 6) { wrong = tr("A friend code has 6 letters and numbers."); return }
        busy = true
        scope.launch {
            try {
                if (nameless && Shared.lastName.isBlank()) { people.setName(name.trim()); people.sendName() }
                val (status, who) = people.addFriend(c)
                val (words, bad) = friendAnswer(status, who)
                if (bad) wrong = words else { st.close(); say(words) }
            } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; wrong = tr("Couldn’t reach the server. Check your connection.") }
            busy = false
        }
    }
    Sheet(onClose, if (mine) null else if (code.isNotEmpty()) tr("Send %s a friend request?", from.ifBlank { tr("your friend") }) else tr("Add a friend")) { st ->
        if (mine) { MyCode(own, { mine = false }) { say(it); st.close() }; return@Sheet }
        Small(tr("Once they accept, you see each other’s wishlists."), size = 15.5f)
        if (code.isNotEmpty()) {
            if (nameless) Field(tr("Your name"), name, { name = it.take(30); wrong = null }, Modifier.padding(top = 14.dp))
            wrong?.let { Wrong(it) }
            BigButton(tr("Send request"), Modifier.padding(top = 16.dp), busy = busy) { send(st) }
            return@Sheet
        }
        BigButton(tr("Send an invite"), Modifier.padding(top = 16.dp), enabled = own.isNotEmpty()) { st.close(); Friends.shareCode(ctx, own) }
        if (own.isEmpty()) Small(tr("You need a connection to invite someone."), Modifier.padding(top = 6.dp))
        Small(tr("Or type their code"), Modifier.padding(top = 22.dp, bottom = 8.dp), weight = W6)
        if (nameless) Field(tr("Your name"), name, { name = it.take(30); wrong = null }, Modifier.padding(bottom = 10.dp))
        Box1(typed, { typed = it.take(300).let { t -> if (t.length > 7) codeFrom(t) else t.uppercase() }; wrong = null }, "ABC-123", caps = KeyboardCapitalization.Characters, label = tr("Their friend code"), onDone = { send(st) }) {
            Pill(tr("Add"), over = true) { if (!busy) send(st) }
        }
        wrong?.let { Wrong(it) }
        if (own.isNotEmpty()) { Gap(14.dp); ValueLine(tr("Your code"), Friends.pretty(own)) { mine = true } }
    }
}

/** Your own code: copy it, or make a new one. */
@Composable
private fun MyCode(code: String, onBack: () -> Unit, say: (String) -> Unit) {
    val people = rememberPeople()
    val app = LocalApp.current
    val clip = androidx.compose.ui.platform.LocalClipboardManager.current
    var sure by remember { mutableStateOf(false) }
    Step(tr("Your friend code"), onBack = onBack)
    Title(Friends.pretty(code), Modifier.fillMaxWidth().padding(vertical = 22.dp), size = 38f, align = TextAlign.Center)
    BigButton(tr("Copy")) { clip.setText(androidx.compose.ui.text.AnnotatedString(Friends.pretty(code))); say(tr("Code copied")) }
    PlainButton(tr("Make a new code"), Modifier.padding(top = 4.dp)) { sure = true }
    if (sure) Ask(tr("Make a new code?"), tr("Your old code and the invites you sent stop working. The friends you have stay."), tr("Make a new code"), danger = false, onNo = { sure = false }) {
        sure = false
        app.scope.launch { try { people.newCode() } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; say(tr("Couldn’t reach the server. Check your connection.")) } }
    }
}
