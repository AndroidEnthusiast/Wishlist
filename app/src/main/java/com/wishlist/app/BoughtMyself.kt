package com.wishlist.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/**
 * "Bought myself" on Bought & received (owner, 6 December 2026, `docs/decisions/experience-review.md`): tick what you
 * bought on list [listId] ("What did you buy?"), then "What did you pay?" with today's prices filled in, then the
 * piggy bank when it was cheaper. The same steps and state holder as the Shopping list's "Mark as bought"
 * (ShoppingModel.kt), so both save the same way (Repo.receiveEverywhere, `self`).
 */
@Composable
fun BoughtMyselfSheet(listId: String, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val st = remember(listId) { ShoppingState(ctx, listId) }
    LaunchedEffect(listId) { st.load() }
    var choosing by remember(listId) { mutableStateOf(true) }
    val open = ShoppingList.open(st.wishes)
    if (choosing) PickSheet(
        tr("What did you buy?"), onClose = onClose,
        note = tr("Tick the wishes you bought yourself. Next, you can say what you paid."),
        action = tr("Next"), actionEnabled = st.ticked.isNotEmpty(),
        onAction = { choosing = false; st.askMark(open.filter { it.id in st.ticked }) }
    ) {
        if (open.isEmpty()) PickNote(tr("This wishlist has no wishes left to buy."))
        else SheetGroup(open.map { w ->
            { SheetRow({ PickWishPhoto(w) }, w.label, { st.toggle(w.id) }, chosen = w.id in st.ticked, tile = false) }
        })
    }
    else if (st.marking != null) MarkSheet(st) { st.saveMarks() }
    else st.piggy?.let { PiggyDialog(it) { st.piggyDone(); onClose() } }
    // Cancelled "What did you pay?", or saved without a saving: done.
    if (!choosing && st.marking == null && st.piggy == null) LaunchedEffect(Unit) { onClose() }
}
