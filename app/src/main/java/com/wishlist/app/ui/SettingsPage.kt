package com.wishlist.app.ui

import androidx.compose.ui.graphics.Color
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

import com.wishlist.app.Alerts
import com.wishlist.app.AppInfo
import com.wishlist.app.Background
import com.wishlist.app.CurrencyChoice
import com.wishlist.app.LicencesDialog
import com.wishlist.app.ListVisibility
import com.wishlist.app.Safety
import com.wishlist.app.ServerCallsRow
import com.wishlist.app.SettingsModel
import com.wishlist.app.Show
import com.wishlist.app.appVersion
import com.wishlist.app.countryCurrency
import com.wishlist.app.currencySymbol
import com.wishlist.app.openPrivacy
import com.wishlist.app.rememberSettings
import com.wishlist.app.shareApk
import com.wishlist.app.styleFor
import com.wishlist.app.Who
import com.wishlist.app.accentFor
import androidx.activity.compose.BackHandler
import androidx.compose.ui.graphics.Brush
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.LifecycleEventObserver

/* App settings (owner, 2 January 2027): most of it on one page; notifications on a page of their own. */

@Composable
internal fun SettingsPages(a: AppState, snack: SnackbarHostState, onBack: () -> Unit) {
    var notes by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    val places = com.wishlist.app.LocalPlaces.current
    LaunchedEffect(places.settingsPage) { if (places.settingsPage != null) { notes = places.settingsPage == "notes"; places.settingsPage = null } }
    if (!notes) SettingsMain(a, snack, onBack) { notes = true }
    else { BackHandler { notes = false }; NotificationSettings { notes = false } }
}

@Composable
private fun Frame(title: String, onBack: () -> Unit, content: @Composable ColumnScope.() -> Unit) = Column(Modifier.fillMaxSize()) {
    Bar(onBack)
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = 20.dp).padding(bottom = 60.dp)) { Title(title, size = 30f); content() }
}

/** [read] again each time you come back to the app (after Android's own settings). */
@Composable
internal fun <T> onReturn(read: () -> T): T {
    var v by remember { mutableStateOf(read()) }
    val life = LocalLifecycleOwner.current
    DisposableEffect(life) {
        val o = LifecycleEventObserver { _, e -> if (e == Lifecycle.Event.ON_RESUME) v = read() }
        life.lifecycle.addObserver(o); onDispose { life.lifecycle.removeObserver(o) }
    }
    return v
}

@Composable
private fun SettingsMain(a: AppState, snack: SnackbarHostState, onBack: () -> Unit, onNotes: () -> Unit) {
    val ctx = LocalContext.current
    val m = rememberSettings()
    var open by remember { mutableStateOf("") }
    fun say(t: String) { a.scope.launch { snack.showToast(t) } }
    ListVisibility.loadDefault(ctx)
    LaunchedEffect(Unit) { Safety.loadBlocked(ctx) }
    val off = onReturn { Alerts.blockedImportant(ctx).isNotEmpty() }
    val awake = onReturn { Background.allowed(ctx) }
    Frame(tr("App settings"), onBack) {
        NotesOff()
        if (!awake) Note(Modifier.padding(top = 14.dp), i = 1) {
            Name(tr("Prices aren’t checked while your phone sleeps"), size = 17f)
            Small(tr("Allow it, and you hear sooner when a wish gets cheaper."), Modifier.padding(top = 4.dp, bottom = 14.dp), size = 15f)
            Pill(tr("Allow"), over = true) { Background.request(ctx) }
        }
        Head(tr("Light, dark and colour"))
        Looks()
        Box(Modifier.height(16.dp))
        ValueLine(tr("Notifications"), if (off) tr("Off on this phone") else notesWords(NOTES.count { noteOn(it.key) })) { onNotes() }
        if (Config.enabled) ValueLine(tr("Who can see new wishlists"), whoWords(ListVisibility.newDefault)) { open = "who" }
        ValueLine(tr("Currency for new wishes"), CurrencyChoice.chosen.ifEmpty { countryCurrency() }.let { currencyWords(it) }) { open = "cur" }
        if (Safety.blocked.isNotEmpty()) ValueLine(tr("Blocked people"), "${Safety.blocked.size}") { open = "blk" }
        Head(tr("About this app"))
        val i = AppInfo.info
        if (i != null && i.latest > AppInfo.installed(ctx)) ValueLine(tr("Update the app"), i.name, strong = true) { if (!AppInfo.download(ctx)) say(tr("Couldn’t open the download. Check your connection.")) }
        ValueLine(tr("Share this app")) { a.scope.launch { try { shareApk(ctx) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; snack.showToast(tr("Couldn’t share the app. Try again.")) } } }
        ValueLine(tr("Privacy")) { openPrivacy(ctx) }
        ValueLine(tr("Licences")) { open = "lic" }
        ValueLine(tr("Delete my profile"), danger = true) { open = "del" }
        // Held: the calls to the server, for finding a problem.
        Small(tr("Version %s", appVersion(ctx)), Modifier.padding(top = 18.dp).tap(label = null, onHold = { open = "calls" }) { }.padding(vertical = 8.dp), size = 14f)
    }
    val close = { open = "" }
    when (open) {
        "who" -> Sheet(close, tr("Who can see new wishlists")) { st ->
            val all = listOf(Who.ME, Who.FRIENDS, Who.LINK)
            Answers(all.map { whoWords(it) }, all.indexOf(ListVisibility.newDefault)) { ListVisibility.setNewDefault(ctx, all[it]); st.close() }
        }
        "cur" -> Sheet(close, tr("Currency for new wishes")) { st ->
            val now = CurrencyChoice.chosen
            RowItem(tr("The currency of your country"), sub = currencyWords(countryCurrency()), end = { Ticked(now.isEmpty()) }, modifier = Modifier.semanticsSelected(now.isEmpty())) { m.setCurrency(""); st.close() }
            CurrencyChoice.all.forEachIndexed { n, c -> RowItem(currencyWords(c), i = n + 1, end = { Ticked(c == now) }, modifier = Modifier.semanticsSelected(c == now)) { m.setCurrency(c); st.close() } }
        }
        "blk" -> Blocked(a, snack, close)
        "lic" -> LicencesDialog(close)
        "del" -> DeleteProfile(close)
        "calls" -> Sheet(close, tr("Server calls")) { ServerCallsRow() }
    }
}

/** "€ EUR" is a symbol and a code; people read "€ Euro". */
internal fun currencyWords(c: String): String {
    val name = try { java.util.Currency.getInstance(c).getDisplayName(java.util.Locale.UK) } catch (e: IllegalArgumentException) { c }
    return currencySymbol(c).trim().let { if (it == c) "$c $name" else "$it $name" }
}

@Composable
private fun Looks() {
    val ctx = LocalContext.current
    val k = ink
    val style = styleFor(Repo.design).key
    val accent = accentFor(Repo.palette).key
    val modes = listOf("system", "light", "dark", "black")
    val mode = when (Repo.theme) { "amoled" -> "black"; in modes -> Repo.theme; else -> "dark" }
    Segments(listOf(tr("Same as phone"), tr("Light"), tr("Dark"), tr("Black")), modes.indexOf(mode), Modifier.padding(top = 2.dp)) { Repo.setLook(ctx, style, modes[it], accent) }
    Row(Modifier.fillMaxWidth().padding(top = 18.dp), horizontalArrangement = Arrangement.SpaceBetween) {
        listOf("blue" to tr("Blue"), "indigo" to tr("Purple"), "teal" to tr("Teal"), "berry" to tr("Pink"), "green" to tr("Green"), "" to tr("Gen Z chaos")).forEach { (key, name) ->
            val on = if (key.isEmpty()) style == "chaos" else style != "chaos" && key == accent
            Column(
                Modifier.weight(1f).tap(role = androidx.compose.ui.semantics.Role.RadioButton) { if (key.isEmpty()) Repo.setLook(ctx, "chaos", mode, accent) else Repo.setLook(ctx, "quiet", mode, key) }.semanticsSelected(on).padding(vertical = 4.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val fill = if (key.isEmpty()) Brush.sweepGradient(0f to Loud.hot, .25f to Loud.hot, .25f to Loud.sun, .5f to Loud.sun, .5f to Loud.lime, .75f to Loud.lime, .75f to Loud.sky, 1f to Loud.sky) else androidx.compose.ui.graphics.SolidColor(shadeOf(key, k.dark))
                Box(Modifier.size(46.dp).clip(CircleShape).background(fill).insideLine(if (k.chaos) 3.dp else 0.dp, k.ink, CircleShape), contentAlignment = Alignment.Center) {
                    if (on) Pic(Icons.check, size = 24.dp, tint = if (key.isEmpty() || k.dark) Loud.ink else Color.White)
                }
                Words(name, Modifier.padding(top = 6.dp), size = 13f, weight = if (on) W6 else W4, color = if (on) k.ink else k.muted, align = TextAlign.Center, max = 2)
            }
        }
    }
}

/** A notification you can switch off: its name, and whether it is about other people or prices. */
internal class NoteKind(val key: String, val people: Boolean, val name: String, val about: String? = null)
internal val NOTES: List<NoteKind> get() = listOf(
    NoteKind("nt_req", true, tr("Friend requests")), NoteKind("nt_msg", true, tr("New messages")), NoteKind("nt_react", true, tr("Reactions to your wishes"), tr("Once a day, in the evening")),
    NoteKind("drops", false, tr("A wish gets cheaper")), NoteKind("nt_stock", false, tr("A wish is back in stock")), NoteKind("nt_giver", false, tr("A gift you reserved gets cheaper"))
)
internal fun noteOn(key: String): Boolean = if (key == "drops") Repo.notifyDrops else Show[key]
internal fun setNote(m: SettingsModel, key: String, on: Boolean) = if (key == "drops") m.setPriceDrops(on) else m.setShown(key, on)
internal fun notesWords(on: Int): String = when (on) { 0 -> tr("All off"); NOTES.size -> tr("All on"); else -> tr("%d of %d on", on, NOTES.size) }

@Composable
private fun NotificationSettings(onBack: () -> Unit) {
    val m = rememberSettings()
    Frame(tr("Notifications"), onBack) {
        Small(tr("Choose when you get a notification."), Modifier.padding(top = 4.dp), size = 16f)
        NotesOff()
        for (people in listOf(true, false)) {
            Head(if (people) tr("From other people") else tr("Prices"))
            NOTES.filter { it.people == people }.forEach { n -> SwitchLine(n.name, noteOn(n.key), note = n.about) { setNote(m, n.key, it) } }
        }
        Small(tr("You always get invitations, and changes to gifts you reserved."), Modifier.padding(top = 18.dp), size = 14f)
    }
}

/** Android itself holds the notifications back: what that means, and the way to its settings. */
@Composable
private fun NotesOff() {
    val ctx = LocalContext.current
    val all = onReturn { androidx.core.app.NotificationManagerCompat.from(ctx).areNotificationsEnabled() }
    val some = onReturn { Alerts.blockedImportant(ctx) }
    if (some.isEmpty()) return
    Note(Modifier.padding(top = 14.dp), tint = true) {
        Name(if (!all) tr("Notifications are off on this phone") else tr("Some notifications are off on this phone"), size = 17f)
        Small(if (!all) tr("You won’t hear when a wish gets cheaper or a friend sends you a message.") else some.joinToString("\n"), Modifier.padding(top = 4.dp, bottom = 14.dp), size = 15f, color = ink.ink)
        Pill(tr("Open phone settings"), strong = true) { Alerts.openSettings(ctx) }
    }
}

@Composable
private fun Blocked(a: AppState, snack: SnackbarHostState, onClose: () -> Unit) {
    val ctx = LocalContext.current
    Sheet(onClose, tr("Blocked people")) { st ->
        Small(tr("They can’t send you messages or friend requests."), Modifier.padding(bottom = 8.dp), size = 15.5f)
        Safety.blocked.forEachIndexed { i, b ->
            val name = b.name.ifBlank { tr("Someone") }
            RowItem(name, i = i, minHeight = 60.dp, lead = { Face(null, name, 42.dp) }, end = {
                Pill(tr("Unblock")) {
                    val last = Safety.blocked.size == 1
                    a.scope.launch {
                        val ok = try { Safety.unblock(ctx, b.id); true } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; false }
                        if (ok && last) st.close()
                        snack.showToast(if (ok) tr("%s is unblocked", name) else tr("Couldn’t do that. Check your connection."))
                    }
                }
            }, onTap = null)
        }
    }
}
