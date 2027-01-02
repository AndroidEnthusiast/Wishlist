package com.wishlist.app

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * "Make private" / "Visible to friends" on a wish of My wishlist (the menus, or tapping the eye). The main screen
 * then shows "Wish is now private" / "Wish is now visible to friends" for 5 seconds, with Undo ([PrivateHost]).
 */
object PrivateFlow {
    /** The latest change that can still be undone: the wish and whether it became private. */
    var changed by mutableStateOf<Pair<Long, Boolean>?>(null)
        private set

    fun set(c: Context, w: Wish, on: Boolean) {
        if (w.priv == on) return
        Repo.setPrivate(c, w.id, on)
        changed = w.id to on
    }

    fun undo(c: Context) {
        val (id, on) = changed ?: return
        changed = null
        Repo.setPrivate(c, id, !on)
    }

    fun done() {
        changed = null
    }
}

/** The message with Undo after a wish was made private or visible. Placed once, in the main screen, like DeleteHost. */
@Composable
fun PrivateHost(snack: SnackbarHostState) {
    val ctx = LocalContext.current
    val ch = PrivateFlow.changed
    LaunchedEffect(ch) {
        if (ch == null) return@LaunchedEffect
        snack.currentSnackbarData?.dismiss()
        // Material only has 4 or 10 seconds: this one stays 5.
        val timer = launch { delay(5000); snack.currentSnackbarData?.dismiss() }
        val r = snack.showToast(
            message = if (ch.second) tr("Wish is now private") else tr("Wish is now visible to friends"),
            actionLabel = tr("Undo"),
            duration = SnackbarDuration.Indefinite
        )
        timer.cancel()
        if (r == SnackbarResult.ActionPerformed) PrivateFlow.undo(ctx) else if (PrivateFlow.changed === ch) PrivateFlow.done()
    }
}
