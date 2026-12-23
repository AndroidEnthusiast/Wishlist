package com.wishlist.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

/**
 * The bottom bar's + outside a list (owner, 23 December 2026, mock-up A2 "Outlined"; docs/decisions/design-reset.md,
 * last section): choosing what to make is not a ⋮ menu, so it has its own look. Add a wish is the one filled button; a
 * wishlist, group and gift exchange are outlined cards with a bold name and one line with what you get out of it;
 * Import wishes is a line of words at the bottom. The menu page of the + sheet (PlusSheet.kt). Gen Z chaos keeps its
 * own (old/BottomBar.kt). Without the server only Wishlist shows.
 */
@Composable
fun PlusMenuPage(onWish: () -> Unit, onNew: (String) -> Unit, onImport: () -> Unit = {}) {
    Column(
        Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).navigationBarsPadding()
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        PlusAddButton(onWish)
        PlusCard(AppIcons.ListIcon, tr("Wishlist"), tr("Save wishes from any shop")) { onNew("mine") }
        if (Config.enabled) {
            PlusCard(AppIcons.Group, tr("Wishlist group"), tr("Always know what to give each other")) { onNew("group") }
            PlusCard(AppIcons.Exchange, tr("Gift exchange"), tr("Draw names and exchange gifts")) { onNew("exchange") }
        }
        LinkButton(onClick = onImport, modifier = Modifier.align(Alignment.CenterHorizontally).heightIn(min = 48.dp)) {
            Icon(AppIcons.Swap, null, modifier = Modifier.padding(end = 8.dp).size(20.dp))
            Text(tr("Import wishes from another app"))
        }
    }
}

/** The one main action: as wide as the cards and with their corners, filled in your colour. */
@Composable
private fun PlusAddButton(onClick: () -> Unit) {
    val look = LocalLook.current
    Row(
        Modifier.fillMaxWidth().pressScale().clip(Squircle(20.dp)).background(look.accent)
            .clickable(role = Role.Button, onClick = onClick).heightIn(min = 60.dp).padding(horizontal = 16.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(AppIcons.Add, null, tint = look.onAccent, modifier = Modifier.size(24.dp))
        Text(tr("Add a wish"), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = look.onAccent)
    }
}

/** One thing to make: a thin outline, a small icon in your colour, its name in bold and one line on what you get out of it. */
@Composable
private fun PlusCard(icon: ImageVector, name: String, what: String, onClick: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    val shape = Squircle(20.dp)
    Row(
        Modifier.fillMaxWidth().pressScale().clip(shape).border(1.5.dp, LocalLook.current.groupLine(), shape)
            .clickable(role = Role.Button, onClick = onClick).heightIn(min = 76.dp).padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalArrangement = Arrangement.spacedBy(16.dp), verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, null, tint = cs.primary, modifier = Modifier.size(24.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(name, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = cs.onSurface)
            Text(what, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant)
        }
    }
}
