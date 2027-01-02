package com.wishlist.app.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.wishlist.app.Asks
import com.wishlist.app.News
import com.wishlist.app.Wish
import com.wishlist.app.notYet
import com.wishlist.app.tr
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/* The two questions about a gift someone else reserved (Asks.kt), with the gift's own photo. */

/** You tapped "Reserved" on someone else's reservation: ask if it is still being bought. [onSaid] gets the answer's words. */
@Composable
fun AskBuying(code: String, w: Wish, onClose: () -> Unit, onSaid: (String) -> Unit) {
    val ctx = LocalContext.current
    // The app's own scope: the question closes at once, the asking goes on.
    val scope = LocalApp.current.scope
    var gone by remember(w.id) { mutableStateOf(false) }
    if (gone) return
    Ask(
        tr("Someone reserved this"),
        tr("Want to buy it too? Ask if it’s still being bought. They have 2 days to answer. Without an answer, you can reserve it."),
        tr("Ask if it’s still being bought"), danger = false, wish = w, onNo = onClose
    ) {
        gone = true; onClose()
        scope.launch {
            val r = try { Asks.ask(ctx, code, w.id) } catch (e: Exception) {
                if (e is CancellationException) throw e
                if (e.message.orEmpty().contains("wl_ask")) "missing" else "offline"
            }
            onSaid(if (r == "missing") notYet() else Asks.said(r))
            // The answer comes as a notification; anything new is fetched now so it doesn't wait.
            if (r == "ok") try { News.poll(ctx) } catch (e: Exception) { if (e is CancellationException) throw e }
        }
    }
}

/** "It's free again" was tapped in a notification: the wishlist opens on that wish and asks. */
@Composable
fun ReserveNow(w: Wish, onReserve: () -> Unit, onClose: () -> Unit) = Ask(
    tr("Reserve it now?"), tr("It’s free again. Reserve it before someone else does."), tr("Reserve"),
    no = tr("Not now"), danger = false, wish = w, onNo = onClose
) { onClose(); onReserve() }
