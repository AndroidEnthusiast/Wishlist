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

import com.wishlist.app.HeroEdit
import com.wishlist.app.openPrivacy
import com.wishlist.app.Welcome
import com.wishlist.app.RecoveryKey
import com.wishlist.app.Background
import com.wishlist.app.Targets
import androidx.compose.ui.text.input.KeyboardCapitalization

/*
 * The first time (owner, 2 January 2027): photos and "Get started", then only your name. The wishlist is made for you.
 * With a friend's link the wishlist opens first and your name comes after. Questions of the phone itself come later,
 * when there is a reason: a friend, or a price you wait for.
 */

/** [nameOnly]: a friend's wishlist was seen first, so only your name is left to ask. */
@Composable
internal fun FirstTime(nameOnly: Boolean, onDone: () -> Unit) {
    val ctx = LocalContext.current
    var naming by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(nameOnly) }
    var old by remember { mutableStateOf(false) }
    fun done() { Repo.renameMine(ctx, Repo.openMine, NameGate.defaultListName()); Welcome.done(ctx); onDone() }
    // The name was already asked while reserving something for the friend.
    if (nameOnly && NameGate.hasName()) { LaunchedEffect(Unit) { done() }; return }
    PageOver({ if (naming && !nameOnly) naming = false else RecoveryKey.activityOf(ctx)?.moveTaskToBack(true) }) {
        Column(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars).imePadding().verticalScroll(rememberScrollState())) {
            if (!naming) Hello({ naming = true }) { old = true }
            else {
                if (nameOnly) Box(Modifier.height(56.dp)) else Bar({ naming = false })
                YourName(tr("Continue"), Modifier.padding(horizontal = 24.dp)) { done() }
            }
        }
    }
    if (old) OldKey(ask = false) { old = false }
}

@Composable
private fun Hello(onStart: () -> Unit, onOld: () -> Unit) {
    val ctx = LocalContext.current
    val k = ink
    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 18.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        val pics = listOf(com.wishlist.app.R.drawable.hello_1, com.wishlist.app.R.drawable.hello_2, com.wishlist.app.R.drawable.hello_3, com.wishlist.app.R.drawable.hello_4)
        pics.chunked(2).forEachIndexed { r, two ->
            Row(Modifier.padding(bottom = 12.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                two.forEachIndexed { n, p ->
                    Box(Modifier.weight(1f).aspectRatio(if (r == n) .92f else 1.02f).crooked(k, r * 2 + n).block(k, round(26.dp, 16.dp), k.soft, 5.dp).clip(round(26.dp, 16.dp))) {
                        androidx.compose.foundation.Image(androidx.compose.ui.res.painterResource(p), null, Modifier.matchParentSize(), contentScale = androidx.compose.ui.layout.ContentScale.Crop)
                    }
                }
            }
        }
        Title(tr("Wishlist"), Modifier.padding(top = 16.dp), size = 34f, align = TextAlign.Center)
        Small(tr("Save things you’d love to have, so friends know what to give you."), Modifier.padding(top = 8.dp, bottom = 24.dp).widthIn(max = 320.dp), size = 17f, align = TextAlign.Center)
        BigButton(tr("Get started"), onTap = onStart)
        PlainButton(tr("I used this app before"), Modifier.padding(top = 6.dp), onTap = onOld)
        PlainButton(tr("Privacy"), color = k.muted) { openPrivacy(ctx) }
    }
}

/** Your photo and your name, kept with [button]. */
@Composable
internal fun YourName(button: String, modifier: Modifier = Modifier, about: String = tr("Friends see your name and photo."), onDone: () -> Unit) {
    val ctx = LocalContext.current
    val k = ink
    val app = LocalApp.current
    var name by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(Shared.lastName) }
    var wrong by remember { mutableStateOf<String?>(null) }
    var moving by remember { mutableStateOf<String?>(null) }
    val menu = rememberFold()
    val pick = rememberPhotoPick { if (it == null) wrong = tr("Couldn’t use that photo. Try another one.") else moving = it }
    fun keep() {
        if (name.isBlank()) { wrong = tr("Fill in your name, so friends know who you are"); return }
        Shared.setAppName(ctx, name.trim())
        // Online when it can; the next refresh sends it otherwise.
        app.scope.launch { try { Friends.nameChanged(ctx) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e } }
        onDone()
    }
    Column(modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
        Title(tr("What’s your name?"), size = 30f, align = TextAlign.Center)
        Small(about, Modifier.padding(top = 8.dp, bottom = 22.dp), size = 16f, align = TextAlign.Center)
        if (Friends.myPhoto.isEmpty() && name.isBlank()) Box(Modifier.size(104.dp).clip(CircleShape).background(k.tint), contentAlignment = Alignment.Center) { Pic(Icons.photo, size = 34.dp, tint = k.onTint) }
        else Face(Friends.myPhoto, name, 104.dp, me = true)
        Pill(if (Friends.myPhoto.isEmpty()) tr("Add a photo") else tr("Change photo"), Modifier.padding(vertical = 16.dp).foldsFrom(menu)) { menu.open = true }
        Field(tr("Your name"), name, { name = it.take(30); wrong = null }, error = wrong, caps = KeyboardCapitalization.Words, onDone = { keep() })
        BigButton(button, Modifier.padding(top = 18.dp, bottom = 24.dp)) { keep() }
    }
    Fold(menu, listOf(Choice(tr("Choose photo"), Icons.photo) { pick.choose() }, Choice(tr("Take photo"), Icons.camera) { pick.take() }))
    moving?.let { src ->
        PhotoEditor(src, PhotoFor.ME, onCancel = { moving = null; ImageStore.delete(ctx, src) }) { out ->
            moving = null
            app.scope.launch { try { Friends.setPhoto(ctx, out, HeroEdit()) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e } }
        }
    }
}

/** Your name, asked the moment it's needed (reserving, sharing, joining), and a name for "My wishlist" before it is shared. */
@Composable
internal fun NameWhenNeeded() {
    val ctx = LocalContext.current
    if (NameGate.asking) Sheet({ NameGate.stop() }) { st -> YourName(tr("Save"), about = tr("Friends see your name and photo, so they know who you are.")) { NameGate.named(); st.close() } }
    if (NameGate.renaming) Sheet({ NameGate.stopRename() }, tr("Name your wishlist")) { st ->
        var n by remember { mutableStateOf(NameGate.defaultListName()) }
        Small(tr("Friends see this name. “My wishlist” would look like their own."), Modifier.padding(bottom = 14.dp), size = 15.5f)
        Field(tr("Name of the wishlist"), n, { n = it.take(60) }, error = if (n.isBlank()) tr("Give it a name") else null)
        BigButton(tr("Save and share"), Modifier.padding(top = 18.dp), enabled = n.isNotBlank()) { Repo.renameMine(ctx, Repo.openMine, n.trim()); NameGate.renamed(); st.close() }
    }
}

/** True once there is something to be told about: a friend, something you share with others, or a price you wait for. */
internal fun worthTelling(friends: Int, shared: Int, targets: Int): Boolean = friends + shared + targets > 0

/** Android's question about notifications, once there is a reason; after it the one about checking prices while the phone sleeps. */
@Composable
internal fun PhoneQuestions(a: AppState) {
    val ctx = LocalContext.current
    val ask = androidx.activity.compose.rememberLauncherForActivityResult(androidx.activity.result.contract.ActivityResultContracts.RequestPermission()) { a.askBackground = true }
    LaunchedEffect(Unit) { Targets.load(ctx) }
    val due = !a.welcome && worthTelling(Friends.state?.friends.orEmpty().size, Shared.lists.size + com.wishlist.app.Groups.groups.size + com.wishlist.app.Exchanges.list.size, Targets.all.size)
    LaunchedEffect(due) {
        if (!due) return@LaunchedEffect
        val p = "android.permission.POST_NOTIFICATIONS"
        if (android.os.Build.VERSION.SDK_INT >= 33 && ctx.checkSelfPermission(p) != android.content.pm.PackageManager.PERMISSION_GRANTED) ask.launch(p) else a.askBackground = true
    }
    var show by remember { mutableStateOf(!Background.asked(ctx) && !Background.allowed(ctx)) }
    // Only with a price to watch.
    if (a.askBackground && show && Repo.myWishes.any { it.url.isNotBlank() && it.price != null }) Ask(
        tr("Check prices while your phone sleeps?"), tr("Then you hear sooner when a wish gets cheaper."), tr("Allow"), no = tr("Not now"), danger = false, onNo = { Background.markAsked(ctx); show = false }
    ) { Background.markAsked(ctx); show = false; Background.request(ctx) }
}
