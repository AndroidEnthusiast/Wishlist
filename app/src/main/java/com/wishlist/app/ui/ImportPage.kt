package com.wishlist.app.ui

import androidx.compose.animation.core.animateFloat
import com.wishlist.app.animationsOff
import androidx.compose.ui.graphics.graphicsLayer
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

import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.lazy.staggeredgrid.rememberLazyStaggeredGridState
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import com.wishlist.app.Found
import com.wishlist.app.Import
import com.wishlist.app.ImportRead
import com.wishlist.app.ImportReaders
import com.wishlist.app.createOwnWishlist
import com.wishlist.app.money
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job

/* Importing wishes (owner, 2 January 2027): where they are now, how to get the link, what was found, done. ImportState holds it; the page only draws. */

internal enum class ImportStep { FROM, HOW, LOOKING, CHECK, NONE, DONE }

@Stable
internal class ImportState(private val ctx: android.content.Context, private val scope: CoroutineScope, start: String) {
    var step by mutableStateOf(ImportStep.FROM)
    /** The app or website they are on ("GoWish"), "web" for another website, "text" for notes. */
    var from by mutableStateOf("")
    var typed by mutableStateOf(start)
    var wrong by mutableStateOf<String?>(null)
    var found by mutableStateOf<ImportRead?>(null)
    var chosen by mutableStateOf(setOf<Int>())
    /** The ones that are already on the chosen wishlist. */
    var there by mutableStateOf(setOf<Int>())
    /** Your wishlist they go to, or null for a new one called [name]. */
    var to by mutableStateOf<String?>(null)
    var name by mutableStateOf("")
    var added by mutableIntStateOf(0)
    /** The page to open inside the app, when its wishes couldn't be read from outside. */
    var browsing by mutableStateOf<String?>(null)
    var link = ""
        private set
    private var job: Job? = null

    init { if (start.isNotBlank()) { from = if (oneLink(start) != null) "web" else "text"; find() } }

    fun choose(what: String) { from = what; typed = ""; wrong = null; step = ImportStep.HOW }

    /** Back: one step; false on the first one. */
    fun back(): Boolean {
        job?.cancel(); wrong = null
        step = when (step) { ImportStep.HOW -> ImportStep.FROM; ImportStep.LOOKING, ImportStep.CHECK, ImportStep.NONE -> ImportStep.HOW; else -> return false }
        return true
    }

    fun find() {
        val t = typed.trim()
        if (t.isEmpty()) { wrong = if (from == "text") tr("Type or paste at least one wish") else tr("Paste a link first"); step = ImportStep.HOW; return }
        val url = oneLink(t)
        if (url == null) {
            val ws = Import.parseText(t)
            if (ws.isEmpty()) { wrong = tr("No wishes in this text. Put each wish on its own line."); step = ImportStep.HOW } else { from = "text"; show(ImportRead("", "", "", ws)) }
            return
        }
        link = url
        step = ImportStep.LOOKING
        job = scope.launch {
            val r = try { ImportReaders.readHidden(ctx, url) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; null }
            if (r == null || r.wishes.isEmpty()) { Import.reportNothing(r?.site ?: Import.siteKey(url), r?.version ?: 0); step = ImportStep.NONE } else show(r)
        }
    }

    fun show(r: ImportRead) {
        browsing = null
        found = r
        name = r.name.ifBlank { Import.siteName(r.site).let { if (it.isEmpty()) tr("Imported wishes") else tr("From %s", it) } }
        there = emptySet(); chosen = r.wishes.indices.toSet()
        goTo(null)
        step = ImportStep.CHECK
    }

    /** Another wishlist: what is already on it is not chosen; what was left out only for that reason is back. */
    fun goTo(id: String?) {
        val r = found ?: return
        to = id
        val d = Import.duplicates(r.wishes, id?.let { Repo.mine(ctx, it).wishes }.orEmpty())
        chosen = chosen - d + (there - d)
        there = d
    }

    fun tap(i: Int) { chosen = if (i in chosen) chosen - i else chosen + i }
    fun picked(): List<Found> = found?.wishes.orEmpty().filterIndexed { i, _ -> i in chosen }

    fun bringIn() {
        val ws = picked()
        if (ws.isEmpty()) return
        val id = to ?: createOwnWishlist(ctx, name.trim().ifEmpty { tr("Imported wishes") }, "", null, emptyList())
        added = Import.add(ctx, id, ws)
        to = id
        step = ImportStep.DONE
    }
}

/** The one link in [t], with or without words around it; null for plain text or several links. */
internal fun oneLink(t: String): String? {
    val links = Regex("https?://\\S+").findAll(t).map { it.value }.toList()
    if (links.size == 1) return links[0]
    return if (links.isEmpty() && !t.trim().contains(Regex("\\s")) && shopHost(t) != null) "https://" + t.trim() else null
}

/** What to do in the other app, step by step. */
internal fun importSteps(from: String): List<String> = when (from) {
    "GoWish" -> listOf(tr("Open your wishlist in GoWish."), tr("Tap Share and copy the link."))
    "Giftful" -> listOf(tr("Open your list in Giftful."), tr("Tap Share and copy the link."))
    "Amazon" -> listOf(tr("Open your list on Amazon."), tr("Set it to Public or Shared."), tr("Tap “Send list to others” and copy the link."))
    "bol.com" -> listOf(tr("Open your wishlist on Bol.com."), tr("Tap Share and copy the link."))
    "Etsy" -> listOf(tr("Open Favourites on Etsy."), tr("Make the list public."), tr("Tap Share and copy the link."))
    "Pinterest" -> listOf(tr("Open your board in Pinterest. A secret board can’t be imported."), tr("Tap Share and copy the link."))
    else -> emptyList()
}.let { if (it.isEmpty()) it else it + tr("Come back here and paste it.") }

@Composable
internal fun ImportPage(start: String, snack: SnackbarHostState, onOpen: (String) -> Unit, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val k = ink
    val scope = rememberCoroutineScope()
    val s = remember { ImportState(ctx, scope, start) }
    val leave = { if (s.step == ImportStep.DONE) { onClose(); s.to?.let(onOpen); Unit } else if (!s.back()) onClose() }
    PageOver(leave) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).imePadding()) {
            Column(Modifier.fillMaxSize()) {
                Bar(leave)
                if (s.step == ImportStep.CHECK) Check(s) else if (s.step == ImportStep.DONE) Done(s, leave)
                else Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 40.dp)) {
                    when (s.step) { ImportStep.FROM -> From(s); ImportStep.HOW -> How(s, snack); ImportStep.LOOKING -> Looking(); else -> NoneFound(s) }
                }
            }
            if (s.step == ImportStep.CHECK) Box(Modifier.align(Alignment.BottomCenter)) {
                Fade(Modifier.height(110.dp).align(Alignment.BottomCenter))
                BigButton(
                    when (val n = s.chosen.size) { 0 -> tr("Choose a wish"); 1 -> tr("Import 1 wish"); else -> tr("Import %d wishes", n) },
                    Modifier.padding(horizontal = 20.dp).padding(bottom = 16.dp), enabled = s.chosen.isNotEmpty()
                ) { s.bringIn() }
            }
        }
    }
    s.browsing?.let { url -> ShopInside(Shop(Import.siteName(Import.siteKey(url)).ifEmpty { nameFromHost(shopHost(url) ?: "") }, url), null, onClose = { s.browsing = null }, onFound = { _, _ -> }, onImport = { r -> s.show(r) }) }
}

@Composable
private fun From(s: ImportState) {
    Title(tr("Where are your wishes now?"), size = 30f)
    Small(tr("We’ll show you how to bring them over."), Modifier.padding(top = 8.dp, bottom = 8.dp), size = 16f)
    Import.SITES.forEach { z -> val t = rememberTile(z); ShopRow(shopTitle(z), { ShopLogo(t, it) }) { s.choose(z.name) } }
    ShopRow(tr("Another website"), { RowIcon(Icons.link, it) }) { s.choose("web") }
    ShopRow(tr("In my notes"), { RowIcon(Icons.description, it) }) { s.choose("text") }
}

@Composable
private fun How(s: ImportState, snack: SnackbarHostState) {
    val ctx = LocalContext.current
    val k = ink
    val scope = rememberCoroutineScope()
    val site = Import.SITES.firstOrNull { it.name == s.from }
    if (s.from == "text") {
        Title(tr("Paste your wishes"), size = 30f)
        Small(tr("One wish per line. You can add a price or a link."), Modifier.padding(top = 8.dp, bottom = 14.dp), size = 16f)
        Box1(s.typed, { s.typed = it.take(20_000); s.wrong = null }, tr("Wool blanket\nLego castle €39\nikea.com/table-lamp"), label = tr("Your wishes, one per line"), lines = 8, minHeight = 190.dp)
    } else {
        Title(if (site != null) tr("Import from %s", shopTitle(site)) else tr("Import from a website"), size = 30f)
        if (site == null) Small(tr("Paste the link to a page with products. We’ll look for the wishes on it."), Modifier.padding(top = 8.dp, bottom = 14.dp), size = 16f)
        else {
            Column(Modifier.padding(vertical = 18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
                importSteps(s.from).forEachIndexed { i, t ->
                    Row(horizontalArrangement = Arrangement.spacedBy(13.dp)) {
                        Box(Modifier.size(30.dp).block(k, CircleShape, if (k.chaos) Loud.all[i % 4] else k.tint, 2.dp, 2.dp), contentAlignment = Alignment.Center) { Words("${i + 1}", size = 14.5f, weight = W7, color = if (k.chaos) Loud.ink else k.accent, line = 1f) }
                        Words(t, Modifier.weight(1f).padding(top = 3.dp), size = 16f)
                    }
                }
            }
            Pill(tr("Open %s", shopTitle(site)), Modifier.padding(bottom = 18.dp), icon = Icons.open) { openWeb(ctx, site.url) { scope.launch { snack.showToast(it) } } }
        }
        Field(tr("Link"), s.typed, { s.typed = it; s.wrong = null }, hint = tr("Paste the link here"), type = KeyboardType.Uri, caps = KeyboardCapitalization.None, onDone = { s.find() }) {
            if (s.typed.isBlank()) Pill(tr("Paste"), over = true) { pasted(ctx)?.let { s.typed = it; s.wrong = null } ?: run { s.wrong = tr("Nothing copied yet. Copy the link first.") } }
            else IconTap(Icons.close, tr("Clear"), size = 18.dp) { s.typed = "" }
        }
    }
    s.wrong?.let { Wrong(it) }
    Box(Modifier.height(18.dp))
    BigButton(tr("Find my wishes")) { s.find() }
}

/** The text that was copied last, or null. */
internal fun pasted(c: android.content.Context): String? = (c.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).primaryClip
    ?.takeIf { it.itemCount > 0 }?.getItemAt(0)?.coerceToText(c)?.toString()?.trim()?.ifEmpty { null }

/** Opens a website (or its app) outside Wishlist. */
internal fun openWeb(c: android.content.Context, url: String, say: (String) -> Unit) = try {
    c.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
} catch (e: android.content.ActivityNotFoundException) { say(tr("No browser found on this phone.")) }

@Composable
private fun Looking() {
    Title(tr("Looking for your wishes…"), size = 30f)
    Small(tr("This can take up to half a minute."), Modifier.padding(top = 8.dp, bottom = 22.dp), size = 16f)
    repeat(3) { r -> Row(Modifier.padding(bottom = 14.dp), horizontalArrangement = Arrangement.spacedBy(11.dp)) { repeat(3) { Box(Modifier.weight(1f).aspectRatio(.95f).waiting(r * 3 + it)) } } }
}

@Composable
private fun NoneFound(s: ImportState) {
    val site = Import.siteName(Import.siteKey(s.link))
    Title(tr("No wishes found"), size = 30f)
    Small((if (site.isEmpty()) tr("Can everyone with the link see your wishlist?") else tr("Can everyone with the link see your wishlist on %s?", shopTitle(Shop(site, "")))) + " " + tr("A private wishlist can’t be imported."), Modifier.padding(top = 8.dp, bottom = 20.dp), size = 16f)
    BigButton(tr("Try another link")) { s.typed = ""; s.step = ImportStep.HOW }
    PlainButton(tr("Open the page and import from there"), Modifier.fillMaxWidth()) { s.browsing = s.link }
    PlainButton(tr("Paste my wishes as text"), Modifier.fillMaxWidth()) { s.choose("text") }
}

/** A grey shape that breathes while something is on its way. */
@Composable
internal fun Modifier.waiting(i: Int = 0): Modifier {
    val k = ink
    val shape = round(18.dp, 12.dp)
    if (animationsOff(LocalContext.current)) return clip(shape).background(k.soft)
    val a by androidx.compose.animation.core.rememberInfiniteTransition(label = "waiting").animateFloat(
        1f, .45f, androidx.compose.animation.core.infiniteRepeatable(androidx.compose.animation.core.tween(900, i * 70), androidx.compose.animation.core.RepeatMode.Reverse), label = "waiting"
    )
    return graphicsLayer { alpha = a }.clip(shape).background(k.soft)
}
