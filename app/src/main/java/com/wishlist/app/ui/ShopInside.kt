package com.wishlist.app.ui

import androidx.compose.foundation.horizontalScroll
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

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.ui.viewinterop.AndroidView
import com.wishlist.app.ImportRead
import com.wishlist.app.Meta
import com.wishlist.app.ShopBrowserState
import com.wishlist.app.money
import java.net.URI

/*
 * A shop inside the app (owner, 2 January 2027): its name on top with the bookmark; below it the product you are
 * looking at next to "Add wish". The page itself is never changed or tapped by the app and gets no access to it.
 */

/** [search]: what was looked for; the other shops stay on top. [onImport]: a wishlist page to bring in, instead of a shop. */
@Composable
internal fun ShopInside(shop: Shop, search: String?, onClose: () -> Unit, onFound: (String, Meta?) -> Unit, onImport: ((ImportRead) -> Unit)? = null) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val places = LocalPlaces.current
    val snack = LocalAppSnack.current
    val st = remember { ShopBrowserState(ctx, shop, search, scope) }
    val saves = remember { places.shopSaves }
    LaunchedEffect(places.shopSaves) { if (places.shopSaves != saves) snack?.showToast(tr("Added to %s", places.shopSavedTo)) }
    LaunchedEffect(st.checks) { st.checkProduct() }
    LaunchedEffect(st.importHint) { if (st.importHint) { snack?.showToast(tr("No wishes found on this page yet. Scroll until you see them, then try again.")); st.importHint = false } }
    PageOver({ st.back(onClose) }) {
        val k = ink
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars)) {
            ShopBar(st, shop, search, onImport != null, onClose)
            if (st.progress in 1..99) Box(Modifier.fillMaxWidth(st.progress / 100f).height(3.dp).background(if (k.chaos) Loud.hot else k.accent))
            else Box(Modifier.fillMaxWidth().height(if (k.chaos) 3.dp else 1.dp).background(if (k.chaos) k.ink else k.line))
            Box(Modifier.weight(1f).fillMaxWidth()) {
                WebPage(st, shop.url, Modifier.fillMaxSize())
                if (st.failed) Column(Modifier.fillMaxSize().background(k.page), verticalArrangement = Arrangement.Center) {
                    Empty(Icons.offline, tr("This page didn’t open"), tr("Check your connection and try again."), button = tr("Try again")) { st.failed = false; st.web?.reload() }
                }
                else AddBar(st, onImport != null, Modifier.align(Alignment.BottomCenter)) { st.add(false, onImport, onFound) }
            }
        }
    }
    if (st.hint) Sheet({ st.hint = false }, tr("There’s no product on this page")) { sheet ->
        Column(Modifier.fillMaxWidth()) {
            Small(tr("Open the product you want first. Or fill in the wish yourself."), size = 15.5f)
            Box(Modifier.height(16.dp))
            BigButton(tr("Back to the shop")) { sheet.close() }
            PlainButton(tr("Fill it in myself"), Modifier.fillMaxWidth()) { st.hint = false; st.add(true, onImport, onFound) }
        }
    }
}

@Composable
private fun ShopBar(st: ShopBrowserState, shop: Shop, search: String?, importing: Boolean, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val k = ink
    val snack = LocalAppSnack.current
    val scope = rememberCoroutineScope()
    val engine = Shops.isSearch(st.host)
    val here = remember(st.host, st.pageTitle, ShopCatalog.version) { if (st.host.isBlank() || st.host == shop.host) shop else ShopCatalog.byHost(ctx, st.host)?.shop ?: Shop(nameFromHost(st.host), "https://${st.host}/") }
    val more = rememberFold()
    Row(Modifier.fillMaxWidth().background(k.page).heightIn(min = 54.dp).padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTap(Icons.close, if (search != null) tr("Close") else tr("Close the shop"), onTap = onClose)
        if (!engine && !importing) ShopLogo(rememberTile(here), Modifier.size(30.dp))
        Words(if (engine) "Google" else shopTitle(here), Modifier.weight(1f).padding(horizontal = 10.dp), size = 16f, weight = W7, max = 1)
        if (!engine && !importing) {
            val saved = st.inMyShops()
            IconTap(Icons.bookmark, if (saved) tr("Remove from My shops") else tr("Save to My shops"), filled = saved, tint = if (saved) (if (k.chaos) Loud.hot else k.accent) else k.ink) {
                st.toggleSaved()
                scope.launch {
                    val said = if (saved) tr("%s removed from My shops", shopTitle(here)) else tr("%s saved to My shops", shopTitle(here))
                    if (snack?.showToast(said, tr("Undo")) == SnackbarResult.ActionPerformed) st.toggleSaved()
                }
            }
        }
        IconTap(Icons.more, tr("More options"), Modifier.foldsFrom(more)) { more.open = true }
    }
    Fold(more, listOf(
        Choice(tr("Open in Chrome"), Icons.open) { st.openOutside() },
        Choice(tr("Copy link"), Icons.link) { st.web?.url?.let { u -> scope.launch { snack?.let { copyLink(ctx, u, it) } } } }
    ))
    if (search != null) Row(Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 12.dp).padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Shops.searchShops.forEachIndexed { i, s ->
            Chip(shopTitle(s.shop), st.searchAt == i, lead = { if (Shops.isSearch(s.shop.host)) Pic(Icons.search, size = 18.dp, tint = if (st.searchAt == i) (if (k.chaos) Loud.ink else k.page) else k.ink) else ShopLogo(rememberTile(s.shop), Modifier.size(24.dp)) }) { st.failed = false; st.searchIn(i) }
        }
    }
}

/** What floats over the page: the product you are looking at with "Add wish", or only the button. */
@Composable
private fun AddBar(st: ShopBrowserState, importing: Boolean, modifier: Modifier, onAdd: () -> Unit) {
    val k = ink
    val p = st.product?.takeIf { st.productAt != null && !importing }
    val button: @Composable (Modifier) -> Unit = { x ->
        Pill(if (st.reading) tr("Reading…") else if (importing) tr("Import this page") else tr("Add wish"), x, strong = true, enabled = !st.reading, onTap = onAdd)
    }
    if (p == null) { Box(modifier.padding(bottom = 18.dp).floats(k, round(24.dp, 14.dp))) { button(Modifier) }; return }
    Row(
        modifier.padding(horizontal = 12.dp).padding(bottom = 18.dp).fillMaxWidth().floats(k, round(28.dp, 16.dp)).block(k, round(28.dp, 16.dp), if (k.chaos) Loud.sun else k.page, 5.dp).padding(8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(11.dp)
    ) {
        Photo(p.image, Modifier.size(42.dp, 46.dp), corner = 14.dp, line = 2.dp)
        val on = if (k.chaos) Loud.ink else k.ink
        Column(Modifier.weight(1f)) {
            Words(p.title, size = 14.5f, weight = W6, color = on, max = 1, line = 1.3f)
            p.price?.let { Words(money(it, p.currency), size = 13.5f, color = on, max = 1, line = 1.3f) }
        }
        button(Modifier)
    }
}

/** Plain, like a normal browser. Links that open another app are left alone. */
@SuppressLint("SetJavaScriptEnabled")
@Composable
private fun WebPage(st: ShopBrowserState, start: String, modifier: Modifier) = AndroidView(
    factory = { c ->
        fun at(url: String?) { url?.let { u -> try { URI(u).host?.removePrefix("www.") } catch (_: java.net.URISyntaxException) { null } }?.let { st.host = it } }
        WebView(c).apply {
            settings.javaScriptEnabled = true
            settings.domStorageEnabled = true
            settings.allowFileAccess = false
            settings.allowContentAccess = false
            webViewClient = object : WebViewClient() {
                override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean = request.url.scheme.let { it != "http" && it != "https" }
                override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) { st.progress = 10 }
                override fun onReceivedError(view: WebView, request: WebResourceRequest, error: WebResourceError) { if (request.isForMainFrame) st.failed = true }
                override fun onPageFinished(view: WebView, url: String?) {
                    st.progress = 100; at(url)
                    view.title?.takeIf { it.isNotBlank() }?.let { st.pageTitle = it }
                    st.checks++
                }
                override fun doUpdateVisitedHistory(view: WebView, url: String?, isReload: Boolean) {
                    if (url != st.productAt) st.productAt = null
                    at(url); st.checks++
                }
            }
            webChromeClient = object : android.webkit.WebChromeClient() { override fun onProgressChanged(view: WebView, p: Int) { st.progress = p } }
            loadUrl(start)
            st.web = this
        }
    },
    onRelease = { it.stopLoading(); it.destroy() }, modifier = modifier
)
