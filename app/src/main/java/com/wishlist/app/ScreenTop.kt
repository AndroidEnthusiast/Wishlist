package com.wishlist.app

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/*
 * The screen top, one part for every screen (Stage D1, owner 4 December 2026; docs/STYLE.md "Shared parts"): the bar
 * ← … icons without circles and ⋮ (a sheet), the screen's name fading into the bar once the [BigTitle] has scrolled
 * away; search turns the bar into a search field with the keyboard up. Under it the [BigTitle]: the big name and one
 * grey line. Built from the list's top (2.313) and a friend's list's top (2.317), which now both use it.
 */

/** One row of the ⋮ sheet. */
internal class TopMenuItem(val label: String, val icon: @Composable () -> Unit, val onClick: () -> Unit)

/** The bar's search: while [on] the bar is a search field for [query]; its ← runs [onClose]. */
internal class TopSearch(val on: Boolean, val query: String, val onQuery: (String) -> Unit, val onClose: () -> Unit)

/**
 * The bar of a screen. [titleShown]: 0–1, the [title] in the bar after scrolling (1 when there is no big title).
 * [back]: the ← (or a [MenuSlot]); [actions]: the icons, left of ⋮; [menu]: the ⋮ sheet's rows, no ⋮ when empty.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ScreenTop(
    title: String, titleShown: Float, back: @Composable () -> Unit, search: TopSearch? = null,
    menu: List<TopMenuItem> = emptyList(), actions: @Composable () -> Unit = {}
) {
    val cs = MaterialTheme.colorScheme
    val colors = TopAppBarDefaults.topAppBarColors(containerColor = cs.background)
    if (search != null && search.on) {
        TopAppBar(
            title = { ListSearchField(search.query, search.onQuery) },
            navigationIcon = { IconButton(onClick = search.onClose) { Icon(AppIcons.ArrowBack, tr("Close search")) } },
            colors = colors, large = false
        )
        return
    }
    val shown by animateFloatAsState(titleShown, tween(200), label = "barTitle")
    var open by remember { mutableStateOf(false) }
    TopAppBar(
        title = { Box(Modifier.alpha(shown)) { ScreenTitle(title) } },
        navigationIcon = back, colors = colors, large = false,
        actions = {
            actions()
            if (menu.isNotEmpty()) Box {
                IconButton(onClick = { open = true }) { Icon(AppIcons.MoreVert, tr("More options")) }
                DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
                    menu.forEach { m ->
                        DropdownMenuItem(text = { Text(m.label) }, leadingIcon = m.icon, onClick = { open = false; m.onClick() })
                    }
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
 * The big title: the big [name], the grey [line] ([onLine]: its tap, with [lineLabel] for screen readers) and more grey
 * [lines]. [onNameGone]: whether the big name has gone under the bar ([barBottom], px on screen), so the bar shows it.
 */
@Composable
internal fun BigTitle(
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
        // No line: nothing under the name (Profile, an empty Messages).
        if (line.isNotEmpty()) Text(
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
