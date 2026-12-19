package com.wishlist.app

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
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

internal val TILE_SIZE = 68.dp
internal val tileShape = RoundedCornerShape(16.dp)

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

@Composable
internal fun ShopTile(t: ShopTileData, size: Dp = TILE_SIZE) {
    val bg = nameTileColour(t.shop.name, t.fill)
    // A white tile on a light page, or a black one on a dark page, gets a thin edge so it doesn't melt into the page.
    val darkPage = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val edge = if (if (darkPage) bg.luminance() < 0.03f else bg.luminance() > 0.8f) Modifier.border(1.dp, MaterialTheme.colorScheme.outlineVariant, tileShape) else Modifier
    Box(Modifier.size(size).clip(tileShape).background(bg).then(edge), contentAlignment = Alignment.Center) {
        if (t.logo != null) {
            // Decoded at the tile's own size (not the 256 px file), so a long grid scrolls smoothly.
            val px = with(LocalDensity.current) { size.roundToPx() }
            AsyncImage(
                ImageRequest.Builder(LocalContext.current).data(t.logo).size(px).memoryCacheKey(t.logo.path + "@" + t.logo.lastModified() + "@" + px).crossfade(false).build(),
                null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop
            )
        }
        // A small tile has the name next to it: its initials only ("AH" for Albert Heijn).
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
    val fs = with(LocalDensity.current) { (size * 0.36f).toSp() }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(text, color = ink, fontWeight = FontWeight.Bold, fontSize = fs, lineHeight = fs, maxLines = 1)
    }
}

/** The shop's name drawn in its colour, until its logo is there (or for good, when no logo exists). */
@Composable
private fun NameTile(name: String, bg: Color, size: Dp) {
    val ink = if (bg.luminance() > 0.55f) Color(0xFF111111) else Color.White
    Box(Modifier.fillMaxSize().padding(4.dp), contentAlignment = Alignment.Center) {
        // Shrinks to fit; a name of more words may take two lines, one word never breaks in half (the layout check).
        androidx.compose.foundation.text.BasicText(
            name, style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold, textAlign = TextAlign.Center, color = ink),
            maxLines = if (name.trim().contains(' ')) 2 else 1, softWrap = name.trim().contains(' '),
            // Sized to the tile, not the phone's text size: a tile is a logo block.
            autoSize = with(LocalDensity.current) {
                androidx.compose.foundation.text.TextAutoSize.StepBased(minFontSize = 7.dp.toSp(), maxFontSize = (size * 0.2f).toSp())
            }
        )
    }
}

/**
 * A shop in the grid: its tile (tap opens the shop; hold it for its sheet: Save to My shops or Remove, owner
 * 19 December 2026) and its name under it. [mark]: a tiny check mark in the corner when the shop is in My shops
 * (All shops only; owner: "a tiny check mark"). A shop that doesn't work now is faded with "Not working right now".
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun GridShop(t: ShopTileData, onTap: (ShopTileData) -> Unit, onHold: (ShopTileData) -> Unit, mark: Boolean = false) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(Modifier.padding(top = 8.dp)) {
            Box(
                Modifier.size(TILE_SIZE).clip(tileShape).alpha(if (t.broken) 0.45f else 1f)
                    .semantics {
                        contentDescription = t.shop.name
                        if (mark && t.saved) stateDescription = tr("In My shops")
                    }
                    .combinedClickable(
                        role = Role.Button, onClickLabel = tr("Open %s", t.shop.name),
                        onLongClickLabel = if (t.saved) tr("Remove from My shops") else tr("Save to My shops"),
                        onLongClick = { onHold(t) }
                    ) { onTap(t) }
            ) { ShopTile(t) }
            if (mark && t.saved) SavedMark(Modifier.align(Alignment.TopEnd).offset(x = 4.dp, y = (-4).dp))
        }
        Text(
            t.shop.name, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Normal,
            color = if (t.broken) cs.onSurfaceVariant else cs.onBackground, maxLines = 1, overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 2.dp, end = 2.dp)
        )
        if (t.broken) Text(
            tr("Not working right now"), style = MaterialTheme.typography.labelSmall, color = cs.onSurfaceVariant,
            maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center, modifier = Modifier.fillMaxWidth().padding(horizontal = 2.dp)
        )
    }
}

/** The tiny check mark on a saved shop's tile: only a sign, nothing to tap (the tile's own tap opens the shop). */
@Composable
private fun SavedMark(modifier: Modifier = Modifier) {
    val look = LocalLook.current
    val ink = if (look.accent.luminance() > 0.5f) Color(0xFF111111) else Color.White
    Box(
        modifier.size(18.dp).shadow(1.dp, CircleShape).clip(CircleShape).background(look.accent)
            .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape),
        contentAlignment = Alignment.Center
    ) { Icon(AppIcons.Check, null, tint = ink, modifier = Modifier.size(11.dp)) }
}

/** The "Add a shop" tile at the end of My shops: a + in a dashed-looking block, and the words under it. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun AddShopTile(onAdd: () -> Unit) {
    val cs = MaterialTheme.colorScheme
    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            Modifier.padding(top = 8.dp).size(TILE_SIZE).clip(tileShape).background(cs.surfaceVariant)
                .border(1.5.dp, cs.outline, tileShape)
                .semantics { contentDescription = tr("Add a shop") }
                .combinedClickable(role = Role.Button) { onAdd() },
            contentAlignment = Alignment.Center
        ) { Icon(AppIcons.Add, null, tint = cs.onSurfaceVariant) }
        Text(
            tr("Add a shop"), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Normal, color = cs.onSurfaceVariant,
            maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(top = 6.dp, start = 2.dp, end = 2.dp)
        )
    }
}

/** Recently opened: one small row of tiles (no names, no +), with "Clear". */
@OptIn(ExperimentalFoundationApi::class)
@Composable
internal fun RecentRow(tiles: List<ShopTileData>, onTap: (ShopTileData) -> Unit, onClear: () -> Unit) {
    val look = LocalLook.current
    Column(Modifier.fillMaxWidth()) {
        Row(Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(start = 16.dp, end = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(tr("Recently opened"), style = MaterialTheme.typography.titleMedium, fontWeight = look.titleWeight, modifier = Modifier.weight(1f))
            TextButton(onClick = onClear) { Text(tr("Clear")) }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            tiles.forEach { t ->
                Box(
                    Modifier.size(48.dp).clip(RoundedCornerShape(12.dp)).semantics { contentDescription = t.shop.name }
                        .combinedClickable(role = Role.Button, onClickLabel = tr("Open %s", t.shop.name)) { onTap(t) }
                ) { ShopTile(t, 48.dp) }
            }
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
