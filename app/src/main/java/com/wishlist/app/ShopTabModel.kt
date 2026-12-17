package com.wishlist.app

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/*
 * The shopping tab's state holder (owner, 17 December 2026; docs/decisions/shopping.md "Step 2"; MAP "How a screen
 * is built"): what the tab shows and what a tap does. The layout (ShopTabScreen.kt, ShopTabPages.kt) only draws.
 *  Top to bottom: search; "Logos download on Wi-Fi" while logos are missing; Recently opened (last 5, Clear), or
 *  Popular for a new person (then below Recently opened); Added by you (with the + tile); a shelf per kind with
 *  "See all"; "All shops A–Z".
 */
@Stable
internal class ShopTabModel(
    private val ctx: Context, private val scope: CoroutineScope, private val snack: SnackbarHostState,
    private val online: () -> Boolean = { pretendOnline ?: isOnline(ctx) }
) {
    var open by mutableStateOf<Shop?>(null)
    // What was searched in the shops (today's product search), while its results are open.
    var searched by mutableStateOf<String?>(null)
    var offline by mutableStateOf(false)
    var query by mutableStateOf("")
    var adding by mutableStateOf(false)
    // "Add it by its link": the Add shop form starts with what you typed.
    var addStart by mutableStateOf("")
    // A full page over the tab: "az" (all shops A–Z) or a kind's id ("See all").
    var page by mutableStateOf<String?>(null)
    var downloading by mutableStateOf(false)
    // What "+ Add wish" in a shop does (AppScreen opens the add form).
    var onFound: (String, Meta?) -> Unit = { _, _ -> }

    /** The newest list and which shops work (at most once a day), then the logos on Wi-Fi. */
    fun start() { scope.launch { ShopCatalog.refresh(ctx) } }

    /** "Download now": the logos over mobile data too. */
    fun downloadNow() {
        if (downloading) return
        if (!online()) { scope.launch { snack.showToast(tr("You’re offline. The logos download once you’re connected.")) }; return }
        downloading = true
        scope.launch { try { ShopCatalog.refresh(ctx, mobileData = true) } finally { downloading = false } }
    }

    fun missingLogos(): Int = ShopCatalog.missingLogos(ctx)

    private fun tile(c: CatShop) = ShopTileData(c.shop, ShopCatalog.logoFile(ctx, c.id), ShopCatalog.state(ctx, c.id)?.fill, false)

    /** Recently opened, newest first: the list's shops that work, and your own shops. Broken ones are hidden. */
    fun recent(): List<ShopTileData> {
        val shown = ShopCatalog.shown(ctx).associateBy { it.host }
        val own = Shops.added(ctx).associateBy { it.host }
        return ShopCatalog.recent(ctx).mapNotNull { h -> own[h]?.let { tileOf(ctx, it, own = true) } ?: shown[h]?.let { tile(it) } }
    }

    fun popular(): List<ShopTileData> {
        val shown = ShopCatalog.shown(ctx).associateBy { it.id }
        return ShopCatalog.popular.mapNotNull { shown[it]?.let(::tile) }
    }

    fun added(): List<ShopTileData> = Shops.added(ctx).map { tileOf(ctx, it, own = true) }

    fun kinds(): List<ShopKind> = ShopCatalog.list(ctx).kinds

    /** A kind's shops (a shelf shows the first 15; "See all" all of them). */
    fun ofKind(kind: String): List<ShopTileData> = ShopCatalog.shown(ctx).filter { kind in it.kinds }.map(::tile)

    /** All shops A–Z (yours too), grouped by their first letter. */
    fun az(): List<Pair<String, List<ShopTileData>>> {
        val all = ShopCatalog.shown(ctx).map(::tile) + added().filter { a -> ShopCatalog.byHost(ctx, a.shop.host) == null }
        return all.sortedBy { foldName(it.shop.name.trimStart { c -> !c.isLetterOrDigit() }) }.groupBy { azLetter(it.shop.name) }.toList()
            .sortedBy { if (it.first == "#") "~" else it.first }
    }

    fun shopCount(): Int = ShopCatalog.shown(ctx).size

    /** The shops for what is typed (names, then kinds), your own first. */
    fun results(): List<ShopTileData> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val f = foldName(q).replace(" ", "")
        val mine = added().filter { foldName(it.shop.name).replace(" ", "").contains(f) || it.shop.host.contains(f) }
        val list = ShopCatalog.list(ctx)
        return mine + searchShops(list, ShopCatalog.shown(ctx), q).map(::tile).filter { r -> mine.none { it.shop.host == r.shop.host } }
    }

    fun kindName(id: String): String = kinds().firstOrNull { it.id == id }?.name.orEmpty()

    fun openShop(s: Shop) { open = s; ShopCatalog.opened(ctx, s); Shops.opened(ctx, s) }

    fun clearRecent() {
        val before = ShopCatalog.recent(ctx)
        ShopCatalog.clearRecent(ctx)
        scope.launch {
            snack.currentSnackbarData?.dismiss()
            if (snack.showToast(tr("Recently opened cleared"), tr("Undo")) == androidx.compose.material3.SnackbarResult.ActionPerformed)
                before.reversed().forEach { h -> ShopCatalog.opened(ctx, Shop(h, "https://$h/")) }
        }
    }

    /** "Search for 'x' in shops": the shop you last picked in the row opens with its own results (as before). */
    fun search(q: String) {
        val words = q.trim()
        if (words.isEmpty()) return
        if (!online()) { offline = true; return }
        offline = false
        searched = words
        val first = Shops.searchShops[Shops.startSearchShop(ctx)]
        open = Shop(first.shop.name, first.url(words))
    }

    /** "Search the web for 'x'": Google inside the app, with the search row. */
    fun searchWeb(q: String) {
        val words = q.trim()
        if (words.isEmpty()) return
        if (!online()) { offline = true; return }
        offline = false
        searched = words
        open = Shop("Google", Shops.searchUrl(words))
    }

    fun close() { open = null; searched = null }

    /** "Add it by its link": the Add shop form, with what you typed. */
    fun addByLink() { addStart = query.trim(); adding = true }

    /** Long press on your own shop: it goes at once, with Undo. */
    fun removeOwn(t: ShopTileData) {
        val at = Shops.remove(ctx, t.shop)
        scope.launch {
            snack.currentSnackbarData?.dismiss()
            if (snack.showToast(tr("%s removed", t.shop.name), tr("Undo")) == androidx.compose.material3.SnackbarResult.ActionPerformed) Shops.putBack(ctx, t.shop, at)
        }
    }

    /**
     * Add shop: null when it was added (its logo is made at once, ShopOwnLogo); else the name of the shop that is
     * already there (yours or in the list), or "" when it isn't a web address.
     */
    fun addShop(name: String, address: String): String? {
        Shops.existing(ctx, address)?.let { return it.name }
        val u = cleanUrl(address.trim()) ?: return ""
        ShopCatalog.byHost(ctx, Shop("", u).host)?.takeIf { ShopCatalog.state(ctx, it.id)?.ok != false }?.let { return it.name }
        val s = Shops.add(ctx, name, address) ?: return ""
        scope.launch { ShopOwnLogo.make(ctx, s.url) }
        return null
    }
}
