package com.wishlist.app.ui

import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wishlist.app.*

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import androidx.compose.material3.SnackbarHostState
import kotlinx.coroutines.launch

/** Puts [text] on the clipboard; Android 13 and newer say so themselves. */
internal suspend fun copyLink(c: Context, text: String, snack: SnackbarHostState, said: String = tr("Link copied")) {
    (c.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager).setPrimaryClip(ClipData.newPlainText(tr("Link"), text))
    if (Build.VERSION.SDK_INT < 33) snack.showToast(said)
}

/** "Share this wish": a friend at once (in your chat), a link, or another app. */
@Composable
internal fun ShareWishSheet(w: Wish, snack: SnackbarHostState, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val app = LocalApp.current
    val friends = friendsByRecent(Friends.state?.friends.orEmpty(), Chat.conversations).take(8)
    val mine = Shared.active == null && Repo.wishes.any { it.id == w.id } && !w.priv
    val scope = app.scope
    Sheet(onClose, tr("Share this wish")) { st ->
        WishLine(w)
        if (friends.isNotEmpty()) FacesToTap(friends, null, Modifier.padding(top = 12.dp)) { p ->
            st.close()
            val code = if (mine) Repo.mine(ctx, Repo.openMine).code else null
            val card = ChatContent(true, "wish", "", w.label, w.price, w.currency, if (ImageStore.isLocal(w.image)) "" else w.image, w.url, code = code.orEmpty(), wishId = if (code.isNullOrEmpty()) 0L else w.id)
            val item = ChatOutbox.add(ctx, p.id, card)
            scope.launch {
                val sent = ChatOutbox.sendOne(ctx, item) != null
                val name = p.name.ifBlank { tr("your friend") }
                snack.showToast(if (sent) tr("Sent to %s", name) else tr("%s gets it when you’re connected", name))
            }
        } else Gap(14.dp)
        val link = w.url.isNotBlank()
        Two(Modifier.padding(top = 8.dp),
            a = { m -> if (link) BigButton(tr("Copy link"), m, Icons.link, soft = true) { st.close(); scope.launch { copyLink(ctx, w.url, snack) } } else BigButton(tr("Other apps"), m, Icons.share, soft = true) { st.close(); shareItem(ctx, w, !mine) } },
            b = { m -> if (link) BigButton(tr("Other apps"), m, Icons.share, soft = true) { st.close(); shareItem(ctx, w, !mine) } })
    }
}

/** Sends words or a link to another app (WhatsApp, Messages, mail). */
internal fun sendText(c: Context, text: String) {
    val i = android.content.Intent(android.content.Intent.ACTION_SEND).setType("text/plain").putExtra(android.content.Intent.EXTRA_TEXT, text)
    c.startActivity(android.content.Intent.createChooser(i, null).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
}
