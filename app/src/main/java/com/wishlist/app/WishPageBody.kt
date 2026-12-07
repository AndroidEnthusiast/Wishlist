package com.wishlist.app

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.GraphicsLayerScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/*
 * The words and buttons of a wish's own page (design reset, part 2; owner 4 December 2026, docs/decisions/look.md):
 * the shop, the name, the price (red when it dropped, the old price crossed out), a red tag, the reactions, the details
 * that are filled in, Price history › (your own wish), and at the bottom "Open in shop" (your own wish: filled) or
 * Reserve + "Open in shop" (outlined) on a friend's or a Co-op wish. No link: your own wish has no bottom button (Edit
 * is in ⋮); a friend's or Co-op wish shows only Reserve.
 */

/** The red tag under the price: "Historic low" (your own lists only), else "−25% since added"; null when neither. */
fun wishPageTag(w: Wish, historicLow: Boolean): String? {
    if (historicLow) return tr("Historic low")
    if (!priceDropped(w)) return null
    val p = w.price ?: return null
    val o = w.oldPrice ?: return null
    return tr("−%d%% since added", Math.round((1 - p / o) * 100).toInt())
}

/**
 * The details shown, in order, only when filled in (owner, 4 December 2026): Size, How many, and Added by on a Co-op
 * list ([coop]). Not the category or the date. Note and Note for givers are gone (owner, 6 December 2026): the shop's
 * own text, "About this product", is the wish's description.
 */
fun wishPageDetails(w: Wish, coop: Boolean): List<Pair<String, String>> = buildList {
    if (w.size.isNotBlank()) add(tr("Size") to w.size.trim())
    if (w.qty > 1) add(tr("How many") to w.qty.toString())
    if (coop && w.by.isNotBlank()) add(tr("Added by") to w.by.trim())
}

/** The shop link the page opens: only http(s) (Rule: links from other people's lists). */
fun shopLink(w: Wish): String? = w.url.trim().takeIf { it.startsWith("https://", true) || it.startsWith("http://", true) }

/** The ⋮ actions of the page: what leaves the list (Delete, Move) is told to the page first, so it closes quietly. */
private fun quietly(a: WishActions, model: WishPageModel) = WishActions(
    reserve = a.reserve, onEdit = a.onEdit, onMove = a.onMove?.let { f -> { model.ownAction(); f() } }, own = a.own,
    onHistory = a.onHistory, shareAsIdea = a.shareAsIdea, everywhere = a.everywhere, chatAbout = a.chatAbout,
    onDelete = a.onDelete?.let { f -> { model.ownAction(); f() } }, category = a.category
)

@Composable
internal fun WishPageBody(w: Wish, src: WishPageSource, model: WishPageModel, snack: SnackbarHostState, rise: GraphicsLayerScope.() -> Float) {
    val look = LocalLook.current
    val cs = MaterialTheme.colorScheme
    val ctx = LocalContext.current
    val ui = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val own = src.kind == "own"
    val actions = src.actions(w)
    var menu by remember { mutableStateOf(false) }
    if (menu && actions != null) WishSheet(w, quietly(actions, model)) { menu = false }
    val reserve = if (own) null else src.reserve(w)
    val rs = reserveButton(w, reserve)
    val shop = shopLink(w)
    val bg = look.cardFill(w.id)
    val ink = look.cardInk(w.id)
    val muted = look.cardMuted(w.id)
    val hasBar = shop != null || (rs != null && reserve != null)
    Box(Modifier.fillMaxSize().background(bg)) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            WishPagePhoto(w, onClose = { model.close() }) {
                val star = src.onStar
                if (own && star != null) { if (!w.got) StarToggle(w.star, { star(w) }, size = 44.dp) }
                else CalmHeartDisc(w, null)
                if (actions != null) PhotoDisc(AppIcons.MoreVert, tr("More")) { menu = true }
            }
            Column(
                Modifier.fillMaxWidth().graphicsLayer { translationY = rise() }
                    .padding(start = 20.dp, top = 20.dp, end = 20.dp, bottom = if (hasBar) 130.dp else 40.dp)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                if (shop != null) Text(host(shop), style = MaterialTheme.typography.bodySmall, color = muted, maxLines = 1)
                Text(
                    w.label, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                    color = if (w.title.isBlank()) muted else ink, modifier = Modifier.padding(top = 4.dp)
                )
                // Not confirmed (owner, 7 December 2026; PriceTrust.kt): greyed, and the size line or "Not checked since"
                // says why; no red drop for a price that may be wrong.
                val doubt = priceDoubt(w)
                w.price?.let { p ->
                    val drop = priceDropped(w) && doubt == null
                    Row(Modifier.padding(top = 10.dp), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            money(p, w.currency), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold,
                            fontFamily = look.display, color = if (doubt != null) muted else if (drop) look.drop else ink, modifier = Modifier.alignByBaseline()
                        )
                        val o = w.oldPrice
                        if (drop && o != null) Text(
                            money(o, w.currency), style = MaterialTheme.typography.bodyLarge, color = muted,
                            textDecoration = TextDecoration.LineThrough, modifier = Modifier.alignByBaseline()
                        )
                    }
                }
                wishPageTag(w, own && HistoricLow.of(w))?.let { tag ->
                    Text(
                        tag, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = look.drop,
                        modifier = Modifier.padding(top = 8.dp).lookMat(look, Squircle(10.dp), look.drop.copy(alpha = 0.12f))
                            .padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
                // Sizes with their own price (owner, 7 December 2026): which size the price is for, or "Choose size".
                if (own || src.kind == "coop") WishSizeLine(w, own, ink, muted, Modifier.padding(top = 4.dp))
                if (doubt != null && doubt != tr("Choose size")) Text(doubt, style = MaterialTheme.typography.bodyMedium, color = muted, modifier = Modifier.padding(top = 4.dp))
                // Sold out (owner, 6 December 2026): one grey line under the price; "Open in shop" stays.
                soldLine(w)?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp)) }
                // The reactions, under the price, the same row as on the card (owner, 4 December 2026).
                ReactionBar(w, Modifier.padding(top = 10.dp))
                val details = wishPageDetails(w, coop = src.kind == "coop")
                if (details.isNotEmpty()) Column(
                    Modifier.padding(top = 18.dp).fillMaxWidth().lookSurface(look, look.cardShape(w.id, small = true), cs.background, raised = false)
                ) {
                    details.forEachIndexed { i, (label, value) ->
                        if (i > 0) Box(Modifier.fillMaxWidth().height(1.dp).background(ink.copy(alpha = 0.08f)))
                        Row(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                            Text(label, style = MaterialTheme.typography.bodyLarge, color = muted)
                            Text(value, style = MaterialTheme.typography.bodyLarge, color = ink, textAlign = TextAlign.End, modifier = Modifier.weight(1f))
                        }
                    }
                }
                // What the shop says about it (owner, 6 December 2026): 4 lines, then "More".
                AboutProduct(w, ink, Modifier.padding(top = 18.dp))
                val history = actions?.onHistory
                if (history != null) Row(
                    Modifier.padding(top = 14.dp).fillMaxWidth().lookSurface(look, look.cardShape(w.id, small = true), cs.background, raised = false)
                        .clickable(role = Role.Button) { history() }.padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    HistoryIcon(look.textAccent)
                    Text(tr("Price history"), style = MaterialTheme.typography.bodyLarge, color = ink, modifier = Modifier.weight(1f))
                    Icon(AppIcons.Chevron, null, tint = muted, modifier = Modifier.size(18.dp))
                }
            }
        }
        if (hasBar) Row(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                .background(Brush.verticalGradient(0f to bg.copy(alpha = 0f), 0.3f to bg))
                .windowInsetsPadding(WindowInsets.navigationBars)
                .padding(start = 16.dp, top = 12.dp, end = 16.dp, bottom = 20.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically
        ) {
            if (rs != null && reserve != null) ReserveButton(
                w, rs, reserveButtonText(w, reserve.counts, rs), reserve.set,
                onTaken = LocalWishDeco.current?.onBadge?.let { b -> { b(w) } }, modifier = Modifier.weight(1f)
            )
            if (shop != null) {
                // Offline it says so instead of opening a blank page (owner, 4 December 2026).
                val open = {
                    if (!isOnline(ctx)) scope.launch { snack.currentSnackbarData?.dismiss(); snack.showToast(tr("You’re offline")) }
                    else try { ui.openUri(shop) } catch (e: IllegalArgumentException) { Crash.report(e); scope.launch { snack.showToast(tr("Couldn’t open the shop. Is there a browser on this phone?")) } }
                    Unit
                }
                if (rs != null && reserve != null) OutlinedButton(open, Modifier.weight(1f)) { Text(tr("Open in shop"), maxLines = 1) }
                else Button(open, Modifier.weight(1f)) { Text(tr("Open in shop"), maxLines = 1) }
            }
        }
        AppSnackbarHost(snack, Modifier.align(Alignment.BottomCenter).windowInsetsPadding(WindowInsets.navigationBars).padding(bottom = if (hasBar) 84.dp else 16.dp))
    }
}
