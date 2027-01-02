package com.wishlist.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wishlist.app.Asks
import com.wishlist.app.LocalAppSnack
import com.wishlist.app.Reactions
import com.wishlist.app.ResCount
import com.wishlist.app.ResCounts
import com.wishlist.app.Wish
import com.wishlist.app.reserveState
import com.wishlist.app.showToast
import com.wishlist.app.tr
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/* Reserving (owner, 2 January 2027): one tap reserves, with Undo; "Reserved by you" opens a small menu. */

/** The words on a button for a wish that is free ("reserve"), yours ("mine") or someone else's ("taken"). */
internal fun reserveWords(w: Wish, c: ResCount?, state: String, bought: Boolean): String = when (state) {
    "mine" -> if (bought) tr("Bought") else if (w.qty > 1 && c != null && c.my > 0) tr("%d by you", c.my) else tr("Reserved by you")
    "taken" -> tr("Reserved")
    else -> tr("Reserve")
}

private val after = CoroutineScope(Dispatchers.Main)

/**
 * Everything reserving does: [state] and [text] for the button, [tap] for its tap; the menu, "How many?" and the messages
 * are drawn by [Extras]. [who]: whose surprise it is ("Noor"), for the message.
 */
internal class ReserveAct(
    val state: String?, val text: String, val bought: Boolean, val fold: FoldState, private val onTap: () -> Unit, val Extras: @Composable () -> Unit
) { fun tap() = onTap() }

@Composable
internal fun rememberReserve(w: Wish, code: String, r: Boolean?, who: String?, onReserve: (Boolean) -> Unit, onCount: ((Int) -> Unit)? = null, onAsk: () -> Unit): ReserveAct {
    val ctx = LocalContext.current
    val snack = LocalAppSnack.current
    val c = ResCounts.of(code, w.id)
    val state = reserveState(w, c, r)
    val fold = rememberFold()
    var version by remember { mutableIntStateOf(0) }
    val bought = remember(version, r, w.id) { w.id in Asks.bought(ctx, code) }
    fun say(text: String, undo: (() -> Unit)?) {
        after.launch {
            snack ?: return@launch
            snack.currentSnackbarData?.dismiss()
            if (snack.showToast(text, if (undo != null) tr("Undo") else null) == androidx.compose.material3.SnackbarResult.ActionPerformed) undo?.invoke()
        }
    }
    val tap = {
        when (state) {
            "reserve" -> { onReserve(true); if (w.qty < 2) say(if (who.isNullOrBlank()) tr("Reserved") else tr("Reserved. %s won’t see it", who)) { onReserve(false) } }
            "mine" -> fold.toggle()
            "taken" -> onAsk()
        }
        Unit
    }
    return ReserveAct(state, reserveWords(w, c, state.orEmpty(), bought), bought, fold, tap) {
        Fold(fold, listOfNotNull(
            if (bought) Choice(tr("Not bought yet"), Icons.cart) { Asks.clearBought(ctx, code, w.id); version++ }
            else Choice(tr("I bought it"), Icons.cart) { Asks.setBought(ctx, code, w.id); version++; say(tr("Marked as bought")) { Asks.clearBought(ctx, code, w.id); version++ } },
            if (w.qty > 1) Choice(tr("Change how many"), Icons.edit) { onReserve(true) } else null,
            Choice(tr("Unreserve"), Icons.minus, line = true) {
                val n = c?.my ?: 1
                onReserve(false)
                say(tr("Not reserved any more")) { if (w.qty > 1 && onCount != null) onCount(n) else onReserve(true) }
            }
        ))
    }
}

/** A wish on a wishlist where you reserve. */
@Composable
internal fun ReserveCell(w: Wish, i: Int, code: String, r: Boolean?, press: Modifier, who: String? = null, onReserve: (Boolean) -> Unit, onCount: ((Int) -> Unit)? = null, onAsk: () -> Unit, fresh: Boolean = false, more: String? = null) {
    val act = rememberReserve(w, code, r, who, onReserve, onCount, onAsk)
    WishCell(w, i, press = press, faded = act.state == "taken" || w.got, badge = Reactions.of(code, w.id).map { it.emoji }.distinct().take(3).joinToString("").ifEmpty { null }, fresh = fresh, more = more) {
        if (act.state != null) WallButton(act.text, act.state == "mine", act.state == "taken", Modifier.foldsFrom(act.fold), down = act.state == "taken") { act.tap() }
        else if (w.got) Small(tr("Already has this"), Modifier.padding(top = 8.dp, start = 2.dp))
    }
    act.Extras()
}

/** "How many will you buy?" */
@Composable
internal fun HowMany(w: Wish, max: Int, now: Int, onClose: () -> Unit, onPick: (Int) -> Unit) {
    var n by remember { mutableIntStateOf(now.coerceIn(1, maxOf(1, max))) }
    Sheet(onClose, tr("How many will you buy?"), pinned = { st -> BigButton(if (n == 1) tr("Reserve 1") else tr("Reserve %d", n), enabled = max > 0) { onPick(n); st.close() } }) {
        WishLine(w)
        if (max <= 0) { Small(tr("They’re all reserved already."), Modifier.padding(top = 12.dp), size = 15f); return@Sheet }
        FlowRow(Modifier.padding(vertical = 14.dp), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..max).forEach { x -> Pill(x.toString(), on = x == n) { n = x } }
        }
    }
}
