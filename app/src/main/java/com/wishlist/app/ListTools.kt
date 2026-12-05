package com.wishlist.app

import androidx.compose.foundation.layout.height

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * The tools above the wishes of every list you open (owner, 12 November 2026: "the same tools in the same places"):
 * left what you see and in which order (the category, the sort), right how it looks (the view). Your own lists,
 * collab wishlists and friends' lists all use this row; search is the 🔍 in the top bar.
 *
 * [menuOpen]/[onMenu]: whether the category menu is open (the screen keeps it, so only one copy of a pinned row opens
 * it, see ListScreen's `live`). [onNewCategory]: "New category…" at the bottom of the menu (your own lists only).
 */
@Composable
fun ListTools(
    sel: String, cats: List<String>, countOf: (String) -> Int, onCat: (String) -> Unit,
    menuOpen: Boolean, onMenu: (Boolean) -> Unit,
    sortMode: String, withStar: Boolean, onSort: (String) -> Unit,
    view: String, onView: (String) -> Unit,
    onNewCategory: (() -> Unit)? = null,
    withMine: Boolean = false,
    // "All ▾" "Newest ▾" as pills (design reset part 3, owner 4 December 2026; your own and Co-op lists for now).
    pills: Boolean = false
) {
    Row(
        Modifier.fillMaxWidth().padding(top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: what you see and in which order (category, sort). Right: how it looks (view buttons).
        Row(Modifier.weight(1f), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f, fill = false)) {
                // Plain text, no filled chip (owner, 2.130: a calmer top).
                Row(
                    (if (pills) Modifier.toolPill { onMenu(true) }
                    else Modifier.clip(RoundedCornerShape(20.dp)).clickable { onMenu(true) }
                        .padding(start = 8.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        catLabel(sel), style = if (pills) MaterialTheme.typography.bodyMedium else MaterialTheme.typography.titleMedium,
                        maxLines = 1, overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false).widthIn(max = 200.dp)
                    )
                    Icon(AppIcons.ArrowDropDown, tr("Choose category"))
                }
                DropdownMenu(expanded = menuOpen, onDismissRequest = { onMenu(false) }) {
                    (listOf("All") + cats).forEach { c ->
                        // Editing categories is in the wish form's "Edit categories" (2.110), not a long press here.
                        // Like the sort sheet next to it (owner, 5 December 2026, D3): dark words, lines between the
                        // rows, the count in grey at the right and a tick on the chosen one.
                        DropdownMenuItem(
                            text = { Text(catLabel(c), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            trailingIcon = {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        "${countOf(c)}", style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = 8.dp)
                                    )
                                    // The tick's room on every row, so the counts line up.
                                    if (c != sel) Spacer(Modifier.width(22.dp))
                                }
                            },
                            selected = c == sel, onClick = { onCat(c); onMenu(false) }
                        )
                    }
                    if (onNewCategory != null) DropdownMenuItem(
                        text = { Text(tr("New category…")) },
                        leadingIcon = { Icon(AppIcons.Add, null) },
                        onClick = { onMenu(false); onNewCategory() }
                    )
                }
            }
            // Room between the category and the sort button (owner, 2.127: they touched).
            Spacer(Modifier.width(8.dp))
            SortButton(sortMode, withStar = withStar, quiet = !pills, withMine = withMine, pill = pills, onPick = onSort)
            Spacer(Modifier.width(8.dp))
        }
        // One icon that switches between Grid and Rows (design reset, owner 3 December 2026; Large cards went).
        ViewMenuButton(view, onView)
    }
}

/**
 * "All ⌄" and "Newest ⌄" as in the design reset (owner, 5 December 2026, D3): a plain white pill, no outline, 36 dp,
 * inside a 48 dp area you can tap.
 */
@Composable
internal fun Modifier.toolPill(onClick: () -> Unit): Modifier {
    val cs = MaterialTheme.colorScheme
    return height(48.dp).clip(RoundedCornerShape(24.dp)).clickable(onClick = onClick).padding(vertical = 6.dp)
        .clip(RoundedCornerShape(18.dp)).background(cs.surfaceVariant).padding(start = 14.dp, end = 8.dp)
}
