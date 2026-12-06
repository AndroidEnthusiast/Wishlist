package com.wishlist.app

import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable

/*
 * A list's top (design reset, part 3; owner 4 December 2026, docs/decisions/design-reset.md): the bar ← … Search,
 * Share, ⋮ (List settings, Select wishes, Price changes, Shopping list), with the list's name fading into it once the big name has
 * scrolled away; Search turns the bar into a search field with the keyboard up. Under the cover photo (when chosen):
 * the big name, one grey line "5 wishes · €276.39" (tap: Price changes) and the occasion on its own grey line.
 */

/** The grey line: "5 wishes · €276.39"; only the count when no wish has a price; "No wishes yet" on an empty list. */
fun listLine(wishes: List<Wish>): String {
    val ws = wishes.filter { it.bin == 0L }
    if (ws.isEmpty()) return tr("No wishes yet")
    val count = if (ws.size == 1) tr("1 wish") else tr("%d wishes", ws.size)
    val total = totalValue(ws) ?: return count
    return "$count · $total"
}

/** The top bar of an open list (not while selecting). [titleShown]: 0–1, the name in the bar after scrolling. */
@Composable
internal fun ListTopBar(
    model: ListModel, inShared: Boolean, titleShown: Float, onBack: () -> Unit, onShare: () -> Unit,
    onSettings: () -> Unit, onPrices: () -> Unit, onShopping: () -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    ScreenTop(
        title = Repo.listName, titleShown = titleShown,
        back = { IconButton(onClick = onBack) { Icon(AppIcons.ArrowBack, tr("Back to Home")) } },
        search = TopSearch(model.searching, model.query, { model.query = it }, { model.stopSearch() }),
        menu = listOf(
            TopMenuItem(tr("List settings"), { Icon(AppIcons.Settings, null) }, onSettings),
            TopMenuItem(tr("Select wishes"), { Icon(AppIcons.Check, null) }) { model.startSelecting() },
            TopMenuItem(tr("Price changes"), { HistoryIcon(cs.onSurfaceVariant) }, onPrices)
        ) + listOfNotNull(
            // Your own lists only (owner, 6 December 2026): the Shopping list with only this list's wishes.
            if (!inShared) TopMenuItem(tr("Shopping list"), { Icon(AppIcons.Cart, null) }, onShopping) else null
        )
    ) {
        IconButton(onClick = { model.searching = true }) { Icon(AppIcons.Search, tr("Search this list")) }
        IconButton(onClick = onShare) { Icon(AppIcons.Share, if (inShared) tr("Invite or share") else tr("Share wishlist")) }
    }
}

/**
 * Under the cover: the list's [BigTitle], the grey line (a tap opens Price changes) and the occasion's grey line.
 * [onNameGone]: whether the big name has gone under the bar ([barBottom], px on screen), so the bar shows the name.
 */
@Composable
internal fun ListNameBlock(wishes: List<Wish>, occasion: String?, barBottom: Float, onPrices: () -> Unit, onNameGone: (Boolean) -> Unit) =
    BigTitle(Repo.listName, listLine(wishes), onPrices, tr("Price changes"), listOfNotNull(occasion), barBottom, onNameGone)
