package com.wishlist.app.ui

import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.layout.ContentScale
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.wishlist.app.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import coil.compose.AsyncImage

/* The sheets of Shops: adding a shop of your own, a shop that doesn't work now, and your own logo. */

/** "Add a shop": its web address; the name and the logo fill themselves. */
@Composable
internal fun AddShop(m: ShopTabModel, onClose: () -> Unit) = Sheet(onClose, tr("Add a shop")) { sheet ->
    val ctx = LocalContext.current
    val focus = remember { FocusRequester() }
    var address by remember { mutableStateOf(m.addStart.takeIf { '.' in it && ' ' !in it }.orEmpty()) }
    var name by remember { mutableStateOf("") }
    var typed by remember { mutableStateOf(false) }
    var logo by remember { mutableStateOf<String?>(null) }
    var wrong by remember { mutableStateOf<String?>(null) }
    var moving by remember { mutableStateOf<String?>(null) }
    val guess = remember(address, ShopCatalog.version) { guessShop(ctx, address) }
    val photos = rememberPhotoPick { p -> if (p != null) moving = p else wrong = tr("Couldn’t use that photo. Try another one.") }
    LaunchedEffect(guess?.name) { if (!typed) name = guess?.name ?: m.addStart.takeIf { '.' !in it }.orEmpty() }
    LaunchedEffect(address, name) { sheet.unsaved = address.isNotBlank() && address != m.addStart }
    DisposableEffect(Unit) { onDispose { logo?.let { ImageStore.delete(ctx, it) } } }
    FocusSoon(focus)
    fun add() {
        when (val r = if (guess == null) "" else m.addShop(name.trim().ifEmpty { guess.name }, address, logo)) {
            null -> { logo = null; sheet.close() }
            "" -> wrong = tr("Fill in a web address, like shop.com")
            else -> wrong = tr("%s is already in My shops", r)
        }
    }
    Column(Modifier.fillMaxWidth()) {
        Field(tr("Web address"), address, { address = it; wrong = null }, hint = "shop.com", error = wrong, type = KeyboardType.Uri, caps = KeyboardCapitalization.None, focus = focus, onDone = ::add)
        guess?.let { g ->
            Row(Modifier.padding(top = 16.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                val l = logo
                if (l != null) AsyncImage(l, tr("Your logo"), Modifier.size(64.dp).clip(RoundedCornerShape(15.dp)), contentScale = ContentScale.Crop)
                else ShopLogo(rememberTile(g), Modifier.size(64.dp))
                Field(tr("Name"), name, { name = it.take(30); typed = true }, Modifier.weight(1f), hint = g.name)
            }
            if (ShopCatalog.byHost(ctx, g.host) == null) ValueLine(tr("Choose your own logo"), icon = Icons.photo) { photos.choose() }
        }
        Box(Modifier.height(16.dp))
        BigButton(tr("Add shop"), enabled = address.isNotBlank()) { add() }
    }
    moving?.let { src ->
        PhotoEditor(src, PhotoFor.LOGO, onCancel = { moving = null; ImageStore.delete(ctx, src) }) { out ->
            moving = null; if (out != src) ImageStore.delete(ctx, src); logo?.let { ImageStore.delete(ctx, it) }; logo = out
        }
    }
}

/** The shop an address stands for: the one from the shop list, or its own name ("yest.com" is "Yest"); null while it isn't an address yet. */
internal fun guessShop(c: android.content.Context, address: String): Shop? {
    val host = shopHost(address) ?: return null
    ShopCatalog.byHost(c, host)?.let { return it.shop }
    return Shop(nameFromHost(host), "https://$host/")
}

/** "www.Yest.com/nl/" is "yest.com"; null when it isn't a web address (yet). */
internal fun shopHost(address: String): String? =
    Regex("^((?:[a-z0-9-]+\\.)+[a-z]{2,})(?:[:/?#].*)?$").find(address.trim().lowercase().removePrefix("https://").removePrefix("http://").removePrefix("www."))?.groupValues?.get(1)

internal fun nameFromHost(host: String): String = host.substringBefore('.').replaceFirstChar { it.uppercase() }

/** A shop of yours the app can't open now. */
@Composable
internal fun NotWorking(m: ShopTabModel, t: ShopTileData) = Sheet({ m.sheetFor = null }, tr("%s isn’t working in the app right now", t.shop.name)) { sheet ->
    Column(Modifier.fillMaxWidth()) {
        Small(tr("We check every day if it works again. Until then you can open it in Chrome."), size = 15.5f)
        Box(Modifier.height(16.dp))
        BigButton(tr("Open in Chrome"), icon = Icons.open) { m.openInChrome(t.shop) }
        PlainButton(tr("Remove from My shops"), Modifier.fillMaxWidth(), danger = true) { sheet.close(); m.toggle(t) }
    }
}

/** "Change logo" of a shop of your own: choose a photo and place it in the square. */
@Composable
internal fun LogoPick(m: ShopTabModel) {
    val ctx = LocalContext.current
    var moving by remember { mutableStateOf<String?>(null) }
    val photos = rememberPhotoPick { p -> moving = p; if (p == null) m.logoFor = null }
    val s = m.logoFor
    LaunchedEffect(s) { if (s != null) photos.choose() }
    moving?.let { src ->
        PhotoEditor(src, PhotoFor.LOGO, onCancel = { moving = null; m.logoFor = null; ImageStore.delete(ctx, src) }) { out ->
            moving = null; if (out != src) ImageStore.delete(ctx, src)
            if (s != null) m.logoChosen(s, out) else ImageStore.delete(ctx, out)
        }
    }
}
