package com.wishlist.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wishlist.app.*
import androidx.navigation.compose.currentBackStackEntryAsState

import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.launch

/**
 * The sheets and questions that can come up over any page: what opens them is in [AppState]. Parts that keep their
 * own screen for now are called from com.wishlist.app.
 */
@Composable
internal fun Popups(a: AppState, snack: SnackbarHostState, go: (Deep) -> Unit) {
    val ctx = LocalContext.current
    AddingAndMaking(a, snack, go)
    Joining(a, snack)
    Starting(a, snack)
    UndoMessages(snack)
    MoveOrCopy()
    AddToMineSheet()
    sharing?.let { w -> ShareWishSheet(w, snack) { sharing = null } }
    ReceivedFlow.asking?.let { (w, _) -> key(w.id) { PaidSheet(listOf(w), onClose = { ReceivedFlow.cancel() }) { p -> ReceivedFlow.cancel(); gotThem(ctx, listOf(w), p) } } }
    DeleteFlow.asking?.let { q ->
        Ask(if (q.wishes.size == 1) tr("Delete this wish?") else tr("Delete %s?", wishesLabel(q.wishes.size)), tr("It goes for everyone on this wishlist."), tr("Delete"), wish = q.wishes.singleOrNull(), onNo = { DeleteFlow.cancel() }) { DeleteFlow.confirm(ctx) }
    }
    PrivateHost(snack)
    ChatAbout(snack, go)
    a.shareCard?.let { id -> key(id) { ShareListSheet(id, null, snack, onClose = { a.shareCard = null }) } }
    if (a.inviteDlg) Shared.current.let { l -> if (l == null) LaunchedEffect(Unit) { a.inviteDlg = false } else ShareListSheet(null, l, snack, a.inviteMade) { a.inviteDlg = false; a.inviteMade = false } }
    if (a.listSettings) ListSettings(a, snack) { a.listSettings = false }
    a.receivedAsk?.let { LaunchedEffect(it) { a.receivedAsk = null; a.openMine(it) } }
    Shared.askCount?.let { w ->
        val code = Shared.active.orEmpty()
        HowMany(w, ResCounts.free(code, w), ResCounts.of(code, w.id)?.my ?: 1, onClose = { a.reserveCount(w, null) }) { n -> a.reserveCount(w, n) }
    }
    a.history?.let { id ->
        val w = remember(id, Repo.mineVersion, Repo.myWishes) { Repo.allMine(ctx).flatMap { it.wishes }.firstOrNull { it.id == id } }
        if (w != null) PricePage(w) { a.history = null } else LaunchedEffect(id) { a.history = null }
    }
}

/** Add a wish, and making a wishlist, a group or a gift exchange. */
@Composable
private fun AddingAndMaking(a: AppState, snack: SnackbarHostState, go: (Deep) -> Unit) {
    val ctx = LocalContext.current
    if (a.plusMenu || a.adding) AddWish(a, snack)
    a.importing?.let { start -> key(start) { ImportPage(start, snack, onOpen = { a.openMine(it) }, onClose = { a.importing = null }) } }
    a.shots?.let { d ->
        key(d) {
            Shots(d, snack) { msg, route ->
                a.shots = null
                if (msg != null) a.scope.launch {
                    val r = snack.showToast(msg, if (route != null) tr("Open wishlist") else null)
                    if (r == androidx.compose.material3.SnackbarResult.ActionPerformed && route != null && a.openList(route)) { a.closeAll(); a.nav.openTab(Route.list(route)) }
                }
            }
        }
    }
    LaunchedEffect(Unit) { ImportFill.start(ctx) }
    when (a.plusNew) {
        "mine", "collab" -> NewWishlist(a, together = a.plusNew == "collab") { a.plusNew = null }
        "group" -> NewGroup(a, snack) { a.plusNew = null }
    }
    if (a.newExchange) NewExchange(a, snack) { a.newExchange = false }
}

/** Invitations that were opened. Joining asks for your name first when there is none. */
@Composable
private fun Joining(a: AppState, snack: SnackbarHostState) {
    val ctx = LocalContext.current
    val wait = (a.joinDlg != null || a.joinGroupLink != null || a.joinGroupId != null || a.joinExchangeLink != null || a.joinExchangeId != null) && !NameGate.hasName()
    LaunchedEffect(wait, a.welcome) { if (wait && !a.welcome) NameGate.ensure {} }
    a.giftInvite?.let { code -> key(code) { JoinFromFriend(code, onJoined = { c -> a.giftInvite = null; Notifications.markRead(ctx, "gl_invite", "i:$c", 0L); a.openGroup(c) }, onClose = { a.giftInvite = null }) } }
    a.takeover?.let { me -> BringFromBrowser(me, snack, onDone = { id -> a.takeover = null; if (id != null) a.openMine(id) }, onClose = { a.takeover = null }) }
    if (wait) return
    a.joinDlg?.let { link -> JoinShared(key = link, onJoined = { code -> a.joinDlg = null; a.openGroup(code) }, onClose = { a.joinDlg = null }) }
    if (a.joinExchangeLink != null || a.joinExchangeId != null) key(a.joinExchangeLink, a.joinExchangeId) {
        val shut = { a.joinExchangeLink = null; a.joinExchangeId = null }
        JoinExchange(a, a.joinExchangeLink, a.joinExchangeId, snack, shut)
    }
    if (a.joinGroupLink != null || a.joinGroupId != null) key(a.joinGroupLink, a.joinGroupId) {
        val shut = { a.joinGroupLink = null; a.joinGroupId = null }
        JoinGroup(a, a.joinGroupLink, a.joinGroupId, snack, shut)
    }
}

/** The first start, questions once, and what goes over everything else. */
@Composable
private fun Starting(a: AppState, snack: SnackbarHostState) {
    val ctx = LocalContext.current
    // A friend's link opens their wishlist first; only your name is asked when you come back from it.
    val at = a.nav.currentBackStackEntryAsState().value?.destination?.route
    var visited by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    if (at == Route.FRIEND) LaunchedEffect(Unit) { visited = true }
    if (a.welcome && at != Route.FRIEND) key(visited) { FirstTime(visited) { a.welcome = false } }
    PhoneQuestions(a)
    ServerNotice.text?.let { msg -> LaunchedEffect(msg) { ServerNotice.text = null; snack.showToast(msg) } }
    LaunchedEffect(Unit) { AppInfo.load(ctx); AppInfo.refresh(ctx) }
    NameWhenNeeded()
    val prefs = remember { ctx.getSharedPreferences("wishlist", android.content.Context.MODE_PRIVATE) }
    var newKey by remember { mutableStateOf(prefs.getBoolean("rk_new", false)) }
    if (newKey && !a.welcome) NewKey { prefs.edit().remove("rk_new").apply(); newKey = false }
    if (ListStore.stale) GetListsBack()
    if (AppInfo.tooOld(AppInfo.installed(ctx), AppInfo.info)) TooOld()
    if (Moved.away) MovedAway()
}

/** Notifications first (Android 13 and newer), then running in the background; once each, after the first start. */