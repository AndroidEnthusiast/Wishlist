package com.wishlist.app

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch

/*
 * Add a wish and Edit wish (design reset part 7, owner 4 December 2026; docs/decisions/design-reset.md "Part 7"): the
 * prototype's sheet; since 16 December 2026 (owner, after Giftful's form; docs/decisions/shopping.md "Add a wish, the
 * new form") with labels above the boxes: "Link or name" (not when the link came with the form), the photo row, Name,
 * Price | Save to, size chips, Private, (Edit: category and how many) and the button. Used inside the + sheet (PlusSheet.kt), for
 * Edit and for Screenshot to wish ([WishDialog]); what it holds and does is WishFormState (WishFormModel.kt), its parts
 * are in AddWishParts.kt.
 */

/** Adds a new wish, or edits [edit] when it is not null, in a sheet of its own. */
@Composable
fun WishDialog(
    edit: Wish?, initialUrl: String, chooseList: Boolean = false, startTarget: String? = null,
    // Already read from the page (Find a gift, 2.114): used instead of loading [initialUrl] again.
    initialMeta: Meta? = null,
    // Opened from a shop in Find a gift: saving tells the shop, which stays open (2.116).
    fromShop: Boolean = false,
    // Screenshot to wish (owner, 20 November 2026; ShotsFlow.kt): the cut screenshot as the photo; with several,
    // "Wish 2 of 5", Skip, "Save and next", and ✕ asks first ([onCancelAsk]). [onSaved] gets the wish's name.
    initialImage: String = "",
    step: Pair<Int, Int>? = null,
    onSkip: (() -> Unit)? = null,
    onCancelAsk: (() -> Unit)? = null,
    onSaved: ((String) -> Unit)? = null,
    onClose: () -> Unit
) {
    if (NewApp.on) { com.wishlist.app.ui.WishForm(edit, initialUrl, startTarget, initialMeta, fromShop, initialImage, step, onSkip, onCancelAsk, onSaved, null, onClose = onClose); return }
    FormSheetHost(onClose) {
        WishFormPage(edit, initialUrl, chooseList, startTarget, initialMeta, fromShop, initialImage, step, onSkip, onCancelAsk, onSaved)
    }
}

/**
 * The page itself, inside a [FormSheetHost]. [onBack]: opened from the + menu, ← goes back to it (and so does the
 * phone's Back while nothing is typed).
 */
@Composable
fun WishFormPage(
    edit: Wish?, initialUrl: String, chooseList: Boolean, startTarget: String?, initialMeta: Meta?, fromShop: Boolean,
    initialImage: String, step: Pair<Int, Int>?, onSkip: (() -> Unit)?, onCancelAsk: (() -> Unit)?, onSaved: ((String) -> Unit)?,
    onBack: (() -> Unit)? = null
) {
    val places = LocalPlaces.current
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val host = LocalFormHost.current
    val st = remember { WishFormState(ctx, edit, chooseList, fromShop, places, scope, initialUrl, initialImage) }
    var saved by remember { mutableStateOf(false) }
    // However it closes without saving (✕, the pull tab, Back, ←), the photo picked here goes and the list open before is open again.
    DisposableEffect(Unit) { onDispose { if (!saved) st.leave() } }
    SideEffect { host?.unsaved = st.unsaved }
    LaunchedEffect(Unit) { st.start(startTarget, initialUrl, initialMeta) }
    BackHandler(enabled = onCancelAsk != null || (onBack != null && !st.unsaved)) { onCancelAsk?.invoke() ?: onBack?.invoke() }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) scope.launch { st.imported(ImageStore.import(ctx, uri)) }
    }
    val cameraFile = remember { java.io.File(java.io.File(ctx.cacheDir, "share").apply { mkdirs() }, "wish_camera.jpg") }
    // Made when the camera is opened, not when the screen is (2.183): nothing is prepared that may not be used.
    val cameraUri = remember { lazy { androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", cameraFile) } }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok ->
        if (ok) scope.launch { st.imported(ImageStore.import(ctx, cameraUri.value)) }
    }

    fun close() { if (onCancelAsk != null) onCancelAsk() else host?.close?.invoke() }
    fun saveNow() {
        // Still reading the page: Save waits for it, then saves with the price found (owner, 21 November 2026).
        if (st.busy) { st.saveWaiting = true; return }
        val name = st.title.trim()
        if (st.save()) { saved = true; onSaved?.invoke(name); host?.close?.invoke() }
    }
    LaunchedEffect(st.busy) { if (!st.busy && st.saveWaiting) { st.saveWaiting = false; saveNow() } }

    // The same product already on one of your lists (owner, 2.137): said under the field; saving still works.
    val dupOf = remember(st.url) {
        val u = cleanUrl(st.url)
        if (u == null || edit != null) null
        else Repo.allMine(ctx).firstOrNull { d -> d.wishes.any { w -> w.bin == 0L && cleanUrl(w.url) == u } }
            ?.let { if (it.name == "My wishlist") tr(it.name) else it.name }
    }
    val targets = saveTargets(Repo.mineIds.map { it to (Repo.mineNames[it] ?: "My wishlist") }, Shared.lists)
    val here = Shared.active ?: MyLists.saveKey(Repo.openMine, false)
    val hereName = targets.firstOrNull { it.key == here }?.name ?: tr("My wishlist")
    var pickList by remember { mutableStateOf(false) }
    val cs = MaterialTheme.colorScheme

    Column(
        Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState())
            .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 22.dp).navigationBarsPadding()
    ) {
        // ← (from the + menu), the title, ✕.
        Row(Modifier.fillMaxWidth().padding(start = 4.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            if (onBack != null) IconButton(onClick = onBack, modifier = Modifier.offset(x = (-12).dp)) {
                Icon(AppIcons.ArrowBack, tr("Back to the menu"))
            }
            Text(
                if (step != null) tr("Wish %d of %d", step.first, step.second) else if (edit == null) tr("Add a wish") else tr("Edit wish"),
                fontSize = 20.sp, fontWeight = FontWeight.Bold, color = cs.onSurface,
                modifier = Modifier.weight(1f).offset(x = if (onBack != null) (-8).dp else 0.dp)
            )
            IconButton(onClick = { close() }, modifier = Modifier.offset(x = 8.dp)) { Icon(AppIcons.Close, tr("Close")) }
        }
        // Starting empty, or editing: "Link or name" at the top. A link that came with the form (a shop in the app,
        // a shared link) shows as "from yest.com" under the name instead (owner, 16 December 2026).
        if (!st.linkKnown) {
            OutlinedTextField(
                st.field, { st.typed(it) },
                label = { Text(tr("Link or name")) },
                placeholder = { Text(tr("Paste a link, or type…"), maxLines = 1, overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri, imeAction = ImeAction.Done),
                // A link typed by hand is read with the keyboard's Done; pasting one reads it at once.
                keyboardActions = KeyboardActions(onDone = { val t = st.field.trim(); if (!st.busy && looksLikeLink(t)) st.go(t) }),
                // Empty: Paste (owner, 23 December 2026, after Giftful). Filled in: ✕ empties it.
                trailingIcon = {
                    if (st.field.isEmpty()) PasteButton { st.paste(copiedText(ctx)) }
                    else IconButton(onClick = { st.typed("") }) { Icon(AppIcons.Close, tr("Clear"), modifier = Modifier.size(20.dp)) }
                },
                singleLine = true, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)
            )
            if (st.nothingToPaste) Text(
                tr("Nothing to paste yet. Copy a link first."), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant,
                modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp).semantics { liveRegion = LiveRegionMode.Polite }
            )
        }
        val status = when {
            st.busy && st.title.isBlank() -> tr("Looking for the name, photo and price…")
            st.busy || st.lookingForPrice -> tr("Looking for the price…")
            else -> null
        }
        status?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp)) }
        // The link couldn't be read (offline, a shop that blocks it): said here, the fields are there to fill in.
        if (st.cantRead) Text(
            tr("Couldn’t read this page. Fill in the name and price, or share a screenshot."),
            style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp)
        )
        if (st.err.isNotEmpty()) Text(st.err, style = MaterialTheme.typography.bodyMedium, color = cs.error, modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp))
        // The link couldn't be read (owner, 6 December 2026): its page as this phone sees it, to send to the app's maker.
        if (st.cantRead && st.url.isNotBlank()) TextButton(
            onClick = { st.askReport = true }, enabled = !st.reporting, modifier = Modifier.padding(top = 4.dp)
        ) { Text(if (st.reporting) tr("Sending the shop’s page…") else tr("Send the shop’s page")) }
        dupOf?.let { Text(tr("This item is already on “%s”", it), style = MaterialTheme.typography.bodyMedium, color = cs.error, modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 8.dp)) }

        // The photo row (owner, 16 December 2026): the shop's photos to choose from, the camera block last.
        WishPhotoRow(
            st.choices, st.image, reading = (st.busy && st.photos.isEmpty()) || st.photosLoading,
            onChoose = { st.choosePhoto(it) }, onOwnPhoto = { st.photoMenu = true },
            modifier = Modifier.padding(top = 12.dp)
        )
        // With a link, the name has its own box (without one, "Link or name" above is the name).
        if (st.linkKnown || st.url.isNotBlank()) {
            NameField(st, Modifier.padding(top = 12.dp))
            shopOf(st.url).takeIf { it.isNotEmpty() }?.let {
                Text(tr("from %s", it), style = MaterialTheme.typography.bodySmall, color = cs.onSurfaceVariant, modifier = Modifier.padding(start = 4.dp, top = 4.dp))
            }
        }
        // Price and Save to side by side (owner, 16 December 2026).
        Row(Modifier.fillMaxWidth().padding(top = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            PriceField(st, Modifier.weight(1f))
            if (chooseList && edit == null) SaveToField(hereName, Modifier.weight(1f)) { pickList = true }
        }
        // The price filled in from the shop's data, but the page's words didn't agree (owner, 10 December 2026).
        if (st.priceToCheck) Text(
            tr("Check this price on the shop’s page."), style = MaterialTheme.typography.bodyMedium, color = cs.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, end = 4.dp, top = 6.dp)
        )
        SizeChips(st, Modifier.padding(top = 12.dp))
        // Private only where it can work: your own lists (a shared list is for the givers).
        if (Shared.active == null) PrivateRow(st, Modifier.padding(top = 8.dp))
        if (edit != null) EditExtras(st, Modifier.padding(top = 8.dp))
        // The main button: "Getting the price…" while the page is read, then "Add to My wishlist"; it waits for a name.
        val more = step != null && step.first < step.second
        val label = when {
            st.busy || st.saveWaiting -> tr("Getting the price…")
            more -> tr("Save and next")
            step != null -> tr("Save wish")
            edit != null -> tr("Save changes")
            else -> tr("Add to %s", hereName)
        }
        CompositionLocalProvider(LocalInFormSheet provides true) {
            Button(
                onClick = { saveNow() }, enabled = st.title.isNotBlank() && !st.saveWaiting,
                modifier = Modifier.padding(top = 16.dp).fillMaxWidth().height(52.dp)
            ) { Text(label) }
        }
        if (onSkip != null) Box(Modifier.fillMaxWidth().padding(top = 6.dp), contentAlignment = Alignment.Center) {
            TextButton(onClick = onSkip) { Text(tr("Skip")) }
        }
    }

    // Take photo or Choose photo (2.212), and Remove photo once there is one: the camera block of the photo row.
    if (st.photoMenu) PhotoSourceSheet(
        onTake = { st.photoMenu = false; try { camera.launch(cameraUri.value) } catch (e: android.content.ActivityNotFoundException) { st.err = tr("Couldn’t open the camera.") } },
        onChoose = { st.photoMenu = false; picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
        onRemove = if (st.image.isNotEmpty()) ({ st.photoMenu = false; st.removePhoto() }) else null
    ) { st.photoMenu = false }
    // The photo editor after taking or choosing a photo (2.144): what is in the frame becomes the wish's photo.
    st.cropping?.let { src -> HeroEditor(src, HeroEdit(), wish = true, onSave = { chosen, e -> st.photoEdited(src, chosen, e) }, onCancel = { st.dropCrop(src) }) }
    if (pickList) PickSheet(
        tr("Save to"), targets.map { it.key to it.name }, here,
        onPick = { pickList = false; st.pickTarget(it) },
        actions = listOf(Triple(AppIcons.Add, tr("New wishlist")) { pickList = false; st.newListDlg = true }),
        onClose = { pickList = false },
        icon = { k -> listKindIcon(targets.firstOrNull { it.key == k }?.code != null) }
    )
    if (st.newListDlg) NewListDialog(
        onCreated = { id -> st.newListDlg = false; st.pickTarget(MyLists.saveKey(id, false)) },
        onClose = { st.newListDlg = false }
    )
    if (st.askReport) ReportPageDialog(tr("Send the shop’s page"), onSave = { st.report() }) { st.askReport = false }
    // Category in Edit wish (owner, 16 December 2026; before, under the form's details): New category and Edit categories.
    if (st.newCatDlg) CategoryDialog(onAdded = { st.cat = it }) { st.newCatDlg = false }
    if (st.editCats) EditCategoriesScreen(onRenamed = { o, n -> if (st.cat == o) st.cat = n }) { st.editCats = false; if (st.cat.isNotEmpty() && st.cat !in Repo.cats) st.cat = "" }
}

/** What was copied in another app, as text; null when nothing was. Read only when Paste is tapped. */
internal fun copiedText(ctx: android.content.Context): String? = try {
    val cm = ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager
    val c = cm.primaryClip
    if (c != null && c.itemCount > 0) c.getItemAt(0).coerceToText(ctx)?.toString()?.takeIf { it.isNotBlank() } else null
} catch (e: SecurityException) { null }

/** The longest name that Paste fills in from copied text. */
private const val PASTED_NAME = 200

/** What Paste puts in "Link or name": the product link in the copied text, else the text on one line as the name. */
internal fun pasteInto(copied: String?): String? {
    val t = copied?.trim().orEmpty()
    if (t.isEmpty()) return null
    Regex("https?://\\S+").find(t)?.value?.let { cleanUrl(it) }?.let { return it }
    return t.replace(Regex("\\s+"), " ").take(PASTED_NAME)
}
