package com.wishlist.app

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/*
 * A list's settings in Quiet (Stage D3, owner 5 December 2026: "Calm form"; docs/decisions/design-reset.md, last
 * section): one page, the name and the description typed right there in full-width fields with labels in ink, then
 * rows in groups with thin lines: Occasion and Cover photo (each opens a sheet), who can see it as rows with a tick
 * (saved at once), the list's wishes, and the red rows at the bottom. Gen Z chaos keeps its 2.312 page
 * (old/ListSettings.kt). The rows' sheets are in ListSettingsParts.kt.
 */

/**
 * The settings of the list that is open: name, description, occasion, cover, who can see it, its wishes, delete.
 * On a Co-op list: invite people, a new invite link, leave or delete for everyone.
 */
@Composable
fun ListSettingsScreen(snack: SnackbarHostState, onDeleted: (() -> Unit)? = null, asSheet: Boolean = false, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val cs = MaterialTheme.colorScheme
    val shared = Shared.current
    var name by remember { mutableStateOf(Repo.listName) }
    var about by remember { mutableStateOf(Repo.about) }
    var manage by remember { mutableStateOf<String?>(null) }
    var deleteMineDlg by remember { mutableStateOf(false) }
    var copyDlg by remember { mutableStateOf(false) }
    var invitingHere by remember { mutableStateOf(false) }
    var nameSaved by remember { mutableIntStateOf(0) }
    var noteSaved by remember { mutableIntStateOf(0) }
    var occSheet by remember { mutableStateOf(false) }
    val keyboard = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    if (!asSheet) BackHandler(onBack = onBack)

    val body: @Composable (Modifier) -> Unit = { outer ->
        Column(outer.verticalScroll(rememberScrollState()).padding(bottom = 32.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                // The name: the keyboard's tick saves it, with "Saved" by its label (2.88). An empty name isn't saved.
                FieldLabel(tr("Name"), nameSaved)
                OutlinedTextField(
                    name, { name = it }, singleLine = true, modifier = Modifier.fillMaxWidth(),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, capitalization = KeyboardCapitalization.Sentences),
                    keyboardActions = KeyboardActions(onDone = {
                        if (name.isNotBlank()) { Repo.setListName(ctx, name); nameSaved++ }
                        name = Repo.listName
                        keyboard?.hide(); focusManager.clearFocus()
                    })
                )
                if (shared != null) Hint(tr("Everyone on this list sees the new name."))
                Spacer(Modifier.height(8.dp))
                // The description (owner, 2.125): saved by the keyboard's tick and when you leave the field.
                fun saveNote() {
                    if (about.trim() == Repo.about.trim()) return
                    Repo.setAbout(ctx, about); about = Repo.about; noteSaved++
                }
                FieldLabel(tr("Description"), noteSaved)
                OutlinedTextField(
                    about, { about = it.take(ABOUT_MAX) }, maxLines = 5,
                    placeholder = { Text(if (shared != null) tr("Shown at the top of the list.") else tr("Shown at the top of your wishlist.")) },
                    modifier = Modifier.fillMaxWidth().onFocusChanged { if (!it.isFocused) saveNote() },
                    supportingText = { Text("${about.length}/$ABOUT_MAX") },
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done, capitalization = KeyboardCapitalization.Sentences),
                    keyboardActions = KeyboardActions(onDone = { saveNote(); keyboard?.hide(); focusManager.clearFocus() })
                )
            }

            // Occasion and cover photo: rows that open their sheet.
            val occ = Occasions.ofOpen(ctx)
            SheetGroup(listOf(
                {
                    SheetRow(
                        { Icon(AppIcons.Gift, null) }, tr("Occasion"), { occSheet = true },
                        detail = if (occ == null) tr("None") else Occasions.label(occ) + " · " + Occasions.dateText(occ)
                    )
                },
                { CoverRow(snack) }
            ))

            if (shared != null) {
                GroupLabel(tr("Who's on it"))
                SheetGroup(listOfNotNull(
                    { SheetRow({ Icon(AppIcons.Friends, null) }, tr("Invite people"), { invitingHere = true }) },
                    if (shared.owner.isNotEmpty()) ({ SheetRow({ Icon(AppIcons.Refresh, null) }, tr("Make a new invite link"), { manage = "reset" }) }) else null
                ))
                if (invitingHere) SharedShareDialog(snack = snack) { invitingHere = false }
            } else {
                GroupLabel(tr("Who can see it"))
                PrivacyRows(snack)
                if (canCopyFromOthers(ctx, Repo.openMine)) {
                    SheetGroup(listOf(
                        { SheetRow({ Icon(AppIcons.Copy, null) }, tr("Add wishes from your other lists"), { copyDlg = true }) },
                        { SheetRow({ Icon(AppIcons.Share, null) }, tr("Export as plain text"), { shareList(ctx, Repo.wishes) }) }
                    ))
                } else SheetGroup(listOf { SheetRow({ Icon(AppIcons.Share, null) }, tr("Export as plain text"), { shareList(ctx, Repo.wishes) }) })
            }

            // At the bottom, in red: delete your list (you always keep one); leave a Co-op list, or delete it for
            // everyone (only the phone that made it).
            if (shared != null) {
                SheetGroup(listOfNotNull(
                    { SheetRow({ Icon(AppIcons.Leave, null) }, tr("Leave this wishlist"), { manage = "leave" }, danger = true) },
                    if (shared.owner.isNotEmpty()) ({ SheetRow({ Icon(AppIcons.Delete, null) }, tr("Delete for everyone"), { manage = "delete" }, danger = true) }) else null
                ))
            } else if (Repo.mineIds.size > 1) {
                SheetGroup(listOf { SheetRow({ Icon(AppIcons.Delete, null) }, tr("Delete this wishlist"), { deleteMineDlg = true }, danger = true) })
            }
        }
    }
    if (asSheet) ListSettingsSheet(Repo.listName, snack, onBack) { body(Modifier) }
    else Scaffold(
        containerColor = cs.background,
        topBar = {
            ScreenTop(
                title = tr("Wishlist settings"), titleShown = 1f,
                back = { IconButton(onClick = onBack) { Icon(AppIcons.ArrowBack, tr("Back")) } }
            )
        },
        snackbarHost = { AppSnackbarHost(snack) }
    ) { pad -> body(Modifier.padding(pad)) }

    if (occSheet) OccasionSheet(gift = shared != null) { occSheet = false }
    manage?.let { m -> SharedManageDialog(m, onClose = { manage = null }, onGone = { manage = null; (onDeleted ?: onBack)() }) }
    if (copyDlg) {
        val target = Repo.openMine
        CopyWishesDialog(
            target,
            onDone = { ws ->
                copyDlg = false
                Repo.copyInto(ctx, target, ws)
                scope.launch { snack.showToast(if (ws.size == 1) tr("1 wish added") else tr("%d wishes added", ws.size)) }
            },
            onClose = { copyDlg = false }
        )
    }
    if (deleteMineDlg) {
        val id = Repo.openMine
        AlertDialog(
            onDismissRequest = { deleteMineDlg = false },
            title = { Text(tr("Delete “%s”?", Repo.listName)) },
            text = { Text(tr("Deleting this wishlist will move all its wishes to the bin, where they can be restored within 30 days.") + groupNote(ctx, Repo.openMine)) },
            confirmButton = {
                TextButton(danger = true, onClick = {
                    deleteMineDlg = false
                    scope.launch {
                        // Online first (when it has a friends' link), then on the phone.
                        if (Repo.shareCode != null) {
                            try { Sync.unpublish(ctx) } catch (e: Exception) { }
                        }
                        Repo.deleteMine(ctx, id)
                        (onDeleted ?: onBack)()
                    }
                }) { Text(tr("Delete")) }
            },
            dismissButton = { TextButton(onClick = { deleteMineDlg = false }) { Text(tr("Cancel")) } }
        )
    }
}

/** A field's label in ink, with "Saved" at its end after a save ([saves] counts them). */
@Composable
internal fun FieldLabel(text: String, saves: Int) {
    Row(Modifier.fillMaxWidth().padding(top = 8.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        SavedFeedback(saves, compact = true)
    }
}

/** A heading above a group of rows, in ink, lined up with the rows' words. */
@Composable
internal fun GroupLabel(text: String) {
    Text(
        text, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, top = 14.dp)
    )
}

/** A grey line under a field or a group. */
@Composable
internal fun Hint(text: String) {
    Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/**
 * Wishlist settings as a full-width sheet over the list (owner, 17 November 2026, plan step 3): the list's name
 * (on the left in Quiet, centred in Gen Z chaos) with "Wishlist settings" under it, a round X top right; swipe down or X slides it away. Everything saves
 * as you go, so there is no button at the bottom. Messages show inside the sheet.
 */
@Composable
fun ListSettingsSheet(
    title: String, snack: SnackbarHostState, onClose: () -> Unit, subtitle: String = tr("Wishlist settings"), content: @Composable () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    FormSheetHost(onClose) {
        val host = LocalFormHost.current!!
        val tall = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.92f).dp
        androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().height(tall)) {
            Column(Modifier.fillMaxWidth()) {
                androidx.compose.foundation.layout.Box(Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, bottom = 8.dp)) {
                    // Quiet: on the left like every other sheet (owner, 6 December 2026, D6); Gen Z chaos keeps it centred.
                    val left = LocalLook.current.design == "quiet"
                    Column(
                        if (left) Modifier.align(Alignment.CenterStart).padding(start = 8.dp, end = 56.dp) else Modifier.align(Alignment.Center).padding(horizontal = 56.dp),
                        horizontalAlignment = if (left) Alignment.Start else Alignment.CenterHorizontally
                    ) {
                        Text(title, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis)
                        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant)
                    }
                    androidx.compose.runtime.CompositionLocalProvider(LocalInTopBar provides true) {
                        IconButton(onClick = host.close, modifier = Modifier.align(Alignment.CenterEnd)) { Icon(AppIcons.Close, tr("Close")) }
                    }
                }
                androidx.compose.foundation.layout.Box(Modifier.weight(1f).fillMaxWidth().imePadding()) { content() }
            }
            AppSnackbarHost(snack, Modifier.align(Alignment.BottomCenter).navigationBarsPadding())
        }
    }
}
