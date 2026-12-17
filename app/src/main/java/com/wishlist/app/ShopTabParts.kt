package com.wishlist.app

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import java.io.File

/*
 * The shopping tab's parts (owner, 17 December 2026; docs/decisions/shopping.md "Step 2"). Only drawing: what a tile
 * shows comes from ShopTabModel (ShopTabModel.kt).
 *  - A tile is the shop's full-colour logo, no name under it (owner: "Logo only, like Giftful"); its name is read out.
 *  - Until the logo is on the phone, the tile shows the shop's name in the shop's own colour (owner: "Name tile").
 *  - About 72 dp, 4½ across, so the half tile shows there is more (owner).
 */

internal val TILE_SIZE = 72.dp
internal val tileShape = RoundedCornerShape(16.dp)

/** One shop as a tile: what it is called, where it goes, its logo (or null) and the colour of its name tile. */
internal data class ShopTileData(val shop: Shop, val logo: File?, val fill: String?, val own: Boolean)

/** A calm colour of its own for a shop without a known colour (always the same for the same name). */
internal fun nameTileColour(name: String, fill: String?): Color {
    fill?.let { f -> try { return Color(android.graphics.Color.parseColor(f)) } catch (e: IllegalArgumentException) { /* below */ } }
    val calm = listOf(0xFF3D5A80, 0xFF6D597A, 0xFF2A9D8F, 0xFFB56576, 0xFF52796F, 0xFF7F5539, 0xFF5E548E, 0xFF355070)
    return Color(calm[Math.floorMod(name.hashCode(), calm.size)])
}

@Composable
internal fun ShopTile(t: ShopTileData, size: Dp = TILE_SIZE) {
    val bg = nameTileColour(t.shop.name, t.fill)
    // A white tile on a light page, or a black one on a dark page (Rituals in dark mode), gets a thin edge so it
    // doesn't melt into the page.
    val darkPage = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val edge = if (if (darkPage) bg.luminance() < 0.03f else bg.luminance() > 0.8f) Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, tileShape) else Modifier
    Box(Modifier.size(size).clip(tileShape).then(edge), contentAlignment = Alignment.Center) {
        if (t.logo != null) AsyncImage(t.logo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        // A small tile (A–Z, search) has the name next to it: its initials only ("AH" for Albert Heijn).
        else if (size < 56.dp) Initials(shopInitials(t.shop.name), bg, size)
        else NameTile(t.shop.name, bg, size)
    }
}

/** Up to two initials of a shop's name ("Albert Heijn" AH, "& Other Stories" OS, "bol.com" B). */
internal fun shopInitials(name: String): String =
    name.split(' ', '-').map { w -> w.firstOrNull { it.isLetterOrDigit() } }.filterNotNull().take(2).joinToString("").uppercase().ifEmpty { "?" }

@Composable
private fun Initials(text: String, bg: Color, size: Dp) {
    val ink = if (bg.luminance() > 0.55f) Color(0xFF111111) else Color.White
    // Sized to the tile, not the phone's text size, so large text can't push it out (as ShopIcon's letter).
    val fs = with(androidx.compose.ui.platform.LocalDensity.current) { (size * 0.36f).toSp() }
    Box(Modifier.fillMaxSize().background(bg), contentAlignment = Alignment.Center) {
        Text(text, color = ink, fontWeight = FontWeight.Bold, fontSize = fs, lineHeight = fs, maxLines = 1)
    }
}

/** The shop's name drawn in its colour, until its logo is there (or for good, when no sharp logo exists). */
@Composable
private fun NameTile(name: String, bg: Color, size: Dp) {
    val ink = if (bg.luminance() > 0.55f) Color(0xFF111111) else Color.White
    Box(Modifier.fillMaxSize().background(bg).padding(4.dp), contentAlignment = Alignment.Center) {
        // Shrinks to fit ("The North Face" was cut off); a name of more words may take two lines, one word never
        // breaks in half (the layout check).
        androidx.compose.foundation.text.BasicText(
            name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = ink),
            maxLines = if (name.trim().contains(' ')) 2 else 1, softWrap = name.trim().contains(' '),
            // Sized to the tile, not the phone's text size: a tile is a logo block (large text broke "Michael" in two).
            autoSize = with(androidx.compose.ui.platform.LocalDensity.current) {
                androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 7.dp.toSp(), maxFontSize = (size * 0.2f).toSp())
            }
        )
    }
}

/** A tile you can tap (opens the shop) and, for your own shops, long press (remove). */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun TapTile(t: ShopTileData, onOpen: (Shop) -> Unit, onLong: ((ShopTileData) -> Unit)? = null, size: Dp = TILE_SIZE) {
    Box(
        Modifier.size(size).clip(tileShape)
            .semantics { contentDescription = t.shop.name }
            .combinedClickable(
                role = Role.Button, onClickLabel = tr("Open %s", t.shop.name),
                onLongClickLabel = if (onLong != null) tr("Remove %s", t.shop.name) else null,
                onLongClick = onLong?.let { { it(t) } }
            ) { onOpen(t.shop) }
    ) { ShopTile(t, size) }
}

/** The + tile: Add shop. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AddShopTile(onAdd: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Box(
        Modifier.size(TILE_SIZE).clip(tileShape).background(cs.surfaceVariant).border(1.5.dp, cs.outline, tileShape)
            .semantics { contentDescription = tr("Add shop") }
            .combinedClickable(role = Role.Button) { onAdd() },
        contentAlignment = Alignment.Center
    ) { Icon(AppIcons.Add, null, tint = cs.onSurfaceVariant) }
}

/** A shelf: its title (and "See all" or "Clear" on the right), then its tiles swiped sideways. */
@Composable
internal fun Shelf(
    title: String, tiles: List<ShopTileData>, onOpen: (Shop) -> Unit,
    action: String? = null, onAction: (() -> Unit)? = null, onLong: ((ShopTileData) -> Unit)? = null,
    onAdd: (() -> Unit)? = null
) {
    val look = LocalLook.current
    Column(Modifier.fillMaxWidth().padding(top = 8.dp)) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(title, style = MaterialTheme.typography.titleMedium, fontWeight = look.titleWeight, modifier = Modifier.weight(1f))
            if (action != null && onAction != null) TextButton(onClick = onAction) { Text(action) }
        }
        Row(
            Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 16.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            tiles.forEach { TapTile(it, onOpen, if (it.own) onLong else null) }
            if (onAdd != null) AddShopTile(onAdd)
        }
    }
}

/** A row in the A–Z list and in search: the small tile, then the name. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun ShopRow(t: ShopTileData, onOpen: (Shop) -> Unit, detail: String? = null) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().heightIn(min = 56.dp).combinedClickable(role = Role.Button) { onOpen(t.shop) }
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        ShopTile(t, 44.dp)
        Column(Modifier.weight(1f)) {
            Text(t.shop.name, style = MaterialTheme.typography.bodyLarge, maxLines = 1)
            if (detail != null) Text(detail, style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, maxLines = 1)
        }
    }
}

/** "Logos download on Wi-Fi" with "Download now" (owner): while logos are missing. */
@Composable
internal fun LogosLine(downloading: Boolean, onNow: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(horizontal = 16.dp).heightIn(min = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            if (downloading) tr("Downloading the logos…") else tr("Logos download on Wi-Fi"),
            style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.weight(1f)
        )
        if (!downloading) TextButton(onClick = onNow) { Text(tr("Download now")) }
    }
}

/** What a shop's tile shows: the list's logo, else the one made when you added it, else its name tile. */
internal fun tileOf(c: android.content.Context, s: Shop, own: Boolean = false): ShopTileData {
    val cat = ShopCatalog.byHost(c, s.host)
    val st = cat?.let { ShopCatalog.state(c, it.id) }
    val logo = cat?.let { ShopCatalog.logoFile(c, it.id) } ?: ShopOwnLogo.file(c, s.host)
    return ShopTileData(if (own) s else cat?.shop ?: s, logo, st?.fill ?: ShopOwnLogo.fill(c, s.host), own)
}

@Composable
internal fun rememberTile(s: Shop, own: Boolean = false): ShopTileData {
    val c = LocalContext.current
    return androidx.compose.runtime.remember(s, own, ShopCatalog.version, ShopOwnLogo.version) { tileOf(c, s, own) }
}
