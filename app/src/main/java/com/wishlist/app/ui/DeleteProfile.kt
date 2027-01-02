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

import com.wishlist.app.DeleteMe

/* Deleting your profile (owner, 2 January 2027): who takes over what other people use too, then what goes, with "Save a backup file first". */

@Composable
internal fun DeleteProfile(onClose: () -> Unit) {
    val ctx = LocalContext.current
    val k = ink
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<DeleteMe.Item>?>(null) }
    var next by remember { mutableStateOf<Map<String, String>>(emptyMap()) }
    var picking by remember { mutableStateOf<DeleteMe.Item?>(null) }
    var sure by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf<String?>(null) }
    var kept by remember { mutableStateOf(false) }
    var again by remember { mutableIntStateOf(0) }
    val save = rememberSaveBackup { ok -> kept = ok; wrong = if (ok) null else tr("The backup file couldn’t be saved. Try again.") }
    LaunchedEffect(again) {
        wrong = null
        try { val p = DeleteMe.plan(ctx); items = p; if (p.isEmpty()) sure = true; next = p.filter { it.people.size == 1 }.associate { it.id to it.people[0].first } }
        catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; wrong = tr("You’re offline. Connect to the internet and try again.") }
    }
    val p = picking
    val list = items
    Sheet({ if (!busy) onClose() }, when { p != null -> null; sure -> tr("Delete your profile?"); else -> tr("Who takes over?") }) { st ->
        androidx.activity.compose.BackHandler(p != null) { picking = null }
        when {
            p != null -> {
                Step(tr("Who takes over %s?", p.name)) { picking = null }
                p.people.forEachIndexed { i, (id, name) -> RowItem(name.ifBlank { tr("Someone") }, i = i, lead = { Face(null, name, 42.dp) }, end = { Ticked(next[p.id] == id) }, modifier = Modifier.semanticsSelected(next[p.id] == id)) { next = next + (p.id to id); picking = null } }
            }
            sure -> {
                Small(tr("This deletes your profile, wishlists, friends, chats and reservations, on this phone and online. You can’t undo this."), size = 15.5f)
                ValueLine(if (kept) tr("Backup file saved") else tr("Save a backup file first"), modifier = Modifier.padding(vertical = 10.dp), more = !kept) { if (!busy) save() }
                wrong?.let { Wrong(it, Modifier.padding(bottom = 10.dp)) }
                BigButton(tr("Delete everything"), danger = true, busy = busy) {
                    busy = true; wrong = null
                    scope.launch { try { DeleteMe.run(ctx, list.orEmpty(), next) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; busy = false; wrong = tr("Not everything is deleted yet. Check your connection and try again.") } }
                }
                if (!busy) PlainButton(tr("Cancel")) { st.close() }
            }
            list == null && wrong == null -> repeat(2) { Box(Modifier.padding(top = 10.dp).fillMaxWidth().height(54.dp).waiting(it)) }
            list == null -> { Wrong(wrong.orEmpty(), Modifier.padding(bottom = 14.dp)); BigButton(tr("Try again")) { again++ }; PlainButton(tr("Cancel")) { st.close() } }
            else -> {
                Small(tr("Other people use these too. Choose who looks after them when you’re gone."), Modifier.padding(bottom = 8.dp), size = 15.5f)
                list.forEachIndexed { i, x ->
                    val what = when (x.kind) { "collab" -> tr("Shared wishlist"); "group" -> tr("Wishlist group"); else -> tr("Gift exchange") }
                    val who = next[x.id]?.let { id -> x.people.firstOrNull { it.first == id }?.second?.ifBlank { tr("Someone") } }
                    if (x.people.isEmpty()) RowItem(x.name, i = i, sub = tr("%s. It’s cancelled, because nobody else has the app.", what), onTap = null)
                    else RowItem(x.name, i = i, sub = what, end = { Small((who ?: tr("Choose")) + " ›", color = if (who == null) k.accent else k.muted, weight = W6) }) { picking = x }
                }
                BigButton(tr("Next"), Modifier.padding(top = 14.dp), enabled = list.all { it.people.isEmpty() || next[it.id] != null }) { sure = true }
                PlainButton(tr("Cancel")) { st.close() }
            }
        }
    }
}
