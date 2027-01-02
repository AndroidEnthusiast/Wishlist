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

import com.wishlist.app.AppInfo
import com.wishlist.app.Backup
import com.wishlist.app.ListStore
import com.wishlist.app.Moved
import com.wishlist.app.Rescue

/* What stands before everything else: an app that is too old, a phone you moved away from, lists that couldn't be opened, and your new key. */

/** A page with one message and its buttons; the phone's Back leaves the app. */
@Composable
private fun Stop(icon: Glyph, title: String, text: String, buttons: @Composable ColumnScope.() -> Unit) {
    val ctx = LocalContext.current
    PageOver({ com.wishlist.app.RecoveryKey.activityOf(ctx)?.moveTaskToBack(true) }) {
        Box(Modifier.fillMaxSize().windowInsetsPadding(WindowInsets.systemBars), contentAlignment = Alignment.Center) {
            Column(Modifier.verticalScroll(rememberScrollState()).padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                RoundIcon(icon, 76.dp)
                Title(title, Modifier.padding(top = 18.dp), size = 26f, align = TextAlign.Center)
                Small(text, Modifier.padding(top = 8.dp, bottom = 24.dp).widthIn(max = 330.dp), size = 16.5f, align = TextAlign.Center)
                buttons()
            }
        }
    }
}

@Composable
internal fun TooOld() {
    val ctx = LocalContext.current
    val said = AppInfo.info?.notice.orEmpty()
    Stop(Icons.update, tr("Update Wishlist to continue"), tr("This version is too old to work. Your wishes stay when you install the new one.") + if (said.isBlank()) "" else "\n\n" + said) {
        BigButton(tr("Update the app")) { AppInfo.download(ctx) }
    }
}

@Composable
internal fun MovedAway() {
    val ctx = LocalContext.current
    Stop(Icons.key, tr("Your wishlists are on your other phone"), tr("You used your recovery key there, so your wishlists, friends and chats moved to that phone.")) {
        BigButton(tr("Use this phone with new wishlists")) { Moved.startFresh(ctx) }
    }
}

/** Your lists couldn't be read: nothing is sent or deleted until they are back. */
@Composable
internal fun GetListsBack() {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    var wrong by remember { mutableStateOf<String?>(null) }
    val file = rememberOpenBackup { wrong = it }
    Stop(Icons.warn, tr("Your wishlists couldn’t be opened"), tr("Nothing is deleted. Get back every wishlist you shared. Private wishes you added lately may be missing.")) {
        wrong?.let { Wrong(it, Modifier.padding(bottom = 12.dp)) }
        BigButton(tr("Get my wishlists back"), busy = busy, enabled = Config.enabled) {
            busy = true; wrong = null
            scope.launch {
                try { if (Rescue.run(ctx)) Backup.restart(ctx) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; wrong = tr("Couldn’t reach the server. Check your connection and try again.") }
                busy = false
            }
        }
        if (!ListStore.live && !busy) PlainButton(tr("Open the app again")) { Backup.restart(ctx) }
        if (!busy) PlainButton(tr("Open a backup file")) { file() }
    }
}

/** After "Get my wishlists back": the key is a new one, so it has to be saved again. */
@Composable
internal fun NewKey(onClose: () -> Unit) {
    val snack = LocalAppSnack.current
    val app = LocalApp.current
    Sheet(onClose, tr("Your wishlists are back")) { st ->
        Small(tr("Your recovery key is a new one now. Save it: the old key doesn’t work any more."), size = 15.5f)
        KeyAndSave { t -> app.scope.launch { snack?.showToast(t) } }
        PlainButton(tr("Close")) { st.close() }
    }
}
