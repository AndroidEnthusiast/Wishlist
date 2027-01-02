package com.wishlist.app

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import java.io.File

/*
 * The Shopping tab's parts (owner, 19 December 2026; docs/decisions/shopping.md "Step 3"). Only drawing: what a tile
 * shows comes from ShopTabModel.
 *  - A tile is the shop's full-colour logo with its name under it (one line, "…" when long; owner chose names).
 *  - Until the logo is on the phone, the tile shows the shop's name in the shop's own colour.
 *  - No icons to tap on the tiles (owner, 19 December 2026: the + and tick felt like "the user is obligated to do
 *    something"): a shop is saved with the bookmark inside it (ShopBrowser.kt) or by holding its tile; All shops shows
 *    a tiny check mark on saved ones.
 *  - 4 across, tiles about 68 dp (72 minus room for the letter strip).
 */

/**
 * One shop as a tile: what it is called, where it goes, its logo (or null), the colour of its name tile, whether it
 * is one you added yourself, whether it is in My shops, and whether it doesn't work right now (My shops only).
 */
internal data class ShopTileData(
    val shop: Shop, val logo: File?, val fill: String?, val own: Boolean, val saved: Boolean = false, val broken: Boolean = false
)

/** A calm colour of its own for a shop without a known colour (always the same for the same name). */
internal fun nameTileColour(name: String, fill: String?): Color {
    fill?.let { f -> try { return Color(android.graphics.Color.parseColor(f)) } catch (e: IllegalArgumentException) { /* below */ } }
    val calm = listOf(0xFF3D5A80, 0xFF6D597A, 0xFF2A9D8F, 0xFFB56576, 0xFF52796F, 0xFF7F5539, 0xFF5E548E, 0xFF355070)
    return Color(calm[Math.floorMod(name.hashCode(), calm.size)])
}

/** Up to two initials of a shop's name ("Albert Heijn" AH, "& Other Stories" OS, "bol.com" B). */
internal fun shopInitials(name: String): String =
    name.split(' ', '-').map { w -> w.firstOrNull { it.isLetterOrDigit() } }.filterNotNull().take(2).joinToString("").uppercase().ifEmpty { "?" }

/** What a shop's tile shows: the list's logo, else the one made (or chosen) when you added it, else its name tile. */
internal fun tileOf(c: android.content.Context, s: Shop, own: Boolean = false): ShopTileData {
    val cat = ShopCatalog.byHost(c, s.host)
    val st = cat?.let { ShopCatalog.state(c, it.id) }
    // Your own picture wins over the list's logo (owner: "add the logo yourself").
    val logo = ShopOwnLogo.file(c, s.host)?.takeIf { own } ?: cat?.let { ShopCatalog.logoFile(c, it.id) } ?: ShopOwnLogo.file(c, s.host)
    return ShopTileData(if (own) s else cat?.shop ?: s, logo, st?.fill ?: ShopOwnLogo.fill(c, s.host), own)
}

@Composable
internal fun rememberTile(s: Shop, own: Boolean = false): ShopTileData {
    val c = LocalContext.current
    return androidx.compose.runtime.remember(s, own, ShopCatalog.version, ShopOwnLogo.version) { tileOf(c, s, own) }
}
