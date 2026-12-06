package com.wishlist.app

import androidx.compose.foundation.background
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.layout.height
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * What you can do with one wish (owner, 12 November 2026): the ⋮ on every wish card opens this sheet from the bottom,
 * the same in every view and on every list, instead of a small drop-down that differed per view. At the top the wish
 * itself (photo, name, price), so it's clear which one; then big rows with icons, like the profile sheet.
 *
 * One shape on every list (owner, 1 December 2026: the Co-op sheet and your own "didn't feel the same"): the main
 * action on its own card at the top (Reserve on Co-op and friends' lists; on your own lists Mark as bought and Mark as
 * received), then Edit, Share, Move or copy… in that order, then the extras of that list (your own: Private, Price
 * history; someone else's: Add to my wishlist, Chat about this wish). Only what applies shows. Selecting several
 * wishes is a long press (ListScreen). The design reset (owner, 3 December 2026): the bin left the card; Delete is a
 * red row in its own group at the very bottom (lists you can delete from).
 */
class WishActions(
    /** Reserve or Unreserve (collab wishlists and friends' lists), or null. */
    val reserve: Reserving? = null,
    val onEdit: (() -> Unit)? = null,
    val onMove: (() -> Unit)? = null,
    /** Your own lists: Private and Mark as owned. */
    val own: Boolean = false,
    /** Your own lists: the wish's price history. */
    val onHistory: (() -> Unit)? = null,
    /** Share as a gift idea (someone else's list or a collab wishlist) instead of as your wish. */
    val shareAsIdea: Boolean = false,
    /**
     * "All your wishes" (owner, 12 November 2026): the wish may be on several of your lists, so Private, I have it and
     * the move to Received gifts go to every copy; null: the wish of the list that is open.
     */
    val everywhere: Everywhere? = null,
    /** Someone else's wish whose owner is your friend: "Chat about this wish" (owner, 20 November 2026). */
    val chatAbout: (() -> Unit)? = null,
    /** Delete (the red row at the bottom; design reset, owner 3 December 2026): lists you can delete from. */
    val onDelete: (() -> Unit)? = null,
    /**
     * "Category" (owner, 4 December 2026: it left the Add a wish form): on the list that is open, which you can edit.
     * The sheet turns into the list's categories; one tap sets it.
     */
    val category: Boolean = false
)

/** What the sheet does to every copy of a wish (All your wishes). */
class Everywhere(val lists: List<String>, val setPrivate: (Boolean) -> Unit, val setOwned: (Boolean) -> Unit, val received: () -> Unit)

/** The rows of the sheet for [w], in order, as (key, label): the checks read this to keep the order fixed. */
fun wishSheetRows(w: Wish, a: WishActions): List<String> = buildList {
    when (a.reserve?.state) {
        null -> if (a.reserve != null) add("reserve")
        true -> add("unreserve")
        false -> {} // someone else reserved it: nothing to do
    }
    // Your own lists (owner, 1 December 2026): "I have it" became two exact rows. A wish marked "Owned" before (the
    // old choice, dimmed on the list) keeps its "I have it" switch so it can be un-ticked.
    if (a.own) { if (w.got) add("have") else { add("bought"); add("received") } }
    if (a.onEdit != null) add("edit")
    add("share")
    if (a.onMove != null) add("move")
    if (a.category && a.onEdit != null) add("category")
    if (a.own) add("private")
    // Your own lists and Co-op lists (owner, 6 December 2026; CoopHistory).
    if (a.onHistory != null) add("history")
    // Someone else's wish (a friend's, a group member's, a gift exchange's or a collab wishlist's): copy it into one of
    // your own lists (owner, 18 November 2026).
    if (a.shareAsIdea) add("addmine")
    if (a.chatAbout != null) add("chat")
    if (a.onDelete != null) add("delete")
}

/**
 * The rows of a wish's sheet in grouped cards (2.210), the same three on every list (owner, 1 December 2026): the main
 * action (reserve, or bought and received), the usual three (edit, share, move), then the extras of that list.
 * The order inside each group stays [wishSheetRows]'s.
 */
fun sheetGroups(rows: List<String>): List<List<String>> {
    val main = setOf("reserve", "unreserve", "bought", "received", "have")
    val usual = setOf("edit", "share", "move")
    // Delete on its own at the bottom, away from the rest (owner, 3 December 2026).
    val last = setOf("delete")
    val other = main + usual + last
    return listOf(rows.filter { it in main }, rows.filter { it in usual }, rows.filter { it !in other }, rows.filter { it in last })
        .filter { it.isNotEmpty() }
}

/**
 * Whether tapping [row] closes the sheet: the switches don't (Private; "I have it" when it is on, a tap turns it
 * off), so you see them flip (owner, 15 November 2026). Everything else opens something else and closes it.
 */
fun sheetRowCloses(row: String, w: Wish): Boolean = when (row) {
    "private", "category" -> false
    "have" -> !w.got
    else -> true
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WishSheet(w: Wish, a: WishActions, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    // Every row that opens something else closes the sheet first, then does its thing. The switches (Private, and
    // turning "I have it" off) don't: the sheet stays open and the switch flips (owner, 15 November 2026: closing on
    // Private was "very annoying"); tapping it again is the undo.
    fun then(f: () -> Unit): () -> Unit = { onClose(); f() }
    fun keep(row: String, f: () -> Unit): () -> Unit = if (sheetRowCloses(row, w)) then(f) else f
    // Found the ⋮: its one-time tip is done (MoreTip.kt).
    androidx.compose.runtime.LaunchedEffect(Unit) { MoreTip.finish(ctx) }
    // Category (owner, 4 December 2026): the sheet shows the list's categories in place of its rows.
    var picking by androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf(false) }
    var newCat by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    var editCats by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    ModalBottomSheet(
        onDismissRequest = onClose,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = cs.surface
    ) {
        Column(Modifier.fillMaxWidth().navigationBarsPadding().padding(bottom = 16.dp)) {
            // The wish itself.
            Row(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                val look = LocalLook.current
                Box(Modifier.size(56.dp).clip(RoundedCornerShape(if (look.design == "quiet") 14.dp else 12.dp)).then(if (look.design == "quiet") Modifier.background(look.photoSurface(w.id)) else Modifier)) {
                    if (w.image.isNotBlank()) {
                        // Quiet (2.207): the whole photo on the light photo surface, as on the cards.
                        if (look.design == "quiet") PhotoStage(w.image, w.label, small = true)
                        else WishImage(w.image, Modifier.size(56.dp), ContentScale.Crop)
                    } else Box(Modifier.size(56.dp), contentAlignment = Alignment.Center) { PlaceholderIcon("gift", 28.dp, if (look.design == "quiet") look.photoInk else MaterialTheme.colorScheme.onSurfaceVariant) }
                }
                Column(Modifier.padding(start = 16.dp).weight(1f)) {
                    Text(
                        // In ink, never grey: which wish you're changing (owner, 5 December 2026, D3).
                        w.label, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold,
                        color = cs.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis
                    )
                    w.price?.let { p ->
                        // Quiet (2.207): the price as on the card, with its change.
                        if (LocalLook.current.design == "quiet") PriceLine(w, MaterialTheme.typography.titleMedium)
                        else Text(money(p, w.currency), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
                    }
                    // On several of your lists: say so (owner: otherwise "From which list?" makes no sense).
                    a.everywhere?.lists?.takeIf { it.size > 1 }?.let { ls ->
                        Text(
                            tr("On %1\$d lists: %2\$s", ls.size, ls.joinToString(", ") { Repo.mineName(it) }),
                            style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
            HorizontalDivider(Modifier.padding(vertical = 8.dp), color = cs.outlineVariant)
            // Quiet (2.210): the rows in grouped cards (doing, on/off, information), each icon in a tinted tile.
            @Composable
            fun rowContent(row: String) = when (row) {
                "reserve" -> SheetRow({ Icon(AppIcons.Bag, null, tint = cs.primary) }, tr("Reserve"), then { a.reserve?.set?.invoke(true) })
                "unreserve" -> SheetRow({ Icon(AppIcons.Bag, null, tint = cs.onSurfaceVariant) }, tr("Unreserve"), then { a.reserve?.set?.invoke(false) })
                "edit" -> SheetRow({ Icon(AppIcons.Edit, null, tint = cs.onSurfaceVariant) }, tr("Edit"), then { a.onEdit?.invoke() })
                "share" -> SheetRow({ Icon(AppIcons.Share, null, tint = cs.onSurfaceVariant) }, tr("Share"), then { shareItem(ctx, w, idea = a.shareAsIdea) })
                "move" -> SheetRow({ Icon(AppIcons.Swap, null, tint = cs.onSurfaceVariant) }, tr("Move or copy…"), then { a.onMove?.invoke() })
                "addmine" -> SheetRow({ Icon(AppIcons.Add, null, tint = cs.onSurfaceVariant) }, tr("Add to my wishlist"), then { AddToMine.ask(w) })
                "chat" -> SheetRow({ Icon(AppIcons.Chat, null, tint = cs.onSurfaceVariant) }, tr("Chat about this wish"), then { a.chatAbout?.invoke() })
                "private" -> SheetRow(
                    { PrivacyEye(w.priv, cs.onSurfaceVariant, Modifier.size(24.dp)) }, tr("Private"),
                    keep("private") { a.everywhere?.setPrivate?.invoke(!w.priv) ?: togglePrivate(ctx, w) },
                    checked = w.priv
                )
                // Mark as bought (owner, 1 December 2026; Bought.kt): "What did you pay?", then Bought & received.
                "bought" -> SheetRow({ Icon(AppIcons.Bag, null, tint = cs.onSurfaceVariant) }, tr("Mark as bought"), then { ReceivedFlow.ask(w, everywhere = a.everywhere != null) })
                // Mark as received (was "I have it", owner 20 November 2026): straight to Bought & received with the
                // "Got it!" stamp; "Moved to Bought & received" offers Undo.
                "received" -> SheetRow(
                    { Icon(AppIcons.Gift, null, tint = cs.onSurfaceVariant) }, tr("Mark as received"),
                    then { a.everywhere?.received?.invoke() ?: ReceivedFlow.receive(ctx, w) }
                )
                // A wish marked "Owned" before (the old choice): its switch, to un-tick it.
                "have" -> SheetRow(
                    { Icon(AppIcons.Check, null, tint = cs.onSurfaceVariant) }, tr("I have it"),
                    keep("have") { a.everywhere?.setOwned?.invoke(false) ?: OwnedFlow.toggle(ctx, w) },
                    checked = true
                )
                "history" -> SheetRow({ HistoryIcon(cs.onSurfaceVariant) }, tr("Price history"), then { a.onHistory?.invoke() })
                // Straight to the bin with Undo; only a shared wishlist asks first (DeleteFlow).
                "delete" -> SheetRow({ Icon(AppIcons.CardDelete, null, tint = cs.error) }, tr("Delete"), then { a.onDelete?.invoke() }, danger = true)
                "category" -> SheetRow({ Icon(AppIcons.ListIcon, null, tint = cs.onSurfaceVariant) }, tr("Category"), keep("category") { picking = true }, detail = categoryDetail(w.category))
                else -> {}
            }
            if (picking) CategoryPicker(
                w.category, onBack = { picking = false }, onPick = { setWishCategory(ctx, w, it); onClose() },
                onNew = { newCat = true }, onEdit = { editCats = true }
            )
            else for (g in sheetGroups(wishSheetRows(w, a))) SheetGroup(g.map { r -> { rowContent(r) } })
        }
    }
    // A category made here is the wish's at once.
    if (newCat) CategoryDialog(onAdded = { setWishCategory(ctx, w, it); onClose() }) { newCat = false }
    if (editCats) EditCategoriesScreen { editCats = false }
}

/** One row of a sheet (the profile sheet and the wish sheet): an icon, a label, perhaps a tick box. 52 dp tall. */
@Composable
fun SheetRow(
    icon: @Composable () -> Unit, label: String, onClick: () -> Unit, checked: Boolean? = null, danger: Boolean = false,
    // A line under the label (2.212: the current Visibility, or what a choice means), and a tick on the chosen choice.
    detail: String? = null, chosen: Boolean? = null,
    // A picture of its own (a friend's photo, a wish's picture; owner, 22 November 2026: pickers as sheets) instead
    // of an icon in a tinted tile: drawn as it is, 32 dp, so the rows' lines still start after it.
    tile: Boolean = true, enabled: Boolean = true,
    // Drawn under the label instead of [detail] (the piggy with "Saved €65.00" on Bought & received).
    under: (@Composable () -> Unit)? = null
) {
    val look = LocalLook.current
    val quiet = look.design == "quiet"
    val inGroup = LocalInSheetGroup.current && quiet
    Row(
        Modifier.fillMaxWidth().padding(horizontal = if (inGroup) 0.dp else 12.dp).heightIn(min = 52.dp)
            .clip(if (inGroup) androidx.compose.ui.graphics.RectangleShape else RoundedCornerShape(14.dp))
            .clickable(enabled = enabled, onClick = onClick).padding(horizontal = if (inGroup) 14.dp else 12.dp)
            .then(if (enabled) Modifier else Modifier.alpha(0.5f)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (!tile) Box(Modifier.size(32.dp), contentAlignment = Alignment.Center) { icon() }
        // Quiet: the icon on its own in your colour, red for something that removes (owner, 5 December 2026, D3: bare
        // icons in every sheet, as in the prototype; the tinted tiles of 2.210 went).
        else if (quiet) BareIcon(danger = danger, icon = icon)
        else icon()
        Column(Modifier.padding(start = if (quiet) 14.dp else 16.dp, top = 6.dp, bottom = 6.dp).weight(1f)) {
            Text(
                label, style = MaterialTheme.typography.bodyLarge.copy(textAlign = androidx.compose.ui.text.style.TextAlign.Start),
                color = if (danger) look.scheme.error else look.scheme.onSurface
            )
            if (under != null) under()
            else if (detail != null) Text(
                detail, style = MaterialTheme.typography.bodySmall.copy(textAlign = androidx.compose.ui.text.style.TextAlign.Start),
                color = look.scheme.onSurfaceVariant
            )
        }
        if (chosen == true) Icon(AppIcons.Check, tr("Chosen"), tint = look.scheme.primary, modifier = Modifier.size(22.dp))
        // On or off: a switch in Quiet (owner, 14 November 2026: like App settings), a tick box elsewhere.
        if (checked != null) {
            if (quiet) Switch(checked = checked, onCheckedChange = null)
            else Checkbox(checked = checked, onCheckedChange = null)
        }
    }
}

/** True for rows inside a [SheetGroup] (Quiet draws them flush in the group's card). */
val LocalInSheetGroup = androidx.compose.runtime.compositionLocalOf { false }

/**
 * Rows grouped in one rounded card with hairlines between them (Quiet, 2.210, owner 15 November 2026); other styles
 * keep their rows as they were.
 */
@Composable
fun SheetGroup(
    rows: List<@Composable () -> Unit>, onPage: Boolean = false, inset: androidx.compose.ui.unit.Dp = 16.dp,
    // [lineStart]: where the thin lines between rows start (after a 32 dp icon; 72 after a 44 dp photo).
    lineStart: androidx.compose.ui.unit.Dp = 60.dp
) {
    val look = LocalLook.current
    if (look.design != "quiet") { rows.forEach { it() }; return }
    // [onPage]: on a screen's grey page rather than in a sheet ([pageGroupFill]).
    val bg = if (onPage) look.pageGroupFill() else look.groupFill()
    // [inset]: 0 inside a form, whose fields already keep their distance from the edge.
    Column(Modifier.fillMaxWidth().padding(horizontal = inset, vertical = 6.dp).clip(Squircle(18.dp)).background(bg)) {
        androidx.compose.runtime.CompositionLocalProvider(LocalInSheetGroup provides true, LocalRowLines provides null) {
            rows.forEachIndexed { i, row ->
                if (i > 0) Box(
                    Modifier.padding(start = lineStart).fillMaxWidth().height(1.dp)
                        .background(if (onPage) look.pageGroupLine() else look.groupLine())
                )
                row()
            }
        }
    }
}

/* The small pop-up menu (PopMenu, 16 November 2026) went on 21 November 2026: every menu is a sheet (MenuSheet.kt). */

