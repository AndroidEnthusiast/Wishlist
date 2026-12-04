package com.wishlist.app

import android.content.Context
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/*
 * A wish's category, from its ⋮ (owner, 4 December 2026: Category left the Add a wish form, design reset part 7). The
 * wish's sheet turns into the open list's categories: "No category", each category (the chosen one ticked), then New
 * category and Edit categories. One tap sets it and closes the sheet.
 */

/** The category of [w] on the list that is open becomes [cat] ("" = no category). */
fun setWishCategory(ctx: Context, w: Wish, cat: String) {
    if (w.category != cat) Repo.replace(ctx, w.copy(category = cat), base = w)
}

/** What the Category row says under its name: the wish's category, or "No category". */
fun categoryDetail(cat: String): String = if (cat.isBlank()) tr("No category") else catLabel(cat)

/** The categories, inside the wish's sheet. [onBack]: back to the sheet's rows. */
@Composable
fun CategoryPicker(current: String, onBack: () -> Unit, onPick: (String) -> Unit, onNew: () -> Unit, onEdit: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) { Icon(AppIcons.ArrowBack, tr("Back")) }
            Text(tr("Category"), style = MaterialTheme.typography.titleMedium)
        }
        val options = listOf("" to tr("No category")) + Repo.cats.map { it to catLabel(it) }
        SheetGroup(options.map { (key, name) ->
            @Composable { SheetRow({ Icon(AppIcons.ListIcon, null, tint = cs.onSurfaceVariant) }, name, { onPick(key) }, chosen = key == current) }
        })
        SheetGroup(listOf(
            { SheetRow({ Icon(AppIcons.Add, null, tint = cs.onSurfaceVariant) }, tr("New category"), onNew) },
            { SheetRow({ Icon(AppIcons.Edit, null, tint = cs.onSurfaceVariant) }, tr("Edit categories"), onEdit) }
        ))
    }
}
