package com.wishlist.app

import android.content.Context
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import java.util.Locale

/*
 * The Add / Edit wish form's state holder (the rebuild, owner 19 November 2026; MAP "How a screen is built"): what is
 * typed and chosen, reading a product link, the photo, the list it is saved to, and saving. The form (WishFormPage in
 * AddWish.kt, its parts in AddWishParts.kt) only draws. [edit]: the wish being edited, or null for a new one.
 */
@Stable
internal class WishFormState(
    private val ctx: Context, private val edit: Wish?, private val chooseList: Boolean, private val fromShop: Boolean,
    private val places: Places, private val scope: CoroutineScope, initialUrl: String,
    // A screenshot's photo, already cut in the photo editor (Screenshot to wish, owner 20 November 2026).
    initialImage: String = ""
) {
    // Which wishlist was open when this dialog started. A wish shared in from the browser can be saved to another one.
    private val startList = Shared.active
    var url by mutableStateOf(edit?.url ?: initialUrl)
    var title by mutableStateOf(edit?.title ?: "")
    var price by mutableStateOf(edit?.price?.let { "%.2f".format(Locale.US, it) } ?: "")
    var image by mutableStateOf(edit?.image ?: initialImage)
    var cur by mutableStateOf(edit?.currency ?: localCurrency())
    // A new wish starts without a category: you pick one yourself if you want (2.64).
    var cat by mutableStateOf(edit?.category ?: "")
    var sizeSel by mutableStateOf(edit?.size ?: "")
    // How many (owner, 2.128). The exact-or-similar value is kept as it was (no longer shown or chosen, 16 November 2026).
    var qty by mutableStateOf(edit?.qty ?: 1)
    var exact by mutableStateOf(edit?.exact ?: "")
    var star by mutableStateOf(edit?.star ?: false)
    // "Private wish": only on this phone, friends never see it (My wishlist only). Off unless chosen.
    var priv by mutableStateOf(edit?.priv ?: false)
    var busy by mutableStateOf(false)
    // The name and photo are in, the hidden browser is still looking for the price (owner, 21 November 2026).
    var lookingForPrice by mutableStateOf(false)
    // Save was tapped while the page was still being read: it saves once the reading is done (owner, 21 November 2026).
    var saveWaiting by mutableStateOf(false)
    private var reading: Job? = null
    // The price field when the quick read filled the form: another price there later was typed while waiting.
    private var priceBefore = ""
    var err by mutableStateOf("")
    // True after Save was tapped without a name: the name field turns red with a short message.
    var nameErr by mutableStateOf(false)
    var newCatDlg by mutableStateOf(false)
    var editCats by mutableStateOf(false)
    // The one field "Link or name" (design reset part 7, owner 4 December 2026): a link reads the page, anything else
    // is the wish's name. Editing: the link, or the name when there is no link.
    var field by mutableStateOf(edit?.url?.takeIf { it.isNotBlank() } ?: edit?.title ?: initialUrl)
    // The page of the link couldn't be read (offline, a shop that blocks it): the preview says so (owner, 4 December 2026).
    var cantRead by mutableStateOf(false)
    // A picture picked in this dialog but not saved yet. It is deleted again if you cancel or replace it.
    var picked by mutableStateOf("")
    // "+ New wishlist" from the Save to menu: the usual form, then this wish goes there (owner, 7 November 2026).
    var newListDlg by mutableStateOf(false)
    // Take photo / Choose photo, then a free crop (owner, 7 November 2026: "so the picture is perfect").
    var photoMenu by mutableStateOf(false)
    var cropping by mutableStateOf<String?>(null)
    // The price as the page gave it (2.178): another price at Save was typed by the person, and the first price check
    // leaves a typed price alone (PriceWatch).
    private var readPrice by mutableStateOf<String?>(null)

    /** The price was filled in, but the page's own words didn't agree with it (owner: fill it in and ask to check it). */
    var checkPrice by mutableStateOf(false)

    // The photo row (owner, 16 December 2026; docs/decisions/shopping.md "Add a wish, the new form"): the shop's own
    // photos (up to 5, Meta.images), the photo you took or chose here, the camera block last.
    var photos by mutableStateOf<List<String>>(emptyList())
    // Editing: the shop's photos are being read again, so you can swap to a better one (owner).
    var photosLoading by mutableStateOf(false)
    /** The photos to choose from, in order: the wish's own photo when the shop no longer has it, the shop's, yours. */
    val choices: List<String> get() = photoChoices(photos, image, picked)
    /** A photo in the row was tapped: it becomes the wish's photo. Yours stays in the row until you leave. */
    fun choosePhoto(u: String) { image = u }

    // The shop's sizes (Meta.sizes, ShopSizes), shown as chips only when the shop has sizes (owner, 16 December 2026).
    var sizes by mutableStateOf(edit?.url?.takeIf { it.isNotBlank() }?.let { u -> ShopSizes.of(ctx, u)?.sizes?.map { it.first } }.orEmpty())
    /** The size chips: the shop's sizes, plus the wish's own size when the shop doesn't list it. Empty: no chips. */
    val sizeChips: List<String> get() = if (sizeSel.isNotBlank() && sizes.none { it.equals(sizeSel, true) }) sizes + sizeSel else sizes

    /**
     * The link came with the form (a shop in the app, a shared link): no link box, only "from yest.com" under the name
     * (owner, 16 December 2026). Starting empty, and editing, the box stays.
     */
    val linkKnown: Boolean = edit == null && initialUrl.isNotEmpty()

    /** "Check this price on the shop's page.": the price filled in is the doubted one, unchanged. */
    val priceToCheck: Boolean get() = checkPrice && price.isNotBlank() && price == readPrice
    // What the shop says about the product (6 December 2026): not in the form, kept for the wish's page.
    private var about = edit?.about.orEmpty()

    // "Send the shop's page" when a link can't be read (owner, 6 December 2026; PriceReport.kt).
    var askReport by mutableStateOf(false)
    var reporting by mutableStateOf(false)

    /** Sends the shop's page as this phone reads it (and what each step did), after the question (PriceReport.kt). */
    fun report() {
        askReport = false; reporting = true; err = ""
        // In the background: leaving the form doesn't stop it (owner, 7 December 2026).
        PriceReport.sendInBackground(ctx, Wish(0L, url, title.trim(), "", "", null, null, cur, "", size = sizeSel)) { reporting = false }
    }

    /** A photo taken or chosen (its copy on the phone, null when it couldn't be used): the crop comes next. */
    fun imported(p: String?) {
        if (p == null) err = tr("Couldn’t use that picture.") else { cropping = p; err = "" }
    }

    /** Cancel: a picture picked here goes, and the wishlist that was open before is open again. */
    fun leave() {
        reading?.cancel()
        if (picked.isNotEmpty()) ImageStore.delete(ctx, picked)
        // Cancelled after choosing another wishlist: go back to the one that was open.
        if (Shared.active != startList) {
            if (startList == null) Shared.close() else Shared.open(ctx, startList)
        }
    }

    /** What the first, quick read found (name, photo) while the price is still being looked for. */
    fun useFirst(m: Meta) {
        title = m.title; cur = m.currency
        if (!ImageStore.isLocal(image)) image = if (m.image.isNotEmpty() || edit == null) m.image else image
        if (m.about.isNotBlank()) about = m.about
        usePhotos(m)
        priceBefore = price
        lookingForPrice = true
    }

    /**
     * Fills the form from what was read from a page (a link, or the shop page on screen in Find a gift). [shown]: what
     * the quick read already put in the form; whatever was typed over it since is kept.
     */
    fun useMeta(read: Meta?, shown: Meta? = null) {
        lookingForPrice = false
        // Never wrong silently (owner, 7 December 2026): a price the cross-check doubts (ShopPlaces) is filled in, but
        // marked "Check this price on the shop's page." with the Price field open (owner, 10 December 2026).
        val doubted = read != null && read.price != null && url.isNotBlank() && ShopPlaces.doubtful(ctx, url, read)
        val m = read
        if (m != null && !m.blocked) {
            // Sizes with their own price (owner, 7 December 2026): the size in the shared link fills in the wish's
            // size; the shop's sizes are kept for "Which size?" on the wish's page.
            if (sizeSel.isBlank() && m.size.isNotBlank()) sizeSel = m.size
            if (url.isNotBlank()) ShopSizes.note(ctx, url, m)
            sizes = m.sizes.map { it.first }
            usePhotos(m)
        }
        if (shown != null && m != null && !m.blocked) {
            title = keepTyped(title, shown.title, m.title)
            if (m.about.isNotBlank()) about = m.about
            if (!ImageStore.isLocal(image)) image = keepTyped(image, shown.image, m.image)
            // A price typed while waiting stays; the currency goes with the price.
            if (price == priceBefore && (m.price != null || edit == null)) {
                cur = m.currency
                price = m.price?.let { "%.2f".format(Locale.US, it) }.orEmpty(); readPrice = price
            }
            if (m.price == null && price.isBlank()) err = noPriceSaid(m)
            askAfter(m, doubted)
            return
        }
        if (m == null || m.blocked) {
            // Said in the preview, where the name and price can be typed (AddWish.kt).
            cantRead = true
        } else {
            // The shop's sales text no longer fills Description (owner, 2.137): it stays free for your own words.
            title = m.title; cur = m.currency
            about = m.about.ifBlank { about }
            // A picture you chose yourself is kept. Otherwise the image comes from the link.
            if (!ImageStore.isLocal(image)) image = if (m.image.isNotEmpty() || edit == null) m.image else image
            if (m.price != null || edit == null) { price = m.price?.let { "%.2f".format(Locale.US, it) }.orEmpty(); readPrice = price }
            if (m.price == null) err = noPriceSaid(m)
            askAfter(m, doubted)
        }
    }

    /** After a page was read: a price filled in that the page's words doubt is marked "Check this price". */
    @Suppress("UNUSED_PARAMETER")
    private fun askAfter(m: Meta, doubted: Boolean) {
        checkPrice = doubted && price.isNotBlank() && price == readPrice
    }

    /** The shop's photos from a page that was read (its main photo alone when it gave no list). */
    private fun usePhotos(m: Meta) {
        val found = m.images.ifEmpty { listOfNotNull(m.image.ifBlank { null }) }
        if (found.isNotEmpty()) photos = found
    }

    /**
     * Edit wish (owner, 16 December 2026: "Edit wish gets the photo row too"): the shop's photos are read again; only
     * the photos are used, nothing else in the form changes. Offline or a shop that refuses: the row keeps the wish's
     * own photo and the camera block.
     */
    fun loadPhotos() {
        val u = edit?.url?.takeIf { it.isNotBlank() } ?: return
        photosLoading = true
        scope.launch {
            // As the add path below: fetchMeta answers a page it can't read with an empty Meta, it doesn't throw.
            val m = fetchMeta(u, ctx, quick = true, onFirst = { f -> if (f.images.isNotEmpty()) photos = f.images }, size = sizeSel)
            if (m != null && !m.blocked) {
                if (m.images.isNotEmpty()) photos = m.images
                if (m.sizes.isNotEmpty()) sizes = m.sizes.map { it.first }
            }
            photosLoading = false
        }
    }

    /** Edit wish, another link: its photos and sizes come from the new page; the name and price stay yours. */
    fun photosFrom(u: String) {
        photos = emptyList(); sizes = emptyList(); photosLoading = true; about = ""
        scope.launch {
            val m = fetchMeta(u, ctx, quick = true, size = sizeSel)
            if (url == u && m != null && !m.blocked) usePhotos(m).also { sizes = m.sizes.map { s -> s.first } }
            photosLoading = false
        }
    }

    /** Why there is no price: the price depends on the size (chosen on the wish's page, owner), or none was found. */
    private fun noPriceSaid(m: Meta): String =
        if (m.check == "differs") tr("We couldn’t be sure of the price on that page, so it wasn’t filled in. Check the shop’s page and type it in.")
        else if (m.sizes.isNotEmpty()) tr("The price depends on the size. Choose a size on the wish’s page after saving.")
        else tr("No price found on that page. Add it to track price drops.")

    /** Reads the product page of link [raw] and fills the form. */
    fun go(raw: String) {
        val u = cleanUrl(raw)
        if (u == null) { err = tr("Enter a full product link"); return }
        url = u; busy = true; err = ""; lookingForPrice = false; cantRead = false; checkPrice = false
        // Another product: its own photos and sizes.
        photos = emptyList(); sizes = emptyList()
        // Another product: what the shop said about the old one goes (6 December 2026).
        if (u != edit?.url) about = ""
        reading?.cancel()
        reading = scope.launch {
            var shown: Meta? = null
            val m = fetchMeta(u, ctx, quick = true, onFirst = { shown = it; useFirst(it) }, size = sizeSel)
            useMeta(m, shown)
            busy = false
        }
    }

    /**
     * Typed into "Link or name": a whole link pasted reads its page at once ([go]); a link typed by hand waits for the
     * keyboard's Done; anything else is the wish's name, and then there is no link.
     */
    fun typed(v: String) {
        nothingToPaste = false
        val before = field
        field = v
        val t = v.trim()
        if (looksLikeLink(t)) {
            url = t
            if (v.length - before.length > 3) go(t)
        } else {
            reading?.cancel(); busy = false; lookingForPrice = false; cantRead = false
            // What was said about the link's page goes with the link (owner, 10 December 2026: it stayed after clearing it).
            if (url.isNotBlank()) { err = ""; checkPrice = false; photos = emptyList(); sizes = emptyList() }
            url = ""
            if (edit == null || edit.url.isBlank()) { title = v; if (v.isNotBlank()) nameErr = false }
        }
    }

    /** Paste was tapped with nothing copied: said under the field until something is filled in. */
    var nothingToPaste by mutableStateOf(false)
        private set

    /** Paste: the copied link reads its page at once, other text is the name ([pasteInto]). */
    fun paste(copied: String?) {
        val t = pasteInto(copied)
        if (t == null) nothingToPaste = true else typed(t)
    }

    /** The name changed in its field: with no link, "Link or name" holds the name, so it follows. */
    fun nameTyped(v: String) {
        title = v
        if (v.isNotBlank()) nameErr = false
        if (!looksLikeLink(field.trim())) field = v
    }

    /** Something was typed or chosen that would be lost: Back asks first (FormSheetHost). */
    val unsaved: Boolean get() =
        if (edit == null) this.field.isNotBlank() || title.isNotBlank() || image.isNotBlank()
        else title != edit.title || price != (edit.price?.let { "%.2f".format(Locale.US, it) } ?: "") ||
            image != edit.image || url != edit.url || sizeSel != edit.size || qty != edit.qty || priv != edit.priv

    // A wish shared in from the browser goes where the last one went (My wishlist, private, or a shared list).
    fun pickTarget(key: String) {
        val mineId = MyLists.idOfSaveKey(key)
        if (mineId != null) {
            Shared.close()
            Repo.openMine(ctx, mineId)
        } else if (Shared.lists.any { it.code == key }) {
            Shared.open(ctx, key); priv = false
        }
        // Every wishlist has its own categories; none is picked for you.
        cat = ""
    }

    /** When the form opens: the list to save to, and the page of a shared link read (or what was read already). */
    fun start(startTarget: String?, initialUrl: String, initialMeta: Meta?) {
        if (chooseList && edit == null) pickTarget(startTarget ?: Repo.lastSaveTo)
        // Added while a category filter is on: the wish gets that category (owner, 4 December 2026).
        if (edit == null) places.listCat.takeIf { it.isNotEmpty() && it in Repo.cats && (Shared.active ?: Repo.openMine) == places.listCatOf }?.let { cat = it }
        if (edit == null && initialUrl.isNotEmpty()) {
            if (initialMeta != null) { url = initialUrl; useMeta(initialMeta) } else go(initialUrl)
        }
        if (edit != null) loadPhotos()
    }

    /** ✕ on the photo: a picture picked here goes at once. */
    fun removePhoto() {
        if (picked.isNotEmpty() && picked == image) { ImageStore.delete(ctx, picked); picked = "" }
        image = ""
    }

    /** The photo editor's result ([chosen] from the photo [src], edited as [e]) becomes the wish's photo. */
    fun photoEdited(src: String, chosen: String, e: HeroEdit) {
        cropping = null
        scope.launch {
            val out = renderWishPhoto(ctx, chosen, e) ?: chosen
            if (out != chosen) ImageStore.delete(ctx, chosen)
            if (src != chosen && src != out) ImageStore.delete(ctx, src)
            if (picked.isNotEmpty() && picked != out) ImageStore.delete(ctx, picked)
            picked = out; image = out
        }
    }

    /** What is in the frame of the photo page (ui/PhotoEditor.kt) becomes the wish's photo; [src] goes unless it was the wish's own. */
    fun photoCut(src: String, out: String) {
        cropping = null
        if (src != edit?.image) ImageStore.delete(ctx, src)
        if (picked.isNotEmpty() && picked != out && picked != src) ImageStore.delete(ctx, picked)
        picked = out; image = out
    }

    /** The photo editor's back arrow: the new photo goes (the wish keeps the picture it had). */
    fun dropCrop(src: String) { cropping = null; if (src != image) ImageStore.delete(ctx, src) }

    /** Saving the wish (the Save button). False without a name: every wish needs one (owner, 20 November 2026). */
    fun save(): Boolean {
        if (title.isBlank()) { nameErr = true; return false }
        val p = price.replace(',', '.').toDoubleOrNull()
        val u = cleanUrl(url) ?: url.trim()
        // A picture that was replaced or removed in this dialog is no longer needed.
        if (edit != null && edit.image != image) ImageStore.delete(ctx, edit.image)
        // Your own photo, taken here but then not chosen in the row: it goes.
        if (picked.isNotEmpty() && picked != image) ImageStore.delete(ctx, picked)
        picked = ""
        // Your own wishlists only: collab wishlists share one price between everyone's phones.
        val typedPrice = p != null && Shared.active == null && u.isNotBlank() && price != readPrice &&
            (edit == null || !PriceWatch.same(p, edit.price))
        if (edit == null) {
            val newId = System.currentTimeMillis()
            if (typedPrice && p != null) PriceWatch.noteTyped(ctx, newId, u, p)
            Repo.add(
                ctx,
                Wish(
                    newId, u, title.trim(), "", image, p, null, cur, cat,
                    star = star && Shared.active == null, size = sizeSel, by = Repo.authorName,
                    priv = priv && Shared.active == null, qty = qty, exact = exact, about = about
                )
            )
            if (chooseList) Repo.setLastSaveTo(ctx, Shared.active ?: MyLists.saveKey(Repo.openMine, false))
            if (fromShop) places.shopSaved(Repo.listName)
        } else {
            if (typedPrice && p != null) PriceWatch.noteTyped(ctx, edit.id, u, p)
            Repo.replace(
                ctx,
                edit.copy(
                    url = u, title = title.trim(), desc = "", image = image, price = p,
                    oldPrice = if (p == edit.price) edit.oldPrice else null,
                    currency = cur, category = cat, star = star && Shared.active == null, note = "", size = sizeSel,
                    priv = priv && Shared.active == null, qty = qty, exact = exact,
                    // Another link is another product: "Sold out" was about the old one (6 December 2026).
                    sold = if (u == edit.url) edit.sold else 0L,
                    about = if (u.isBlank()) "" else about
                ),
                base = edit
            )
        }
        return true
    }
}

/**
 * A field filled twice from a page (the quick read, then the hidden browser): the second value replaces the first
 * only when nobody typed over it ([current] is still what was [shown], or empty) and the second has something.
 */
internal fun keepTyped(current: String, shown: String, found: String): String =
    if ((current == shown || current.isBlank()) && found.isNotBlank()) found else current

/** "https://…" with a dot after it: a link, not a name (the "Link or name" field). */
internal fun looksLikeLink(t: String): Boolean = Regex("^https?://\\S+\\.\\S+").containsMatchIn(t)

/**
 * The photo row's photos (owner, 16 December 2026): the wish's current photo first when it isn't one of the shop's
 * (an old photo, one from a screenshot), then the shop's own (at most 5), then the one you took or chose here
 * ([own]); each once.
 */
internal fun photoChoices(shop: List<String>, current: String, own: String): List<String> {
    val out = LinkedHashSet<String>()
    if (current.isNotBlank() && current !in shop && current != own) out.add(current)
    shop.take(5).forEach { if (it.isNotBlank()) out.add(it) }
    if (own.isNotBlank()) out.add(own)
    return out.toList()
}
