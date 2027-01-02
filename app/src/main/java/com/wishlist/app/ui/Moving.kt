package com.wishlist.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wishlist.app.*

/* Moving or copying wishes to another wishlist: one sheet (docs/decisions/overhaul.md). */

@Composable
internal fun MoveOrCopy() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val motion = LocalCardMotion.current
    val ids = MoveFlow.choosing ?: MoveFlow.picking ?: return
    val ws = Repo.wishes.filter { it.id in ids }
    val one = MoveFlow.picking == null && ws.size == 1
    val can = mayMove(ids)
    var copy by remember { mutableStateOf(MoveFlow.picking != null && MoveFlow.copying || !can) }
    var naming by remember { mutableStateOf(false) }
    val here = Shared.active
    val own = remember(Repo.mineVersion, Repo.mineIds, here) { Repo.allMine(ctx).filter { here != null || it.id != Repo.openMine } }
    val together = Shared.lists.filter { it.code != here }
    Sheet(onClose = { MoveFlow.choosing = null; MoveFlow.picking = null }) { st ->
        fun put(to: String) {
            MoveFlow.copying = copy; MoveFlow.choosing = null; MoveFlow.picking = ids
            st.close()
            motion?.fly(ids, peel = copy) { MoveFlow.start(ctx, to, ids, scope) } ?: MoveFlow.start(ctx, to, ids, scope)
        }
        if (naming) {
            var name by remember { mutableStateOf("") }
            var wrong by remember { mutableStateOf(false) }
            val f = remember { androidx.compose.ui.focus.FocusRequester() }
            val make = { if (name.isBlank()) wrong = true else put(createOwnWishlist(ctx, name.trim(), "", emptyList(), null)) }
            Step(tr("New wishlist")) { naming = false }
            Field(tr("Name"), name, { name = it.take(60); wrong = false }, error = if (wrong) tr("What is this wishlist called?") else null, focus = f, onDone = make)
            FocusSoon(f)
            BigButton(if (copy) tr("Create and copy") else tr("Create and move"), Modifier.padding(top = 14.dp), onTap = make)
            return@Sheet
        }
        if (one) {
            Title(tr("Move or copy"), size = 24f)
            Segments(listOf(tr("Move"), tr("Copy")), if (copy) 1 else 0, Modifier.padding(top = 12.dp)) { n -> if (n == 1 || can) copy = n == 1 }
            Small(
                if (!can) tr("Someone reserved this wish, so it can’t leave this wishlist. You can copy it.") else if (copy) tr("The wish will be on both wishlists.") else tr("The wish leaves this wishlist."),
                Modifier.padding(top = 10.dp, bottom = 8.dp), size = 15f
            )
        } else {
            val n = wishesLabel(ws.size)
            Title(if (copy) tr("Copy %s to", n) else tr("Move %s to", n), Modifier.padding(bottom = 8.dp), size = 24f)
            if (!can) Small(tr("Someone reserved one of them, so they can’t leave this wishlist. You can copy them."), Modifier.padding(bottom = 8.dp), size = 15f)
        }
        own.forEachIndexed { i, d ->
            val l = d.wishes.filter { it.bin == 0L }
            RowItem(Repo.mineName(d.id), sub = wishesLabel(l.size), i = i, max = 2, minHeight = 66.dp, lead = { Tile(coverOf(ctx, "m:${d.id}", l)) }) { put(d.id) }
        }
        together.forEachIndexed { i, l ->
            val names = SharedPeople.cached(ctx, l.code).orEmpty().map { it.name }.filter { it.isNotBlank() }
            RowItem(l.name, sub = if (names.isEmpty()) null else tr("With %s", joinNames(names)), i = own.size + i, max = 2, minHeight = 66.dp, lead = { RoundIcon(Icons.group, 50.dp, i) }) { put(MoveAcross.collabKey(l.code)) }
        }
        RowItem(tr("New wishlist"), i = own.size + together.size, minHeight = 66.dp, lead = { NoPhotoYet(Modifier.size(50.dp, 54.dp), 14.dp, plus = true) }) { naming = true }
    }
}

/** A wishlist's small picture in a row. */
@Composable
private fun Tile(c: CoverLook) {
    val u = c.own.ifBlank { c.pics.firstOrNull().orEmpty() }
    if (u.isBlank()) NoPhotoYet(Modifier.size(50.dp, 54.dp), 14.dp) else Photo(u, Modifier.size(50.dp, 54.dp), 14.dp)
}

/** "Noor", "Noor and Alex", "Noor, Alex and Mum". */
internal fun joinNames(n: List<String>): String = when (n.size) {
    0 -> ""
    1 -> n[0]
    else -> tr("%1\$s and %2\$s", n.dropLast(1).joinToString(", "), n.last())
}

/* What just happened, each with Undo. */
@Composable
internal fun UndoMessages(snack: androidx.compose.material3.SnackbarHostState) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val motion = LocalCardMotion.current
    suspend fun undone(text: String): Boolean {
        snack.currentSnackbarData?.dismiss()
        return snack.showToast(text, tr("Undo")) == androidx.compose.material3.SnackbarResult.ActionPerformed
    }
    val t = DeleteFlow.undoable
    LaunchedEffect(t) { if (t != null) { if (undone(tr("1 wish moved to the bin"))) { motion?.arriveAgain(listOf(t.wish.id)); DeleteFlow.undo(ctx) } else DeleteFlow.finish(t) } }
    val many = DeleteFlow.undoableMany
    LaunchedEffect(many) { if (many != null) { if (undone(tr("%s moved to the bin", wishesLabel(many.size)))) { motion?.arriveAgain(many.map { it.wish.id }); DeleteFlow.undoMany(ctx) } else DeleteFlow.finishMany(many) } }
    val d = MoveFlow.done
    LaunchedEffect(d) {
        if (d == null) return@LaunchedEffect
        if (d.ids.isEmpty()) { snack.showToast(d.failed ?: tr("Couldn’t move. Check your connection.")); MoveFlow.finish(d); return@LaunchedEffect }
        val text = if (d.copied) tr("%1\$s copied to %2\$s", wishesLabel(d.ids.size), shortName(d.toName)) else tr("%1\$s moved to %2\$s", wishesLabel(d.ids.size), shortName(d.toName))
        if (undone(text + (d.failed?.let { ". " + tr("Some couldn’t move.") + " " + it } ?: ""))) MoveFlow.undo(ctx, d, scope) else MoveFlow.finish(d)
    }
    val rc = ReceivedFlow.moved
    LaunchedEffect(rc) { if (rc != null) { if (undone(tr("%s moved to Bought and received", wishesLabel(rc.ids.size)) + rc.saved?.let { ". " + tr("You saved %s", it) }.orEmpty())) ReceivedFlow.undo(ctx) else if (ReceivedFlow.moved === rc) ReceivedFlow.done() } }
    val ad = AddToMine.done
    LaunchedEffect(ad) { if (ad != null) { if (undone(tr("Added to %s", Repo.mineName(ad.first)))) AddToMine.undo(ctx, ad.first, ad.second); AddToMine.done = null } }
}

/** "Add to my wishlist": which one. With one wishlist it goes there at once. */
@Composable
internal fun AddToMineSheet() {
    val ctx = LocalContext.current
    val w = AddToMine.asking ?: return
    fun add(id: String) { AddToMine.done = id to AddToMine.add(ctx, id, w) }
    if (Repo.mineIds.size == 1) { LaunchedEffect(w) { AddToMine.asking = null; add(Repo.mineIds.first()) }; return }
    Sheet({ AddToMine.asking = null }, tr("Add to my wishlist")) { st ->
        WishLine(w)
        Gap(8.dp)
        Repo.mineIds.forEachIndexed { i, id ->
            val l = remember(id, Repo.mineVersion) { Repo.mine(ctx, id).wishes.filter { it.bin == 0L } }
            RowItem(Repo.mineName(id), sub = wishesLabel(l.size), i = i, max = 2, minHeight = 66.dp, lead = { Tile(coverOf(ctx, "m:$id", l)) }) { add(id); st.close() }
        }
    }
}
