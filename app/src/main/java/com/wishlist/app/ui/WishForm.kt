package com.wishlist.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wishlist.app.*
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.SnackbarHostState
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import kotlinx.coroutines.launch

/*
 * Adding and editing a wish, in one sheet: one box first ("Paste a link or type a name"), then the wish as it will be.
 * What it holds and saves is [WishFormState]; the steps inside the sheet (a photo, the wishlist, the category) are in
 * WishFormSteps.kt.
 */

/** Which step of the sheet shows. */
internal enum class FormStep { FIRST, WISH, PHOTO, WISHLIST, NEWLIST, LINK, CATEGORY, NEWCAT, EDITCATS }

/** The + and "Add a wish": with the other things you can make under it when it comes from the +. */
@Composable
internal fun AddWish(a: AppState, snack: SnackbarHostState) {
    val fromPlus = a.plusMenu
    val close = { a.plusMenu = false; a.prefillMeta = null; a.fromShop = false; a.prefill = ""; a.adding = false; a.addTarget = null; a.addFromMenu = false }
    val here = if (a.prefill.isEmpty() && !a.fromShop && !fromPlus) (Shared.active ?: MyLists.saveKey(Repo.openMine, false)) else null
    key(a.prefill) {
        WishForm(null, a.prefill, a.addTarget ?: here, a.prefillMeta, a.fromShop, snack = snack, onClose = close, more = if (fromPlus) ({ st ->
            Column(Modifier.padding(top = 18.dp)) {
                val make = { what: () -> Unit -> what(); st.close() }
                MoreToMake(Icons.bag, tr("New wishlist"), 0) { make { a.plusNew = "mine" } }
                MoreToMake(Icons.group, tr("New wishlist group"), 1) { make { a.plusNew = "group" } }
                MoreToMake(Icons.swap, tr("New gift exchange"), 2) { make { a.newExchange = true } }
            }
        }) else null)
    }
}

@Composable
private fun MoreToMake(icon: Glyph, text: String, i: Int, onTap: () -> Unit) = RowItem(text, i = i, minHeight = 60.dp, lead = { RoundIcon(icon, 44.dp, i) }, onTap = onTap)

/** Changing a wish. */
@Composable
internal fun EditWish(w: Wish, onClose: () -> Unit) = WishForm(w, "", null, null, false, snack = LocalAppSnack.current, onClose = onClose)

/**
 * The sheet. [step], [onSkip], [onStop] and [onSaved] are for screenshots that become wishes one by one (ShotsFlow).
 */
@Composable
internal fun WishForm(
    edit: Wish?, link: String, target: String?, meta: Meta?, fromShop: Boolean, image: String = "", step: Pair<Int, Int>? = null,
    onSkip: (() -> Unit)? = null, onStop: (() -> Unit)? = null, onSaved: ((String) -> Unit)? = null, snack: SnackbarHostState?, more: (@Composable (SheetState) -> Unit)? = null, onClose: () -> Unit
) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val places = LocalPlaces.current
    val app = LocalApp.current
    val f = remember { WishFormState(ctx, edit, edit == null, fromShop, places, scope, link, image) }
    var at by remember { mutableStateOf(if (edit == null && link.isEmpty() && image.isEmpty()) FormStep.FIRST else FormStep.WISH) }
    var saved by remember { mutableStateOf(false) }
    val online = LocalOnline.current
    DisposableEffect(Unit) { onDispose { if (!saved) f.leave() } }
    LaunchedEffect(Unit) { f.start(target, link, meta) }
    // Offline the page can't be read: the wish is saved with its link and filled in later.
    val waits = f.cantRead && !online && edit == null && Shared.active == null
    LaunchedEffect(waits) { if (waits && f.title.isBlank()) f.title = ImportFill.nameFor(shopName(ctx, f.url)) }
    val pick = rememberPhotoPick { f.imported(it); if (it != null && at != FormStep.WISH) at = FormStep.WISH }
    val title = if (edit != null) tr("Edit wish") else if (step != null) tr("Wish %1\$d of %2\$d", step.first, step.second) else tr("Add a wish")

    Sheet(onClose = { onStop?.invoke() ?: onClose() }, title = if (at == FormStep.FIRST || at == FormStep.WISH) title else null) { st ->
        SideEffect { st.unsaved = !saved && f.unsaved && at != FormStep.FIRST && onStop == null }
        fun save() {
            if (f.busy) { f.saveWaiting = true; return }
            val name = f.title.trim(); val where = Repo.listName; val fill = waits
            if (!f.save()) return
            saved = true; st.unsaved = false
            if (fill) Repo.wishes.maxByOrNull { it.id }?.let { ImportFill.queue(ctx, Repo.openMine, listOf(it.id)) }
            onSaved?.invoke(name)
            if (onSaved == null && !fromShop) app.scope.launch { snack?.showToast(if (edit != null) tr("Changes saved") else tr("Added to %s", where)) }
            st.close()
        }
        LaunchedEffect(f.busy) { if (!f.busy && f.saveWaiting) { f.saveWaiting = false; save() } }
        when (at) {
            FormStep.FIRST -> First(f, pick, onRead = { at = FormStep.WISH }) { more?.invoke(st) }
            FormStep.WISH -> TheWish(f, edit, waits, go = { at = it }, step, onSkip) { save() }
            else -> FormSteps(f, at, edit, pick) { at = it }
        }
    }
    f.cropping?.let { src -> PhotoEditor(src, PhotoFor.WISH, onCancel = { f.dropCrop(src) }) { f.photoCut(src, it) } }
}

/** One box: a link is read, anything else is the name. Or start with a photo. */
@Composable
private fun First(f: WishFormState, pick: PhotoPick, onRead: () -> Unit, more: @Composable () -> Unit) {
    val ctx = LocalContext.current
    var text by remember { mutableStateOf("") }
    var nothing by remember { mutableStateOf(false) }
    fun next(raw: String) {
        val t = pasteInto(raw) ?: return
        val url = if (looksLikeLink(t)) t else if (Regex("^(www\\.)?[\\w-]+(\\.[\\w-]+)+/\\S*$").matches(t)) "https://$t" else null
        if (url != null) { f.field = url; f.go(url) } else { f.field = t; f.title = t }
        onRead()
    }
    Box1(text, { v -> nothing = false; val pasted = v.length - text.length > 3 && looksLikeLink(v.trim()); text = v; if (pasted) next(v) }, tr("Paste a link or type a name"), label = tr("Link or name"), action = ImeAction.Next, onDone = { next(text) }) {
        Pill(if (text.isBlank()) tr("Paste") else tr("Next"), strong = text.isNotBlank()) {
            if (text.isNotBlank()) next(text) else { val c = copiedText(ctx); if (pasteInto(c) == null) nothing = true else next(c!!) }
        }
    }
    if (nothing) Small(tr("Nothing to paste yet. Copy a link first."), Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite })
    PhotoButtons(pick, Modifier.padding(top = 12.dp))
    if (f.err.isNotEmpty()) Wrong(f.err)
    more()
}

/** The wish: its photo, name and price, and what else you can say about it. */
@Composable
private fun TheWish(f: WishFormState, edit: Wish?, waits: Boolean, go: (FormStep) -> Unit, step: Pair<Int, Int>?, onSkip: (() -> Unit)?, save: () -> Unit) {
    val ctx = LocalContext.current
    val k = ink
    val dup = remember(f.url) { if (edit != null) null else cleanUrl(f.url)?.let { u -> Repo.allMine(ctx).firstOrNull { d -> d.wishes.any { it.bin == 0L && cleanUrl(it.url) == u } }?.let { Repo.mineName(it.id) } } }
    val said = when {
        waits -> tr("You’re offline. Add it now, and the name, photo and price are filled in when you’re connected.")
        f.cantRead -> tr("We couldn’t read this page. Fill in the name yourself; the link is saved.")
        dup != null -> tr("You already have this on “%s”. You can still add it.", dup)
        else -> null
    }
    if (said != null) Note(Modifier.padding(bottom = 14.dp)) {
        Words(said, size = 15f)
        if (f.cantRead && !waits) PlainSend(f)
    }
    val reading = f.busy && f.title.isBlank()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(Modifier.size(128.dp, 158.dp)) {
            if (f.image.isBlank()) Box(Modifier.fillMaxSize().tap(label = tr("Add a photo")) { go(FormStep.PHOTO) }, contentAlignment = Alignment.Center) {
                NoPhotoYet(Modifier.fillMaxSize(), 22.dp, plus = false)
                if (reading) Spinner() else Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) { Pic(Icons.photo); Words(tr("Add a photo"), size = 14f, weight = W6) }
            } else {
                Photo(f.image, Modifier.fillMaxSize(), 22.dp, label = tr("The wish’s photo"))
                if (ImageStore.isLocal(f.image)) Box(Modifier.align(Alignment.BottomEnd).padding(6.dp).block(k, androidx.compose.foundation.shape.CircleShape, k.raised, 0.dp, 2.dp)) {
                    IconTap(Icons.edit, tr("Edit this photo"), size = 18.dp) { f.cropping = f.image }
                }
            }
        }
        Column(Modifier.weight(1f)) {
            if (reading) Small(tr("Looking for the name, photo and price…"), Modifier.padding(top = 10.dp).semantics { liveRegion = LiveRegionMode.Polite }, size = 15f)
            else {
                val fr = remember { FocusRequester() }
                FocusSoon(fr, edit == null && f.title.isBlank())
                Typing(f.title, { f.nameTyped(it.take(200)) }, tr("Name of the wish"), k.words(19f, W7, line = 1.25f), Modifier.fillMaxWidth().padding(vertical = 8.dp), lines = 4, action = ImeAction.Next, focus = fr)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Words(currencySymbol(f.cur).trim(), size = 18f, weight = W6, color = if (f.price.isBlank()) k.muted else k.ink)
                    Typing(f.price, { f.price = it.take(12) }, if (f.lookingForPrice) tr("Looking…") else tr("Price"), k.words(18f, W6), Modifier.weight(1f).heightIn(min = 44.dp).padding(vertical = 10.dp), label = tr("Price"), type = KeyboardType.Decimal)
                }
                if (f.url.isNotBlank()) Row(Modifier.padding(top = 4.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(7.dp)) {
                    ShopMark(f.url, 20.dp, 6.dp); Small(shopName(ctx, f.url), max = 1, weight = W6)
                }
            }
        }
    }
    if (f.nameErr) Wrong(tr("Every wish needs a name."))
    if (f.priceToCheck) Small(tr("Check this price on the shop’s page."), Modifier.padding(top = 8.dp))
    if (f.err.isNotEmpty()) Small(f.err, Modifier.padding(top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite })
    MorePhotos(f) { go(FormStep.PHOTO) }
    if (f.sizeChips.isNotEmpty()) Row(Modifier.fillMaxWidth().padding(top = 12.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        f.sizeChips.forEach { s -> Chip(s, f.sizeSel.equals(s, true)) { f.sizeSel = if (f.sizeSel.equals(s, true)) "" else s } }
    }
    Gap(8.dp)
    if (edit == null) ValueLine(tr("Wishlist"), Repo.listName) { go(FormStep.WISHLIST) }
    else {
        ValueLine(tr("Link"), f.url.ifBlank { null }?.let { shopName(ctx, it) } ?: tr("None")) { go(FormStep.LINK) }
        ValueLine(tr("Category"), f.cat.ifBlank { null }?.let { catLabel(it) } ?: tr("None")) { go(FormStep.CATEGORY) }
        Stepper(tr("How many"), f.qty, 1, 99) { f.qty = it }
    }
    if (Shared.active == null) SwitchLine(tr("Make this wish private"), f.priv, note = if (f.priv) tr("Only you can see it.") else null) { f.priv = it }
    val more = step != null && step.first < step.second
    BigButton(if (edit != null) tr("Save") else if (more) tr("Add and go to the next") else tr("Add wish"), Modifier.padding(top = 12.dp), enabled = f.title.isNotBlank() || f.busy, busy = f.saveWaiting, onTap = save)
    if (onSkip != null) PlainButton(tr("Skip this one"), Modifier.padding(top = 4.dp), onTap = onSkip)
}

/** The shop's other photos, and your own. */
@Composable
private fun MorePhotos(f: WishFormState, own: () -> Unit) {
    val all = f.choices.filter { it == f.image || !BrokenPhotos.isBroken(it) }
    if (f.image.isBlank() && all.isEmpty()) return
    val k = ink
    Row(Modifier.fillMaxWidth().padding(top = 12.dp).horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        all.forEachIndexed { n, u ->
            val on = u == f.image
            val shape = round(17.dp, 12.dp)
            Box(Modifier.clip(shape).insideLine(if (on) 2.5.dp else 0.dp, if (k.chaos) Loud.hot else k.accent, shape).tap(label = tr("Use this photo")) { f.choosePhoto(u) }.semantics { selected = on; contentDescription = tr("Photo %1\$d of %2\$d", n + 1, all.size) }.padding(4.dp)) {
                Photo(u, Modifier.size(52.dp, 60.dp), 13.dp, line = 0.dp)
            }
        }
        Box(Modifier.size(60.dp, 68.dp).padding(4.dp).clip(round(13.dp)).then(Modifier.block(k, round(13.dp), if (k.chaos) k.card else k.softRaised, 0.dp, 2.dp)).tap(label = tr("Your own photo"), onTap = own), contentAlignment = Alignment.Center) { Pic(Icons.photo) }
    }
}

/** A page that couldn't be read can be sent to the app's maker, so it works next time. */
@Composable
private fun PlainSend(f: WishFormState) {
    if (f.url.isBlank()) return
    Words(if (f.reporting) tr("Sending…") else tr("Help fix this: send us the page"), Modifier.tap(enabled = !f.reporting) { f.askReport = true }.padding(vertical = 10.dp), size = 14.5f, weight = W6, color = if (ink.chaos) ink.ink else ink.accent)
    if (f.askReport) Ask(tr("Send us this page?"), tr("We get the shop’s page as your phone reads it, with its link and the price we found. Not your name, and nothing from your wishlists."), tr("Send"), danger = false, onNo = { f.askReport = false }) { f.report() }
}
