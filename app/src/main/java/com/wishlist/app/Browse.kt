package com.wishlist.app

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

/** Three bars that get shorter: the "sort" icon. */
@Composable
private fun SortIcon(tint: Color) {
    Canvas(Modifier.size(22.dp)) {
        val u = size.width / 24f
        fun bar(w: Float, y: Float) = drawRoundRect(
            color = tint, topLeft = Offset(3f * u, y * u), size = Size(w * u, 3f * u),
            cornerRadius = CornerRadius(1.5f * u, 1.5f * u)
        )
        bar(18f, 5f); bar(12f, 10.5f); bar(6f, 16f)
    }
}

/**
 * Sits next to the category drop-down (what you see and in which order), away from the view buttons (how it looks).
 * Opens the list of orders. When a sort is active it is highlighted and says which one.
 */
@Composable
fun SortButton(mode: String, withStar: Boolean = true, quiet: Boolean = false, withMine: Boolean = false, pill: Boolean = false, onPick: (String) -> Unit) {
    val look = LocalLook.current
    var open by remember { mutableStateOf(false) }
    // Always shows its order, also "Newest" (owner, 2.127: the default showed nothing while the others did), in the
    // same chip as the category button next to it, so the two look alike and line up.
    Box {
        Row(
            // [quiet]: plain text without the filled chip (owner, 2.130: a calmer list top).
            (if (pill) Modifier.semantics { contentDescription = tr("Sort: %s", tr(sortShortName(mode))) }.toolPill { open = true }
            else Modifier.height(40.dp).then(if (quiet) Modifier.clip(RoundedCornerShape(20.dp)) else Modifier.lookChip(look))
                .semantics { contentDescription = tr("Sort: %s", tr(sortShortName(mode))) }
                .clickable { open = true }
                .padding(start = 10.dp, end = 12.dp)),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            // A pill: "Newest ▾" (design reset part 3), the order's name and the arrow, no sort icon.
            if (!pill) { SortIcon(if (quiet) MaterialTheme.colorScheme.onSurface else look.chipContent(false)); Spacer(Modifier.width(6.dp)) }
            Text(
                tr(sortShortName(mode)), style = if (pill) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.labelLarge,
                color = if (quiet || pill) MaterialTheme.colorScheme.onSurface else look.chipContent(false), maxLines = 1, softWrap = false
            )
            if (pill) Icon(AppIcons.ArrowDropDown, null, tint = MaterialTheme.colorScheme.onSurface)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            // A shared list has no "most wanted", so it can't be sorted by it either.
            // "My order" (owner, 16 November 2026) on the lists you can drag in: the order you made by holding and moving.
            ((if (withMine) listOf(ListOrder.MINE to "My order") else emptyList()) + SORT_OPTIONS.filter { withStar || it.first != "star" }).forEach { (key, label) ->
                DropdownMenuItem(
                    text = { Text(tr(label)) }, selected = key == mode,
                    onClick = { open = false; onPick(key) }
                )
            }
        }
    }
}

/** The search box under the top bar. Its X clears the text, and closes the box when it is already empty. */
@Composable
fun SearchField(query: String, onQuery: (String) -> Unit, onClose: () -> Unit) {
    val focus = remember { FocusRequester() }
    val focusManager = LocalFocusManager.current
    LaunchedEffect(Unit) {
        try {
            focus.requestFocus()
        } catch (e: Exception) {
        }
    }
    OutlinedTextField(
        value = query, onValueChange = onQuery, singleLine = true,
        placeholder = { Text(tr("Search your wishes")) },
        leadingIcon = { Icon(AppIcons.Search, null) },
        trailingIcon = {
            IconButton(onClick = { if (query.isNotEmpty()) onQuery("") else onClose() }) {
                Icon(AppIcons.Close, if (query.isEmpty()) tr("Close search") else tr("Clear search"))
            }
        },
        shape = RoundedCornerShape(28.dp),
        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
        keyboardActions = KeyboardActions(onSearch = { focusManager.clearFocus() }),
        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 4.dp).focusRequester(focus)
    )
}
