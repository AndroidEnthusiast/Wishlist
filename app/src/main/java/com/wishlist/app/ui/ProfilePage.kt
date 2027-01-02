package com.wishlist.app.ui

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

import com.wishlist.app.Backup
import com.wishlist.app.openFrom
import com.wishlist.app.HeroEdit
import com.wishlist.app.RecoveryKey
import com.wishlist.app.Restore
import com.wishlist.app.rememberPeople
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.foundation.text.selection.SelectionContainer

/* Your profile and your recovery key (owner, 2 January 2027): one page each; Edit profile is one sheet for the photo, the name and About me. */

@Composable
internal fun ProfilePage(a: AppState, snack: SnackbarHostState, onBack: () -> Unit) {
    val ctx = LocalContext.current
    val k = ink
    var editing by remember { mutableStateOf(false) }
    val name = Shared.lastName
    val saved = remember(RecoveryKey.cardShown) { RecoveryKey.saved(ctx) }
    Column(Modifier.fillMaxSize()) {
        Bar(onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 60.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Face(Friends.myPhoto, name, 104.dp, me = true)
            Title(name.ifBlank { tr("Your profile") }, Modifier.padding(top = 14.dp), size = 30f, align = TextAlign.Center)
            if (Friends.myBio.isNotBlank()) Small(Friends.myBio, Modifier.padding(top = 6.dp).widthIn(max = 290.dp), size = 16f, align = TextAlign.Center)
            Pill(tr("Edit profile"), Modifier.padding(top = 16.dp, bottom = 22.dp), icon = Icons.edit) { editing = true }
            if (!saved && Config.enabled) Note(Modifier.padding(bottom = 14.dp), tint = true) {
                Name(tr("Save your recovery key"), size = 17f)
                Small(tr("If you lose this phone or get a new one, this key brings all your wishlists back."), Modifier.padding(top = 4.dp, bottom = 14.dp), size = 15f, color = k.ink)
                Pill(tr("Show my key"), strong = true) { a.nav.openFrom(RECOVERY) }
            }
            ProfileRow(tr("Bought and received"), Icons.received, 0) { a.nav.openFrom(Route.RECEIVED) }
            ProfileRow(tr("Bin"), Icons.bin, 1) { a.nav.openFrom(Route.BIN) }
            if (saved && Config.enabled) ProfileRow(tr("Recovery key"), Icons.key, 2, tr("Saved")) { a.nav.openFrom(RECOVERY) }
            ProfileRow(tr("App settings"), Icons.settings, 3) { a.nav.openFrom(Route.SETTINGS) }
        }
    }
    if (editing) EditProfile(a, snack) { editing = false }
}

@Composable
private fun ProfileRow(name: String, icon: Glyph, i: Int, value: String? = null, onTap: () -> Unit) =
    RowItem(name, i = i, minHeight = 62.dp, lead = { RowIcon(icon, Modifier.size(42.dp)) }, end = {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) { value?.let { Small(it) }; Pic(Icons.next, size = 18.dp, tint = ink.muted) }
    }, onTap = onTap)

/** Your photo, name and About me together. The photo is saved at once, the words with Save. */
@Composable
internal fun EditProfile(a: AppState, snack: SnackbarHostState, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val people = rememberPeople()
    var name by remember { mutableStateOf(Shared.lastName) }
    var bio by remember { mutableStateOf(Friends.myBio) }
    var wrong by remember { mutableStateOf<String?>(null) }
    var moving by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    val menu = rememberFold()
    fun say(t: String) { a.scope.launch { snack.showToast(t) } }
    val pick = rememberPhotoPick { if (it == null) say(tr("Couldn’t use that photo. Try another one.")) else moving = it }
    val has = Friends.myPhoto.isNotEmpty()
    Sheet(onClose, tr("Edit profile")) { st ->
        st.unsaved = name.trim() != Shared.lastName || bio.trim() != Friends.myBio
        Row(Modifier.padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            Box(if (busy) Modifier.waiting() else Modifier) { Face(Friends.myPhoto, name, 72.dp, me = true) }
            Pill(if (has) tr("Change photo") else tr("Add a photo"), Modifier.foldsFrom(menu), enabled = !busy) { menu.open = true }
        }
        Field(tr("Name"), name, { name = it.take(30); wrong = null }, Modifier.padding(top = 8.dp), error = wrong, caps = KeyboardCapitalization.Words)
        Field(tr("About me"), bio, { bio = it.replace('\n', ' ').take(Friends.BIO_MAX) }, Modifier.padding(top = 16.dp), hint = tr("What do you love?"))
        Small(tr("Your friends see your photo, your name and this line."), Modifier.padding(top = 8.dp, bottom = 16.dp), size = 14f)
        BigButton(tr("Save")) {
            if (name.isBlank()) { wrong = tr("Fill in your name, so friends know who you are"); return@BigButton }
            val n = name.trim(); val b = bio.trim(); val newName = n != Shared.lastName; val newBio = b != Friends.myBio
            if (newName) people.setName(n)
            st.close()
            a.scope.launch {
                // Kept on this phone first; what couldn't be sent goes with the next refresh.
                val sent = try { if (newName) people.sendName(); if (newBio) people.setBio(b); true } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; false }
                snack.showToast(if (sent) tr("Profile saved") else tr("Saved on this phone. Your friends see it when you’re connected again."))
            }
        }
    }
    Fold(menu, listOfNotNull(
        Choice(tr("Choose photo"), Icons.photo) { pick.choose() },
        Choice(tr("Take photo"), Icons.camera) { pick.take() },
        if (Friends.photoSrc.isNotEmpty()) Choice(tr("Edit photo"), Icons.edit) { moving = Friends.photoSrc } else null,
        if (has) Choice(tr("Delete photo"), Icons.bin, danger = true, line = true) {
            a.scope.launch { snack.showToast(try { people.removePhoto(); tr("Photo deleted") } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; tr("Couldn’t reach the server. Check your connection.") }) }
        } else null
    ))
    moving?.let { src ->
        val kept = src == Friends.photoSrc
        PhotoEditor(src, PhotoFor.ME, onCancel = { moving = null; if (!kept) ImageStore.delete(ctx, src) }) { out ->
            moving = null; busy = true
            a.scope.launch {
                try { if (!people.setPhoto(out, HeroEdit())) snack.showToast(tr("Couldn’t use that photo. Try another one.")) }
                catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; snack.showToast(tr("Your friends see the new photo when you’re connected again.")) }
                busy = false
            }
        }
    }
}

// ---------- the recovery key ----------

@Composable
internal fun KeyPage(a: AppState, snack: SnackbarHostState, onBack: () -> Unit) {
    var old by remember { mutableStateOf(false) }
    var file by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize()) {
        Bar(onBack)
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 60.dp)) {
            Title(tr("Your recovery key"), size = 30f)
            Small(tr("If you lose this phone or get a new one, this key brings all your wishlists back. Keep it somewhere other than this phone."), Modifier.padding(top = 8.dp), size = 16f)
            KeyAndSave { a.scope.launch { snack.showToast(it) } }
            ValueLine(tr("Use the key from my old phone"), modifier = Modifier.padding(top = 10.dp)) { old = true }
            ValueLine(tr("Backup file")) { file = true }
        }
    }
    if (old) OldKey(ask = true) { old = false }
    if (file) BackupFile(a, snack) { file = false }
}

/** The key with its two ways to keep it. */
@Composable
internal fun KeyAndSave(say: (String) -> Unit) {
    val ctx = LocalContext.current
    val k = ink
    val scope = rememberCoroutineScope()
    val key = remember { RecoveryKey.pretty(RecoveryKey.key(ctx)) }
    val half = key.length / 2
    SelectionContainer(Modifier.padding(vertical = 14.dp)) {
        androidx.compose.material3.Text(
            key.take(half) + "\n" + key.drop(half + 1),
            Modifier.fillMaxWidth().block(k, round(20.dp, 14.dp), if (k.chaos) k.card else k.soft, 5.dp).padding(vertical = 16.dp, horizontal = 8.dp).semantics { contentDescription = tr("Your recovery key") + ": " + key },
            style = k.words(18f, W6).copy(lineHeight = androidx.compose.ui.unit.TextUnit(31f, androidx.compose.ui.unit.TextUnitType.Sp), fontFamily = FontFamily.Monospace, letterSpacing = androidx.compose.ui.unit.TextUnit(.3f, androidx.compose.ui.unit.TextUnitType.Sp)), color = k.ink, textAlign = TextAlign.Center
        )
    }
    BigButton(tr("Save in my password manager")) {
        scope.launch {
            if (RecoveryKey.saveToPasswordManager(ctx)) { RecoveryKey.markSaved(ctx); say(tr("Saved in your password manager")) }
            else say(tr("Not saved in a password manager. You can copy the key instead."))
        }
    }
    PlainButton(tr("Copy")) {
        (ctx.getSystemService(android.content.Context.CLIPBOARD_SERVICE) as android.content.ClipboardManager).setPrimaryClip(android.content.ClipData.newPlainText(tr("Recovery key"), key).apply {
            // Android hides it in its "copied" bubble.
            description.extras = android.os.PersistableBundle().apply { putBoolean("android.content.extra.IS_SENSITIVE", true) }
        })
        RecoveryKey.markSaved(ctx); say(tr("Recovery key copied"))
    }
    Small(tr("Anyone with this key can open your wishlists. Don’t give it to anyone."), Modifier.padding(vertical = 10.dp), size = 14f)
}

/** Everything back from the key of the old phone. [ask]: first says what goes from this phone. */
@Composable
internal fun OldKey(ask: Boolean, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var typed by remember { mutableStateOf("") }
    var wrong by remember { mutableStateOf<String?>(null) }
    var busy by remember { mutableStateOf(false) }
    var asking by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { Restore.fromPasswordManager(ctx)?.let { if (typed.isBlank()) typed = RecoveryKey.pretty(it) } }
    fun go() {
        val key = RecoveryKey.parse(typed) ?: return
        busy = true; wrong = null
        scope.launch {
            when (Restore.run(ctx, key)) {
                Restore.Outcome.DONE -> Backup.restart(ctx)
                Restore.Outcome.NOT_FOUND -> { busy = false; wrong = tr("No wishlists are saved with this key. Check it and try again.") }
                Restore.Outcome.OFFLINE -> { busy = false; wrong = tr("You’re offline. Connect to the internet and try again.") }
            }
        }
    }
    Sheet({ if (!busy) onClose() }, tr("Get your wishlists back")) {
        Small(tr("Fill in the recovery key from your old phone."), size = 15.5f)
        Field(tr("Recovery key"), typed, { typed = it.take(200); wrong = null }, Modifier.padding(top = 14.dp, bottom = 16.dp), error = wrong, caps = KeyboardCapitalization.Characters)
        BigButton(tr("Get my wishlists back"), busy = busy) {
            wrong = when { typed.isBlank() -> tr("Fill in your recovery key"); RecoveryKey.parse(typed) == null -> tr("This key isn’t complete. It has 32 letters and numbers."); else -> null }
            if (wrong == null) { if (ask && Restore.hasSomething(ctx)) asking = true else go() }
        }
    }
    if (asking) {
        val n = remember { Restore.listsHere(ctx) }
        Ask(
            if (n == 1) tr("Replace the wishlist on this phone?") else tr("Replace the %d wishlists on this phone?", n),
            if (n == 1) tr("It’s deleted, and the wishlists from your old phone take its place. You can’t undo this.") else tr("They’re deleted, and the wishlists from your old phone take their place. You can’t undo this."),
            tr("Replace"), onNo = { asking = false }
        ) { asking = false; go() }
    }
}

/** A file with everything, for when the key is lost. */
@Composable
internal fun BackupFile(a: AppState, snack: SnackbarHostState, onClose: () -> Unit) {
    val ctx = LocalContext.current
    fun say(t: String) { a.scope.launch { snack.showToast(t) } }
    val save = rememberSaveBackup { ok -> onClose(); say(if (ok) tr("Backup file saved") else tr("The backup file couldn’t be saved. Try again.")) }
    val open = rememberOpenBackup { say(it) }
    Sheet(onClose, tr("Backup file")) {
        Small(tr("A file with all your wishlists, for if you lose your recovery key. Anyone with this file can open your wishlists, so keep it somewhere safe, like Google Drive."), Modifier.padding(bottom = 16.dp), size = 15.5f)
        BigButton(tr("Save a backup file")) { save() }
        PlainButton(tr("Open a backup file")) { open() }
    }
}

/** Asks where to save the backup file and saves it there; [done] says whether that worked. */
@Composable
internal fun rememberSaveBackup(done: (Boolean) -> Unit): () -> Unit {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val said by rememberUpdatedState(done)
    val l = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/zip")) { u ->
        if (u != null) scope.launch { said(try { Backup.export(ctx, u); true } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; false }) }
    }
    return { try { l.launch(Backup.fileName()) } catch (e: android.content.ActivityNotFoundException) { said(false) } }
}

/** Chooses a backup file, asks first, then puts everything in it on this phone. */
@Composable
internal fun rememberOpenBackup(say: (String) -> Unit): () -> Unit {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var got by remember { mutableStateOf<android.net.Uri?>(null) }
    val l = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { got = it }
    got?.let { u ->
        Ask(tr("Replace everything on this phone?"), tr("Everything on this phone is deleted, and what’s in the backup file takes its place. You can’t undo this."), tr("Replace"), onNo = { got = null }) {
            got = null
            scope.launch { try { Backup.import(ctx, u); Backup.restart(ctx) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; say(tr("This isn’t a backup file from Wishlist.")) } }
        }
    }
    return { try { l.launch(arrayOf("application/zip", "application/octet-stream", "*/*")) } catch (e: android.content.ActivityNotFoundException) { say(tr("This phone has no app to choose a file with.")) } }
}
