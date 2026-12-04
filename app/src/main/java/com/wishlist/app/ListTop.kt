package com.wishlist.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/*
 * A list's top (design reset, part 3; owner 4 December 2026, docs/decisions/design-reset.md): the bar ← … Search,
 * Share, ⋮ (List settings, Select wishes, Price changes), with the list's name fading into it once the big name has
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
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ListTopBar(
    model: ListModel, inShared: Boolean, titleShown: Float, onBack: () -> Unit, onShare: () -> Unit,
    onSettings: () -> Unit, onPrices: () -> Unit
) {
    val cs = MaterialTheme.colorScheme
    val colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background)
    if (model.searching) {
        TopAppBar(
            title = { ListSearchField(model.query, { model.query = it }) },
            navigationIcon = { IconButton(onClick = { model.stopSearch() }) { Icon(AppIcons.ArrowBack, tr("Close search")) } },
            colors = colors, large = false
        )
        return
    }
    val shown by animateFloatAsState(titleShown, tween(200), label = "barTitle")
    var menu by remember { mutableStateOf(false) }
    TopAppBar(
        title = { Box(Modifier.alpha(shown)) { ScreenTitle(Repo.listName) } },
        navigationIcon = { IconButton(onClick = onBack) { Icon(AppIcons.ArrowBack, tr("Back to Home")) } },
        colors = colors, large = false,
        actions = {
            IconButton(onClick = { model.searching = true }) { Icon(AppIcons.Search, tr("Search this list")) }
            IconButton(onClick = onShare) { Icon(AppIcons.Share, if (inShared) tr("Invite or share") else tr("Share wishlist")) }
            Box {
                IconButton(onClick = { menu = true }) { Icon(AppIcons.MoreVert, tr("More options")) }
                DropdownMenu(expanded = menu, onDismissRequest = { menu = false }) {
                    DropdownMenuItem(text = { Text(tr("List settings")) }, leadingIcon = { Icon(AppIcons.Settings, null) }, onClick = { menu = false; onSettings() })
                    DropdownMenuItem(text = { Text(tr("Select wishes")) }, leadingIcon = { Icon(AppIcons.Check, null) }, onClick = { menu = false; model.startSelecting() })
                    DropdownMenuItem(text = { Text(tr("Price changes")) }, leadingIcon = { HistoryIcon(cs.onSurfaceVariant) }, onClick = { menu = false; onPrices() })
                }
            }
        }
    )
}

/** The search field in the bar, with the keyboard up at once; its ✕ clears the words. */
@Composable
internal fun ListSearchField(query: String, onQuery: (String) -> Unit) {
    val focus = remember { FocusRequester() }
    val fm = LocalFocusManager.current
    LaunchedEffect(Unit) { runCatching { focus.requestFocus() } }
    OutlinedTextField(
        value = query, onValueChange = onQuery, singleLine = true,
        placeholder = { Text(tr("Search this list"), maxLines = 1) },
        trailingIcon = if (query.isEmpty()) null else ({
            IconButton(onClick = { onQuery("") }) { Icon(AppIcons.Close, tr("Clear search")) }
        }),
        shape = RoundedCornerShape(28.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { fm.clearFocus() }),
        modifier = Modifier.fillMaxWidth().padding(end = 12.dp).focusRequester(focus)
    )
}

/**
 * Under the cover: the list's big name, the grey line (a tap opens Price changes) and the occasion's grey line.
 * [onNameGone]: whether the big name has gone under the bar ([barBottom], px on screen), so the bar shows the name.
 */
@Composable
internal fun ListNameBlock(wishes: List<Wish>, occasion: String?, barBottom: Float, onPrices: () -> Unit, onNameGone: (Boolean) -> Unit) =
    NameBlock(Repo.listName, listLine(wishes), onPrices, tr("Price changes"), listOfNotNull(occasion), barBottom, onNameGone)

/** The big name, the grey [line] ([onLine]: its tap, with [lineLabel] for screen readers) and more grey [lines]. */
@Composable
internal fun NameBlock(
    name: String, line: String, onLine: (() -> Unit)?, lineLabel: String?, lines: List<String>, barBottom: Float,
    onNameGone: (Boolean) -> Unit
) {
    val look = LocalLook.current
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Text(
            name, style = MaterialTheme.typography.headlineMedium, fontWeight = look.titleWeight,
            maxLines = 3, overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp)
                .onGloballyPositioned { c -> onNameGone(c.boundsInRoot().bottom <= barBottom + 1f) }
        )
        Text(
            line, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp).clip(RoundedCornerShape(8.dp))
                .then(if (onLine != null) Modifier.clickable(onClickLabel = lineLabel, role = Role.Button, onClick = onLine) else Modifier)
                .padding(horizontal = 4.dp, vertical = 4.dp)
        )
        lines.forEach { l ->
            Text(
                l, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant,
                maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.padding(horizontal = 4.dp)
            )
        }
    }
}
