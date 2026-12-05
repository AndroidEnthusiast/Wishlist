package com.wishlist.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/*
 * A friend's list, its top (design reset part 5; owner 4 December 2026, docs/decisions/design-reset.md): the bar
 * ← … Search, ⋮ ("Remove this list", only when it can be removed), the name fading into the bar once the big name has
 * scrolled away; under the cover the big name and one grey line with only the count ("4 wishes": a friend's total
 * isn't for givers), then "Wishlist of …" and the occasion. On a friend's page with one list: a heading
 * "Birthday · 4 wishes ›" instead (› opens the full list).
 */

/** The grey line of a friend's list: the count only. */
fun friendLine(wishes: List<Wish>): String {
    val n = wishes.count { it.bin == 0L && it.id != ABOUT_ITEM_ID }
    return when (n) {
        0 -> tr("No wishes yet")
        1 -> tr("1 wish")
        else -> tr("%d wishes", n)
    }
}

/** The bar of a friend's list. [onRemove]: null when the list can't be removed (it came with the friend). */
@Composable
internal fun FriendListTopBar(
    st: FriendListState, title: String, titleShown: Float, onBack: (() -> Unit)?, onRemove: (() -> Unit)?,
    extraAction: (@Composable () -> Unit)?
) {
    ScreenTop(
        title = title, titleShown = titleShown,
        back = { if (onBack != null) IconButton(onClick = onBack) { Icon(AppIcons.ArrowBack, tr("Back")) } else MenuSlot() },
        search = TopSearch(st.searching, st.query, { st.query = it }, { st.stopSearch() }),
        menu = listOfNotNull(onRemove?.let { TopMenuItem(tr("Remove this list"), { Icon(AppIcons.Delete, null) }, it) })
    ) {
        extraAction?.invoke()
        IconButton(onClick = { st.searching = true }) { Icon(AppIcons.Search, tr("Search this list")) }
    }
}

/** On a friend's page with one list: "Birthday" with "4 wishes ›" at the right; the whole row opens the full list. */
@Composable
internal fun FriendListHeading(name: String, line: String, onFull: () -> Unit) {
    val look = LocalLook.current
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(top = 18.dp).clip(RoundedCornerShape(12.dp))
            .clickable(onClickLabel = tr("Open the whole list"), role = Role.Button, onClick = onFull)
            .heightIn(min = 48.dp).padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            name, style = MaterialTheme.typography.titleLarge, fontWeight = look.titleWeight, maxLines = 2,
            overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f)
        )
        Text(line, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, maxLines = 1)
        Icon(AppIcons.Chevron, null, tint = cs.onSurfaceVariant, modifier = Modifier.size(18.dp))
    }
}
