package com.wishlist.app

import androidx.compose.foundation.clickable
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/**
 * You and your settings (owner, 17 November 2026: a tall sheet from your picture top right). Quiet (big round, owner
 * 5 December 2026: "Rows in groups"): you at the top (photo, name, About me; tap: Profile; Share gives your friend
 * code), then one white group with Gifts I reserved, Shopping list, Bought & received (with "Saved"), Notifications and Bin, and one
 * with Theme and App settings, bare icons as in every sheet; the version at the bottom. Gen Z chaos keeps its tiles
 * (old/Account.kt).
 */
@Composable
fun AccountSheet(
    onClose: () -> Unit, onProfile: () -> Unit, onReserved: () -> Unit, onReceived: () -> Unit,
    onBin: () -> Unit, onSettings: () -> Unit, onNotes: () -> Unit = {}, onTheme: () -> Unit = onSettings,
    onShopping: () -> Unit = {}
) {
    val ctx = LocalContext.current
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val version = remember {
        try { ctx.packageManager.getPackageInfo(ctx.packageName, 0).versionName.orEmpty() } catch (e: Exception) { "" }
    }
    FormSheetHost(onClose, menu = true) {
        val tall = (androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.92f).dp
        // A menu: no ✕ (owner, 21 November 2026); swipe it down or tap outside.
        Column(Modifier.fillMaxWidth().height(tall).verticalScroll(rememberScrollState()).navigationBarsPadding()) {
            // You: photo, name and About me; tap for Profile. Share gives your friend code.
            Row(
                Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp).clip(Squircle(18.dp)).background(look.groupFill()),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    Modifier.weight(1f).clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onProfile).padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Avatar(Friends.myPhoto, Shared.lastName, 56.dp, ring = Iconic.myRing)
                    Column(Modifier.padding(start = 14.dp).weight(1f)) {
                        Text(Shared.lastName.ifBlank { tr("Add your name") }, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(Friends.myBio.ifBlank { tr("Profile") }, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
                val code = Friends.state?.code.orEmpty()
                if (Config.enabled && code.isNotEmpty()) {
                    androidx.compose.foundation.layout.Spacer(Modifier.size(8.dp))
                    TextButton(onClick = { Friends.shareCode(ctx, code) }, modifier = Modifier.padding(end = 6.dp)) { Text(tr("Share")) }
                }
            }
            val saved = savedTotal(Repo.myBin)
            SheetGroup(listOf(
                { SheetRow({ Icon(AppIcons.Bag, null) }, tr("Gifts I reserved"), onReserved) },
                // Your open wishes by shop (owner, 6 December 2026), next to what you bought.
                { SheetRow({ Icon(AppIcons.Cart, null) }, tr("Shopping list"), onShopping) },
                {
                    // "Saved €65.00" with the pink piggy (owner, 4 December 2026).
                    SheetRow({ Icon(AppIcons.Gift, null) }, tr("Bought & received"), onReceived, under = saved?.let { v -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            PiggyIcon(16.dp)
                            Text(tr("Saved %s", v), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp))
                        }
                    } })
                },
                { SheetRow({ Icon(AppIcons.Notifications, null) }, tr("Notifications"), onNotes) },
                { SheetRow({ Icon(AppIcons.Delete, null) }, tr("Bin"), onBin) }
            ))
            SheetGroup(listOf(
                { SheetRow({ Icon(AppIcons.Palette, null) }, tr("Theme"), onTheme) },
                { SheetRow({ Icon(AppIcons.Settings, null) }, tr("App settings"), onSettings) }
            ))
            if (version.isNotEmpty()) Text(
                tr("Version %s", version), style = MaterialTheme.typography.labelMedium, color = cs.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp), textAlign = androidx.compose.ui.text.style.TextAlign.Center
            )
        }
    }
}
