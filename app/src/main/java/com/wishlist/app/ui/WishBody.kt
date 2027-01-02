package com.wishlist.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.wishlist.app.BrokenPhotos
import com.wishlist.app.ImageViewer
import com.wishlist.app.LocalWishDeco
import com.wishlist.app.ShopSizes
import com.wishlist.app.Wish
import com.wishlist.app.WishPageModel
import com.wishlist.app.WishPageSource
import com.wishlist.app.aboutText
import com.wishlist.app.isOnline
import com.wishlist.app.label
import com.wishlist.app.money
import com.wishlist.app.pickSize
import com.wishlist.app.priceDoubt
import com.wishlist.app.priceDropped
import com.wishlist.app.shopLink
import com.wishlist.app.showToast
import com.wishlist.app.sizeLine
import com.wishlist.app.soldLine
import com.wishlist.app.tr
import com.wishlist.app.wishPageDetails
import kotlinx.coroutines.launch

/** A wish's own page ("Beside the price", owner 1 January 2027): the photo as an object, name, price next to its shop, text. */
@Composable
internal fun WishBody(w: Wish, src: WishPageSource, page: WishPageModel, snack: SnackbarHostState, rise: GraphicsLayerScope.() -> Float) {
    val k = ink
    val own = src.kind == "own"
    val edit = src.actions(w)?.onEdit
    val reserve = if (own) null else src.reserve(w)
    val code = src.deco?.code.orEmpty()
    val act = if (reserve != null) rememberReserve(w, code, reserve.state, src.owner, reserve.set, src.setCount?.let { f -> { n -> f(w, n) } }) { src.deco?.onBadge?.invoke(w) } else null
    Box(Modifier.fillMaxSize().backdrop(k)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(top = 56.dp, bottom = if (act?.state != null) 130.dp else 56.dp).windowInsetsPadding(WindowInsets.navigationBars)) {
            BigPhoto(w)
            Column(Modifier.fillMaxWidth().graphicsLayer { translationY = rise() }.padding(horizontal = if (k.chaos) 16.dp else 22.dp).padding(top = 22.dp).loudCard(k, 1).padding(if (k.chaos) 16.dp else 0.dp)) {
                Title(w.label, size = 23f, max = 8)
                PriceAndShop(w, src, snack)
                Facts(w, src)
                Reacted(w, code)
                About(w)
            }
        }
        Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp, vertical = 4.dp), horizontalArrangement = Arrangement.SpaceBetween) {
            IconTap(Icons.down, tr("Close"), size = 26.dp) { page.close() }
            if (edit != null) IconTap(Icons.edit, tr("Edit")) { edit() }
        }
        if (act?.state != null) Box(Modifier.align(Alignment.BottomCenter).fillMaxWidth(), contentAlignment = Alignment.BottomCenter) {
            Fade(Modifier.heightIn(min = 120.dp))
            Box(Modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 22.dp, vertical = 20.dp).foldsFrom(act.fold)) {
                when (act.state) {
                    "reserve" -> BigButton(tr("Reserve")) { act.tap() }
                    "mine" -> MineButton(act.text) { act.tap() }
                    else -> BigButton(tr("Already reserved"), soft = true) { act.tap() }
                }
            }
        }
        act?.Extras?.invoke()
    }
}

/** "Reserved by you" in your colour's wash: a tap opens its menu. */
@Composable
private fun MineButton(text: String, onTap: () -> Unit) {
    val k = ink
    Row(
        Modifier.fillMaxWidth().block(k, round(24.dp), k.tint, 5.dp).tap(onTap = onTap).heightIn(min = 48.dp).padding(horizontal = 18.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally), verticalAlignment = Alignment.CenterVertically
    ) { Pic(Icons.check, size = 20.dp, tint = k.onTint); Words(text, size = 16f, weight = W6, color = k.onTint); Pic(Icons.down, size = 17.dp, tint = k.onTint) }
}

/** The photo, in its own shape, as large as fits; a tap shows it full screen. */
@Composable
private fun BigPhoto(w: Wish) {
    val ctx = LocalContext.current
    var viewing by remember { mutableStateOf(false) }
    val has = w.image.isNotBlank() && !BrokenPhotos.isBroken(w.image)
    val ratio = if (has) (PhotoShape.of(ctx, w.image) ?: 0.9f).coerceIn(0.66f, 1.7f) else 1.15f
    val tall = (360f * LocalDensity.current.fontScale.coerceAtMost(1f)).dp
    Box(Modifier.fillMaxWidth().padding(horizontal = 22.dp), contentAlignment = Alignment.Center) {
        Box(Modifier.crooked(ink, 2).then(if (ink.chaos) Modifier.block(ink, androidx.compose.foundation.shape.RoundedCornerShape(14.dp), ink.card, 6.dp) else Modifier)) {
            Photo(
                w.image, Modifier.heightIn(max = tall).aspectRatio(ratio, matchHeightConstraintsFirst = ratio < 1f)
                    .then(if (has) Modifier.clickable(onClickLabel = tr("See the photo full screen")) { viewing = true } else Modifier),
                36.dp, label = w.label, i = w.id.toInt(), cut = true
            )
        }
    }
    if (viewing) ImageViewer(w, bare = true) { viewing = false }
}

/** The price (a tap opens its history) and, next to it, the shop. */
@Composable
private fun PriceAndShop(w: Wish, src: WishPageSource, snack: SnackbarHostState) {
    val k = ink
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val history = src.actions(w)?.onHistory
    val shop = shopLink(w)
    val doubt = priceDoubt(w)
    val p = w.price
    if (p == null && shop == null) return
    FlowRow(Modifier.fillMaxWidth().padding(top = 8.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalArrangement = Arrangement.spacedBy(4.dp), itemVerticalAlignment = Alignment.CenterVertically) {
        if (p != null) {
            val drop = priceDropped(w) && doubt == null
            Row(
                (if (history != null) Modifier.tap(label = tr("Price history")) { history() } else Modifier).heightIn(min = 48.dp).padding(end = 8.dp),
                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Name(money(p, w.currency), size = 22f, color = if (doubt != null) k.muted else if (drop) k.good else k.ink, max = 1)
                val o = w.oldPrice
                if (drop && o != null) androidx.compose.material3.Text(money(o, w.currency), style = k.words(15f, color = k.muted).merge(TextStyle(textDecoration = TextDecoration.LineThrough)))
                if (history != null) Pic(Icons.history, size = 19.dp, tint = k.muted)
            }
        } else Small(tr("No price yet"), size = 15f)
        if (shop != null) Row(
            Modifier.padding(vertical = 3.dp).block(k, round(22.dp), if (k.chaos) Loud.sun else k.soft, 3.dp).tap(label = tr("Open the shop")) {
                if (!isOnline(ctx)) scope.launch { snack.currentSnackbarData?.dismiss(); snack.showToast(tr("You’re offline. Shops open again once you’re connected.")) }
                else if (!openShop(ctx, shop, k.page)) scope.launch { snack.showToast(tr("Couldn’t open this link.")) }
            }.heightIn(min = 44.dp).padding(start = 8.dp, end = 13.dp, top = 5.dp, bottom = 5.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ShopMark(shop, 28.dp, 9.dp)
            Words(shopName(ctx, shop), size = 15f, weight = W6, color = if (k.chaos) Loud.ink else k.ink, max = 2, line = 1.2f, modifier = Modifier.weight(1f, fill = false))
            Pic(Icons.open, size = 16.dp, tint = if (k.chaos) Loud.ink else k.muted)
        }
    }
}

/** What else is known: sold out, a price that depends on the size, size, how many, who added it. */
@Composable
private fun Facts(w: Wish, src: WishPageSource) {
    val ctx = LocalContext.current
    val sizes = remember(w.url, ShopSizes.version) { ShopSizes.of(ctx, w.url) }
    val line = if (src.kind == "friend") null else sizeLine(w, sizes)
    val fold = rememberFold()
    soldLine(w)?.let { Small(it, Modifier.padding(top = 2.dp), size = 15f) }
    val doubt = priceDoubt(w)
    if (doubt != null && doubt != tr("Choose size")) Small(doubt, Modifier.padding(top = 2.dp), size = 15f)
    if (line != null && sizes != null) {
        Row(Modifier.padding(top = 4.dp).foldsFrom(fold).tap { fold.toggle() }.heightIn(min = 44.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Words(line.text, size = 15f, modifier = Modifier.weight(1f, fill = false)); Words(line.button, size = 15f, weight = W6); Pic(Icons.down, size = 15.dp)
        }
        Fold(fold, sizes.sizes.map { (s, price) -> Choice(s + "  ·  " + money(price, sizes.cur.ifBlank { w.currency }), on = s.equals(w.size, true)) { pickSize(ctx, w, s, price, sizes.cur, src.kind == "own") } }, 260.dp)
    }
    wishPageDetails(w, src.kind == "coop").forEach { (n, v) -> Small("$n: $v", Modifier.padding(top = 3.dp), size = 15f) }
    if (w.priv) Row(Modifier.padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) { Pic(Icons.lock, size = 16.dp, tint = ink.muted); Small(tr("Only you see this wish"), size = 15f) }
}

/** What the shop says about it: two lines, then More. */
@Composable
private fun About(w: Wish) {
    val k = ink
    val text = aboutText(w) ?: return
    var open by rememberSaveable(w.id) { mutableStateOf(false) }
    var longer by rememberSaveable(w.id) { mutableStateOf(false) }
    androidx.compose.material3.Text(
        text, Modifier.padding(top = 14.dp), style = k.words(15.5f, color = k.muted, line = 1.5f), maxLines = if (open) Int.MAX_VALUE else 2, overflow = TextOverflow.Ellipsis,
        onTextLayout = { if (!open && it.hasVisualOverflow) longer = true }
    )
    if (longer) Words(if (open) tr("Less") else tr("More"), Modifier.tap { open = !open }.heightIn(min = 44.dp).padding(vertical = 10.dp), size = 15.5f, weight = W6)
}

/** The reactions on this wish and who they are from. */
@Composable
private fun Reacted(w: Wish, code: String) {
    if (LocalWishDeco.current == null || code.isBlank()) return
    val all = com.wishlist.app.Reactions.of(code, w.id)
    if (all.isEmpty()) return
    FlowRow(Modifier.padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        all.groupBy { it.emoji }.forEach { (e, who) -> Words(e + " " + who.joinToString(", ") { if (it.mine) tr("You") else it.name.ifBlank { tr("Someone") } }, size = 15f) }
    }
}
