package com.wishlist.app

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/*
 * The rows of a list's settings that open something (Stage D3, owner 5 December 2026; ListSettings.kt): the cover
 * photo (a menu sheet: choose, take, edit, remove), who can see it (rows with a tick, saved at once; owner: "Rows with
 * a tick") and the occasion in one sheet with two steps (owner: "One sheet, two steps": the occasions with a tick, then
 * "Pick a day" and "Pick a month" with ← for Birthday, an anniversary or your own).
 */

/** "Cover photo": its picture (or the photo icon) and "Change" / "None"; a tap opens what you can do with it. */
@Composable
fun CoverRow(snack: SnackbarHostState) {
    val ctx = LocalContext.current
    val key = ListCovers.openKey()
    val cover = remember(ListCovers.version, key) { ListCovers.get(ctx, key) }
    val m = rememberCover(snack)
    val pickers = rememberCoverPickers(m)
    var menu by remember { mutableStateOf(false) }
    Box {
        if (cover != null) SheetRow(
            { Box(Modifier.size(32.dp).clip(Squircle(8.dp))) { WishImage(cover.image, Modifier.size(32.dp), ContentScale.Crop) } },
            tr("Cover photo"), { menu = true }, detail = tr("Change"), tile = false
        ) else SheetRow({ Icon(AppIcons.Gallery, null) }, tr("Cover photo"), { menu = true }, detail = tr("None"))
        DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
            DropdownMenuItem(text = { Text(tr("Choose a photo")) }, leadingIcon = { Icon(AppIcons.Gallery, null) }, onClick = { menu = false; pickers.choose() })
            DropdownMenuItem(text = { Text(tr("Take a photo")) }, leadingIcon = { Icon(AppIcons.Camera, null) }, onClick = { menu = false; pickers.take() })
            if (cover != null) {
                DropdownMenuItem(text = { Text(tr("Edit cover photo")) }, leadingIcon = { Icon(AppIcons.Edit, null) }, onClick = { menu = false; m.adjusting = true })
                DropdownMenuItem(text = { Text(tr("Remove cover photo")) }, leadingIcon = { Icon(AppIcons.Delete, null) }, danger = true, onClick = { menu = false; m.remove() })
            }
        }
    }
    val preview: @Composable (String, HeroEdit, () -> Unit) -> Unit = { img, e, close -> CoverPreview(img, e, close) }
    m.pending?.let { img ->
        HeroEditor(img, HeroEdit(), preview = preview, onSave = { chosen, e -> m.savePending(img, chosen, e) }, onCancel = { m.dropPending(img) })
    }
    if (m.adjusting && cover != null) {
        HeroEditor(
            cover.image, cover.edit, preview = preview,
            onSave = { chosen, e -> m.adjusting = false; m.save(chosen, e) }, onCancel = { m.adjusting = false }
        )
    }
}

/** Who can see your list (the open one): the three rows with a tick, and the link's rows when it has one. */
@Composable
fun PrivacyRows(snack: SnackbarHostState) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val clip = LocalClipboardManager.current
    ListLink.load(ctx)
    Friends.load(ctx)
    val id = Repo.openMine
    val code = Repo.shareCode
    // A list shared with a link before 2.95 wasn't visible to friends: the link choice includes friends, so it is now.
    LaunchedEffect(id, code) {
        if (code != null && !Friends.isVisible(id) && id !in ListLink.off && Config.enabled) {
            try { Friends.setVisible(ctx, id, true) } catch (e: Exception) { Crash.report(e) }
        }
    }
    val pad = Modifier.padding(horizontal = 20.dp)
    if (!Config.enabled) { Box(pad) { Hint(tr("Online sharing isn’t set up in this build yet.")) }; return }
    val now = WhoChoices(id, snack, sheet = true)
    Box(pad) { Hint(tr("They can reserve gifts; you never see what. Private wishes stay hidden.")) }
    if (now == Who.LINK && code != null) {
        SheetGroup(listOf(
            { SheetRow({ Icon(AppIcons.Share, null) }, tr("Share link"), { NameGate.ensureListName { startShare(ctx, scope, snack) } }) },
            {
                SheetRow({ Icon(AppIcons.Copy, null) }, tr("Copy link"), {
                    clip.setText(AnnotatedString(shareLink(code)))
                    scope.launch { snack.showToast(tr("Link copied")) }
                }, detail = shareLink(code))
            }
        ))
        Box(pad) { Hint(tr("Don’t open your own link: you’d see what’s reserved.")) }
    }
    if (now != Who.ME && Sync.photoStatus.isNotEmpty()) Box(pad) { Hint(Sync.photoStatus) }
}

/**
 * The list's occasion as one sheet: "None" and the occasions with a tick (a tap on one without a date saves and
 * closes), then for Birthday, an anniversary or Custom "Pick a day" and "Pick a month" in the same sheet with ←; Custom
 * asks its name above the days. On your own list Birthday takes your birthday from your profile when it is there.
 */
@Composable
fun OccasionSheet(gift: Boolean, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val start = remember { Occasions.ofOpen(ctx) }
    var kind by remember { mutableStateOf<String?>(null) }
    var day by remember { mutableIntStateOf(0) }
    var name by remember { mutableStateOf(if (start?.kind == "own") start.name else "") }
    fun save(o: Occasion?) { if (o != start) Occasions.setOpen(ctx, o); onClose() }
    val k = kind
    PickSheet(
        title = when { k == null -> tr("Occasion"); day == 0 -> tr("Pick a day"); else -> tr("Pick a month") },
        onClose = onClose,
        onBack = if (k == null) null else ({ if (day > 0) day = 0 else kind = null })
    ) {
        if (k == null) {
            MenuRows {
                DropdownMenuItem(text = { Text(tr("None")) }, selected = start == null, onClick = { save(null) })
                (if (gift) Occasions.GIFT_KINDS else Occasions.OWN_KINDS).forEach { c ->
                    DropdownMenuItem(
                        text = { Text(Occasions.choiceLabel(c)) }, selected = start?.kind == c,
                        onClick = {
                            val mine = if (c == "birthday" && !gift) Friends.myBirthday else ""
                            when {
                                !Occasions.asksDate(c) -> save(Occasion(c))
                                mine.isNotEmpty() -> save(Occasion(c, date = mine))
                                else -> { kind = c; day = 0 }
                            }
                        }
                    )
                }
            }
        } else {
            val was = if (start?.kind == k) Occasions.pickerValue(start) else ""
            val (wasMonth, wasDay) = Regex("^(\\d{2})-(\\d{2})$").find(was)?.groupValues?.let { it[1].toInt() to it[2].toInt() } ?: (0 to 0)
            Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                if (k == "own") {
                    OutlinedTextField(
                        name, { name = it.take(Occasions.NAME_MAX) }, label = { Text(tr("Occasion")) },
                        placeholder = { Text(tr("Wedding")) }, singleLine = true, keyboardOptions = Capitalised, modifier = Modifier.fillMaxWidth()
                    )
                }
                fun monthShort(n: Int) = java.time.Month.of(n).getDisplayName(java.time.format.TextStyle.SHORT, java.util.Locale.UK)
                if (day == 0) {
                    (1..31).chunked(7).forEach { row ->
                        Row(Modifier.fillMaxWidth()) {
                            row.forEach { d -> PickCell(d.toString(), d == wasDay, true, Modifier.weight(1f)) { day = d } }
                            repeat(7 - row.size) { Spacer(Modifier.weight(1f)) }
                        }
                    }
                } else {
                    Text("$day …", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    (1..12).chunked(3).forEach { row ->
                        Row(Modifier.fillMaxWidth()) {
                            row.forEach { mo ->
                                // A month without this day (31 → February) can't be picked; 29 February can. Custom
                                // needs its name first.
                                val ok = day <= java.time.Month.of(mo).length(true) && (k != "own" || name.isNotBlank())
                                PickCell(monthShort(mo), mo == wasMonth && day == wasDay, ok, Modifier.weight(1f)) {
                                    val mmdd = "%02d-%02d".format(mo, day)
                                    save(Occasion(k, name = if (k == "own") name.trim() else "", date = if (k == "own") Occasions.ownDate(mmdd) else mmdd))
                                }
                            }
                        }
                    }
                    if (k == "own" && name.isBlank()) Hint(tr("Type the occasion’s name first."))
                }
            }
        }
    }
}
