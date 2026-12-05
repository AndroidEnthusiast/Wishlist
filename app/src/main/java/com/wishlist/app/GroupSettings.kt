package com.wishlist.app

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.setValue
import androidx.compose.runtime.getValue
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import kotlinx.coroutines.launch
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction

/* Wishlist groups (see GroupsParts.kt): the organiser's settings, deleting a group, and leaving one. */

// ---------- the organiser's settings ----------

/**
 * Name, photo, "Members can invite too", a new link, and deleting the group. Only for the organiser. In Quiet it is
 * the calm form of a list's settings (owner, 5 December 2026: "Like a list's settings"): the name at the top, rows
 * in white groups that save at once, "Delete group" a red row at the bottom. Gen Z chaos keeps its pop-up
 * (old/GroupSettings.kt).
 */
@Composable
fun GroupSettingsDialog(g: Group, snack: SnackbarHostState, onDeleted: () -> Unit, onClose: () -> Unit) {
    if (LocalLook.current.design != "quiet") { com.wishlist.app.old.GroupSettingsDialog(g, snack, onDeleted, onClose); return }
    val ctx = LocalContext.current
    val model = rememberGroup()
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    var name by remember(g.id) { mutableStateOf(g.name) }
    var savedName by remember(g.id) { mutableStateOf(g.name) }
    var inviteAll by remember(g.id) { mutableStateOf(g.inviteAll) }
    var nameSaved by remember { mutableIntStateOf(0) }
    var busy by remember { mutableStateOf(false) }
    var askLink by remember { mutableStateOf(false) }
    var askDelete by remember { mutableStateOf(false) }
    var photoMenu by remember { mutableStateOf(false) }
    var pending by remember { mutableStateOf<String?>(null) }
    val fa = coverAspect()
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { ImageStore.import(ctx, uri)?.let { pending = it } }
    }
    val failed = tr("Couldn’t do that. Check your connection.")

    fun run(done: String?, block: suspend () -> Unit) {
        busy = true
        scope.launch {
            val msg = try { block(); done } catch (e: Exception) { Crash.report(e); failed }
            busy = false
            msg?.let { snack.toastSoon(it) }
        }
    }
    // The name saves with the keyboard's tick and when you leave the field, with "Saved" by its label; an empty
    // name is never saved. "Members can invite too" saves at once and flips back when it couldn't.
    fun saveName() {
        val n = name.trim()
        if (n.isEmpty() || n == savedName) return
        busy = true
        scope.launch {
            try { model.saveSettings(g.id, n, inviteAll); savedName = n; nameSaved++ } catch (e: Exception) { Crash.report(e); snack.toastSoon(failed) }
            busy = false
        }
    }
    // Closing with a changed name saves it first (the form stays until then, so the save isn't cut off).
    fun close() {
        val n = name.trim()
        if (n.isEmpty() || n == savedName) { onClose(); return }
        scope.launch {
            try { model.saveSettings(g.id, n, inviteAll) } catch (e: Exception) { Crash.report(e); snack.toastSoon(failed) }
            onClose()
        }
    }
    fun saveInvite(on: Boolean) {
        inviteAll = on
        busy = true
        scope.launch {
            try { model.saveSettings(g.id, savedName, on) } catch (e: Exception) { Crash.report(e); inviteAll = !on; snack.toastSoon(failed) }
            busy = false
        }
    }

    ListSettingsSheet(savedName, snack, { close() }, subtitle = tr("Group settings")) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                FieldLabel(tr("Name"), nameSaved)
                OutlinedTextField(
                    name, { name = it.take(60) }, singleLine = true, isError = name.isBlank(),
                    modifier = Modifier.fillMaxWidth().onFocusChanged { if (!it.isFocused) saveName() },
                    keyboardOptions = Capitalised.copy(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { saveName(); keyboard?.hide(); focusManager.clearFocus() })
                )
                if (name.isBlank()) Text(tr("What is this group called?"), style = MaterialTheme.typography.bodySmall, color = cs.error)
            }
            val photo = Groups.photos[g.id]
            SheetGroup(listOf(
                {
                    Box {
                        if (photo != null) SheetRow(
                            {
                                AsyncImage(
                                    model = photo, contentDescription = null, contentScale = ContentScale.Crop,
                                    modifier = Modifier.size(32.dp).clip(RoundedCornerShape(8.dp))
                                )
                            },
                            tr("Group photo"), { photoMenu = true }, detail = tr("Change"), tile = false, enabled = !busy
                        ) else SheetRow({ Icon(AppIcons.Gallery, null) }, tr("Group photo"), { photoMenu = true }, detail = tr("None"), enabled = !busy)
                        DropdownMenu(expanded = photoMenu, onDismissRequest = { photoMenu = false }) {
                            DropdownMenuItem(
                                text = { Text(tr("Choose a photo")) }, leadingIcon = { Icon(AppIcons.Gallery, null) },
                                onClick = { photoMenu = false; pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }
                            )
                            if (photo != null) DropdownMenuItem(
                                text = { Text(tr("Remove photo")) }, leadingIcon = { Icon(AppIcons.Delete, null) }, danger = true,
                                onClick = { photoMenu = false; run(tr("Photo removed")) { model.setPhoto(g.id, null, HeroEdit(), fa) } }
                            )
                        }
                    }
                },
                {
                    SheetRow(
                        { Icon(AppIcons.Friends, null) }, tr("Members can invite too"), { saveInvite(!inviteAll) }, checked = inviteAll,
                        detail = tr("Otherwise only you invite people and share the link."), enabled = !busy
                    )
                }
            ))
            GroupLabel(tr("Group link"))
            SheetGroup(listOf { SheetRow({ Icon(AppIcons.Refresh, null) }, tr("Make a new link"), { askLink = true }, enabled = !busy) })
            SheetGroup(listOf { SheetRow({ Icon(AppIcons.Delete, null) }, tr("Delete group"), { askDelete = true }, danger = true, enabled = !busy) })
        }
    }

    pending?.let { img ->
        HeroEditor(
            img, HeroEdit(),
            onSave = { chosen, e ->
                pending = null
                run(tr("Group photo saved")) {
                    model.setPhoto(g.id, chosen, e, fa)
                    ImageStore.delete(ctx, chosen)
                    if (chosen != img) ImageStore.delete(ctx, img)
                }
            },
            onCancel = { pending = null; ImageStore.delete(ctx, img) }
        )
    }
    if (askLink) AlertDialog(
        onDismissRequest = { askLink = false },
        title = { Text(tr("Make a new link?")) },
        text = { Text(tr("The old group link stops working. Members stay, and invitations you already sent still work.")) },
        confirmButton = {
            TextButton(onClick = { askLink = false; run(tr("New link made")) { model.newLink(g.id) } }) { Text(tr("New link")) }
        },
        dismissButton = { TextButton(onClick = { askLink = false }) { Text(tr("Cancel")) } }
    )
    if (askDelete) DeleteGroupDialog(g, snack, onDeleted) { askDelete = false }
}

@Composable
internal fun DeleteGroupDialog(g: Group, snack: SnackbarHostState, onDeleted: () -> Unit, onClose: () -> Unit) {
    val model = rememberGroup()
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    AlertDialog(
        onDismissRequest = { if (!busy) onClose() },
        title = { Text(tr("Delete “%s” for everyone?", g.name)) },
        text = { Text(tr("The group goes for all its members. Everyone keeps their own wishlist.")) },
        confirmButton = {
            TextButton(danger = true, enabled = !busy, onClick = {
                busy = true
                scope.launch {
                    try {
                        model.delete(g.id)
                        onClose()
                        onDeleted()
                        snack.toastSoon(tr("“%s” was deleted", g.name))
                    } catch (e: Exception) {
                        busy = false
                        snack.toastSoon(tr("Couldn’t do that. Check your connection."))
                    }
                }
            }) { Text(if (busy) tr("Deleting…") else tr("Delete")) }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onClose) { Text(tr("Cancel")) } }
    )
}

// ---------- leaving ----------

/**
 * Leave a group. The organiser picks the next organiser first (owner: never automatic); alone in the group, they can
 * only delete it.
 */
@Composable
fun LeaveGroupDialog(g: Group, snack: SnackbarHostState, onLeft: () -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val model = rememberGroup()
    val scope = rememberCoroutineScope()
    val me = Groups.myId(ctx)
    val organiser = Groups.isOrganiser(ctx, g)
    val others = g.members.filter { it.id != me }
    var next by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    if (organiser && others.isEmpty()) {
        var deleting by remember { mutableStateOf(false) }
        if (deleting) DeleteGroupDialog(g, snack, onLeft, onClose)
        else AlertDialog(
            onDismissRequest = onClose,
            title = { Text(tr("Leave “%s”?", g.name)) },
            text = { Text(tr("You are the only member. You can delete the group instead.")) },
            confirmButton = { TextButton(danger = true, onClick = { deleting = true }) { Text(tr("Delete group")) } },
            dismissButton = { TextButton(onClick = onClose) { Text(tr("Cancel")) } }
        )
        return
    }
    AlertDialog(
        onDismissRequest = { if (!busy) onClose() },
        title = { Text(tr("Leave “%s”?", g.name)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text(tr("Your wishlist stays yours. You can join again with the group link."))
                if (organiser) {
                    Text(
                        tr("Choose the next organiser first:"), style = MaterialTheme.typography.titleSmall,
                        modifier = Modifier.padding(top = 10.dp, bottom = 4.dp)
                    )
                    others.forEach { o ->
                        RadioRow(o.name.ifBlank { tr("Someone") }, next == o.id, if (o.web) tr("Uses the browser") else tr("Uses the app")) { next = o.id }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(danger = true, enabled = !busy && (!organiser || next != null), onClick = {
                busy = true
                scope.launch {
                    try {
                        model.leave(g.id, next)
                        onLeft()
                        snack.toastSoon(tr("You left “%s”", g.name))
                    } catch (e: Exception) {
                        busy = false
                        snack.toastSoon(tr("Couldn’t do that. Check your connection."))
                    }
                }
            }) { Text(if (busy) tr("Leaving…") else tr("Leave")) }
        },
        dismissButton = { TextButton(enabled = !busy, onClick = onClose) { Text(tr("Cancel")) } }
    )
}
