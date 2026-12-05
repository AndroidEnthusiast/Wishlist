package com.wishlist.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/*
 * A wish, a wishlist or an invitation in a chat, in Quiet: "A white card" (owner, 5 December 2026, big round), the
 * same on both sides, so it reads as a wish and not as text. Drawn inside the card's frame in ChatBubbles.kt.
 */

/** The inside of a white card in a chat: a wish with its picture on top, the others as a tile with lines. */
@Composable
internal fun ChatCard(m: ChatMessage) {
    val c = m.content
    when (c.kind) {
        "wish" -> WishCard(
            c.title, c.price, c.cur, c.img,
            if (c.code.isNotEmpty() && c.wishId > 0L) tr("See it on the list") else if (c.url.isNotBlank()) tr("View in shop") else null
        )
        "list" -> TileCard(
            { if (c.img.isNotBlank()) WishImage(c.img, Modifier.fillMaxSize(), contentScale = ContentScale.Crop) else TileIcon(AppIcons.ListIcon) },
            tr("Wishlist"), c.title,
            (if (c.count == 0) tr("No wishes yet") else if (c.count == 1) tr("1 wish") else tr("%d wishes", c.count)) + " · " + tr("Tap to open")
        )
        "group", "exchange" -> {
            val gx = c.kind == "exchange"
            TileCard(
                { TileIcon(if (gx) AppIcons.Swap else AppIcons.Group) },
                if (gx) tr("Join my gift exchange") else tr("Join my wishlist group"), c.title,
                if (m.mine) tr("Invitation sent") else tr("Tap to join")
            )
        }
        else -> Box(Modifier.padding(12.dp)) { GiftListChatCard(c.title, m.mine, MaterialTheme.colorScheme.onSurface) }
    }
}

/** A wish: its picture on the calm photo surface, then its name, price and what a tap does. */
@Composable
private fun WishCard(title: String, price: Double?, cur: String, img: String, hint: String?) {
    val look = LocalLook.current
    val cs = MaterialTheme.colorScheme
    Column(Modifier.width(240.dp)) {
        Box(Modifier.fillMaxWidth().height(150.dp).background(look.photoSurface(title.hashCode().toLong())), contentAlignment = Alignment.Center) {
            if (img.isNotBlank()) WishImage(img, Modifier.fillMaxSize().padding(10.dp)) else GiftIcon(look.photoInk, 40.dp)
        }
        Column(Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Text(title, color = cs.onSurface, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            price?.let { Text(money(it, cur), color = cs.onSurface, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Bold) }
            if (hint != null) Text(hint, color = cs.primary, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(top = 2.dp))
        }
    }
}

/** A wishlist or an invitation: a tile on the left, what it is (grey), its name, and what a tap does. */
@Composable
private fun TileCard(tile: @Composable () -> Unit, kind: String, title: String, hint: String) {
    val cs = MaterialTheme.colorScheme
    Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(52.dp).clip(Squircle(12.dp)).background(cs.background), contentAlignment = Alignment.Center) { tile() }
        Column(Modifier.padding(start = 12.dp).width(160.dp)) {
            Text(kind, color = cs.onSurfaceVariant, style = MaterialTheme.typography.labelMedium)
            Text(title, color = cs.onSurface, style = MaterialTheme.typography.titleSmall, maxLines = 2, overflow = TextOverflow.Ellipsis)
            Text(hint, color = cs.primary, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun TileIcon(icon: androidx.compose.ui.graphics.vector.ImageVector) {
    Icon(icon, null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(26.dp))
}
