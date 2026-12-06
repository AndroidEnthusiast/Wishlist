package com.wishlist.app

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/** How many lines of the shop's description show before "More" (owner, 6 December 2026). */
const val ABOUT_LINES = 4

/** What the wish page shows under "About this product": the shop's description, or null for none. */
fun aboutText(w: Wish): String? = w.about.trim().takeIf { it.isNotEmpty() }

/**
 * "About this product" on a wish's own page (owner, 6 December 2026, the deep dive; docs/decisions/experience-review.md
 * "The shop's description"): what the shop says, 4 lines, then "More". For you and for friends; never on cards or on
 * the web pages. Plain text only (Text, never HTML: it comes from a shop's page).
 */
@Composable
internal fun AboutProduct(w: Wish, ink: Color, modifier: Modifier = Modifier) {
    val text = aboutText(w) ?: return
    var open by rememberSaveable(w.id) { mutableStateOf(false) }
    var longer by rememberSaveable(w.id) { mutableStateOf(false) }
    Column(modifier.fillMaxWidth()) {
        Text(tr("About this product"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold, color = ink)
        Text(
            text, style = MaterialTheme.typography.bodyLarge, color = ink,
            maxLines = if (open) Int.MAX_VALUE else ABOUT_LINES, overflow = TextOverflow.Ellipsis,
            onTextLayout = { if (!open && it.hasVisualOverflow) longer = true },
            modifier = Modifier.padding(top = 6.dp)
        )
        if (longer) TextButton({ open = !open }, Modifier.padding(top = 4.dp)) { Text(if (open) tr("Less") else tr("More")) }
    }
}
