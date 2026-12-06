package com.wishlist.app

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * Sold out (owner, 30 November and 6 December 2026; docs/decisions/five-features.md part 2): a grey "Sold out" label
 * on the wish's picture, on every card (your lists, Co-op lists, a friend's list) and on its own page, in both styles;
 * the page also says "Sold out at shop.com" under the price. Only the price check sets it (StockWatch).
 */

/** The wish is marked sold out. */
val Wish.soldOut: Boolean get() = sold > 0L

/** The grey line under the price on a wish's page, or null when it isn't sold out. */
fun soldLine(w: Wish): String? {
    if (!w.soldOut) return null
    // Only a real web address names the shop (another person's link may be anything).
    val shop = shopLink(w)?.let { host(it) }.orEmpty()
    return if (shop.isNotBlank() && !shop.contains('/')) tr("Sold out at %s", shop) else tr("Sold out")
}

/**
 * The grey label on a picture. Quiet: a calm grey pill with white words; Gen Z chaos: the same words in its own look (a
 * grey block with the black outline). [small]: the Rows view's small photo.
 */
@Composable
fun SoldOutLabel(modifier: Modifier = Modifier, small: Boolean = false) {
    val look = LocalLook.current
    val words = tr("Sold out")
    val quiet = look.design == "quiet"
    val shape = if (quiet) RoundedCornerShape(50) else look.buttonShape
    Text(
        words,
        color = Color.White, fontSize = if (small) 10.sp else 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1,
        modifier = modifier.semantics { contentDescription = words }.clip(shape)
            .background(if (quiet) Color(0xD95F6368) else Color(0xFF6B6B6B))
            .then(if (quiet) Modifier else Modifier.border(1.5.dp, Color.Black, shape))
            .padding(horizontal = if (small) 6.dp else 8.dp, vertical = if (small) 2.dp else 3.dp)
    )
}
