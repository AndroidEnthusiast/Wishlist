package com.wishlist.app

import android.content.Context
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

/*
 * The Shopping tab's state holder (owner, 19 December 2026; docs/decisions/shopping.md "Step 3"; MAP "How a screen
 * is built"): what the tab shows and what a tap does. The layouts (ShopTabScreen.kt, ShopTabGrid.kt, ShopTabParts.kt)
 * only draw.
 *  - Two tabs, "All shops | My shops"; All shops always opens first.
 *  - All shops: search; Recently opened (one row, Clear); the category chips (All first); every shop as a grid, A–Z,
 *    with a letter strip while "All" is chosen and nothing is typed.
 *  - Saving a shop (owner, 19 December 2026, after trying the + on every tile: "as if the user is obligated to do
 *    something"): the bookmark inside the shop (ShopBrowser.kt), or hold its tile for its sheet. Saved shops get a tiny
 *    check mark in All shops. Taking one out: the filled bookmark, or hold the tile; at once, with Undo.
 *  - My shops: your saved shops and the ones you added by link, newest first; a shop that stopped working or left the
 *    list stays, faded ("Not working right now"; a tap offers Open in Chrome). Last: the "Add a shop" tile.
 */
@Stable
internal class ShopTabModel(
    private val ctx: Context, private val scope: CoroutineScope, private val snack: SnackbarHostState,
    private val online: () -> Boolean = { pretendOnline ?: isOnline(ctx) }
) {
    /** 0 = All shops, 1 = My shops. */
    var tab by mutableStateOf(0)
    /** The chosen category chip; null = All. */
    var kind by mutableStateOf<String?>(null)
    var open by mutableStateOf<Shop?>(null)
    // What was searched in the shops (today's product search), while its results are open.
    var searched by mutableStateOf<String?>(null)
    var offline by mutableStateOf(false)
    var query by mutableStateOf("")
    var adding by mutableStateOf(false)
    // "Add it by its link": the Add shop form starts with what you typed.
    var addStart by mutableStateOf("")
    var downloading by mutableStateOf(false)
    /** A shop of yours that doesn't work now, or your own shop held down: its sheet (Open in Chrome, Remove). */
    var sheetFor by mutableStateOf<ShopTileData?>(null)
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

    private fun savedHosts(): Set<String> = MyShops.list(ctx).map { it.host }.toSet()

    private fun tile(c: CatShop, saved: Set<String>) =
        ShopTileData(c.shop, ShopCatalog.logoFile(ctx, c.id), ShopCatalog.state(ctx, c.id)?.fill, false, c.host in saved)

    private fun ownHosts(): Set<String> = Shops.added(ctx).map { it.host }.toSet()

    /** Recently opened, newest first: the list's shops that work, and your own shops. Broken ones are hidden. */
    fun recent(): List<ShopTileData> {
        val saved = savedHosts()
        val shown = ShopCatalog.shown(ctx).associateBy { it.host }
        val own = Shops.added(ctx).associateBy { it.host }
        return ShopCatalog.recent(ctx).mapNotNull { h ->
            own[h]?.let { tileOf(ctx, it, own = true).copy(saved = h in saved) } ?: shown[h]?.let { tile(it, saved) }
        }
    }

    fun kinds(): List<ShopKind> = ShopCatalog.list(ctx).kinds

    /**
     * The grid: every shop that works (of the chosen category), A–Z by name; with "All" also your own shops that
     * aren't in the list.
     */
    fun grid(): List<ShopTileData> {
        val saved = savedHosts()
        val k = kind
        val list = ShopCatalog.shown(ctx).filter { k == null || k in it.kinds }.map { tile(it, saved) }
        val own = if (k != null) emptyList() else Shops.added(ctx).filter { ShopCatalog.byHost(ctx, it.host) == null }
            .map { tileOf(ctx, it, own = true).copy(saved = it.host in saved) }
        return (list + own).sortedBy { sortName(it.shop.name) }
    }

    /** The letter each grid tile files under ("#" for digits), for the letter strip. */
    fun letterOf(t: ShopTileData): String = azLetter(t.shop.name)

    fun shopCount(): Int = ShopCatalog.shown(ctx).size

    /** The shops for what is typed (names, then kinds), your own first. */
    fun results(): List<ShopTileData> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        val saved = savedHosts()
        val f = foldName(q).replace(" ", "")
        val mine = Shops.added(ctx).filter { foldName(it.name).replace(" ", "").contains(f) || it.host.contains(f) }
            .map { tileOf(ctx, it, own = true).copy(saved = it.host in saved) }
        val list = ShopCatalog.list(ctx)
        return mine + searchShops(list, ShopCatalog.shown(ctx), q).map { tile(it, saved) }.filter { r -> mine.none { it.shop.host == r.shop.host } }
    }

    /**
     * My shops, newest first. A list shop that stopped working, or that left the list, stays (faded); your own shops
     * aren't checked, so they always open.
     */
    fun mine(): List<ShopTileData> {
        val own = ownHosts()
        return MyShops.list(ctx).map { s ->
            val cat = ShopCatalog.byHost(ctx, s.host)
            val isOwn = s.host in own
            val broken = !isOwn && (cat == null || ShopCatalog.state(ctx, cat.id)?.ok == false)
            tileOf(ctx, s, own = isOwn).copy(saved = true, broken = broken)
        }
    }

    fun kindName(id: String): String = kinds().firstOrNull { it.id == id }?.name.orEmpty()

    /** A tap on a tile: the shop opens inside the app; one that doesn't work now offers its sheet instead. */
    fun tap(t: ShopTileData) { if (t.broken) sheetFor = t else openShop(t.shop) }

    fun openShop(s: Shop) { open = s; ShopCatalog.opened(ctx, s); Shops.opened(ctx, s) }

    /** "Save to My shops" (a tile's sheet), or "Remove from My shops": at once, with Undo (owner: no "are you sure?"). */
    fun toggle(t: ShopTileData) {
        val h = t.shop.host
        if (!MyShops.has(ctx, h)) {
            MyShops.add(ctx, t.shop)
            scope.launch { snack.currentSnackbarData?.dismiss(); snack.showToast(tr("%s saved to My shops", t.shop.name)) }
            return
        }
        val at = MyShops.remove(ctx, h)
        // Your own shop leaves the app with it (there is nowhere else it shows); Undo brings both back.
        val ownAt = if (t.own) Shops.added(ctx).firstOrNull { it.host == h }?.let { Shops.remove(ctx, it) } else null
        scope.launch {
            snack.currentSnackbarData?.dismiss()
            if (snack.showToast(tr("%s taken out of My shops", t.shop.name), tr("Undo")) == SnackbarResult.ActionPerformed) {
                if (ownAt != null) Shops.putBack(ctx, t.shop, ownAt)
                MyShops.putBack(ctx, t.shop, at)
            }
        }
    }

    /** "Open in Chrome" from a shop's sheet. */
    fun openInChrome(s: Shop) {
        sheetFor = null
        val url = s.url.takeIf { it.startsWith("https://") || it.startsWith("http://") } ?: return
        try {
            ctx.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url))
                .addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: android.content.ActivityNotFoundException) {
            scope.launch { snack.showToast(tr("No browser found on this phone.")) }
        }
    }

    fun clearRecent() {
        val before = ShopCatalog.recent(ctx)
        ShopCatalog.clearRecent(ctx)
        scope.launch {
            snack.currentSnackbarData?.dismiss()
            if (snack.showToast(tr("Recently opened cleared"), tr("Undo")) == SnackbarResult.ActionPerformed)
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

    /** What is typed, looked up at one of the shops that are good at it ([i] in Shops.searchShops; the last is Google). */
    fun searchAt(i: Int) {
        val words = query.trim()
        val shop = Shops.searchShops.getOrNull(i) ?: return
        if (words.isEmpty()) return
        if (!online()) { scope.launch { snack.showToast(tr("You’re offline. Search again when you’re connected.")) }; return }
        Shops.pickedSearchShop(ctx, i)
        searched = words
        open = Shop(shop.shop.name, shop.url(words))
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

    /** The + in the top bar and the "Add a shop" tile: the Add shop form, empty. */
    fun addNew() { addStart = ""; adding = true }

    /**
     * Add shop: null when it was added to My shops (a shop of the list too: it is simply saved, never a dead end);
     * else the name of your own shop that is already there, or "" when it isn't a web address. A new shop of your own
     * gets its logo at once (ShopOwnLogo); [logo] is a picture you chose for it (ShopLogoPick.kt), used instead.
     */
    fun addShop(name: String, address: String, logo: String? = null): String? {
        Shops.existing(ctx, address)?.takeIf { it.host in ownHosts() }?.let { return it.name }
        val u = cleanUrl(address.trim()) ?: return ""
        ShopCatalog.byHost(ctx, Shop("", u).host)?.takeIf { ShopCatalog.state(ctx, it.id)?.ok != false }?.let { c ->
            MyShops.add(ctx, c.shop)
            logo?.let { ImageStore.delete(ctx, it) }
            tab = 1
            scope.launch { snack.showToast(tr("%s is in the shop list: saved to My shops", c.name)) }
            return null
        }
        val s = Shops.add(ctx, name, address) ?: return ""
        MyShops.add(ctx, s)
        tab = 1
        scope.launch {
            if (logo != null) ShopOwnLogo.useOwn(ctx, s.host, logo)
            else if (!ShopOwnLogo.make(ctx, s.url) && !Crash.onComputer) {
                // No sharp logo on the shop's site: say so once, with a way to add one (owner: "add the logo yourself").
                if (snack.showToast(tr("No sharp logo found for %s", s.name), tr("Add logo")) == SnackbarResult.ActionPerformed) logoFor = s
            }
        }
        return null
    }

    /** Your own shop whose logo you are choosing ("Add logo", "Change logo"). */
    var logoFor by mutableStateOf<Shop?>(null)

    /** The photo editor's result becomes your shop's logo. */
    fun logoChosen(s: Shop, picture: String) { logoFor = null; scope.launch { ShopOwnLogo.useOwn(ctx, s.host, picture) } }
}

/** How a shop sorts A–Z: "& Other Stories" under O, accents folded. */
internal fun sortName(name: String): String = foldName(name.trimStart { c -> !c.isLetterOrDigit() })
