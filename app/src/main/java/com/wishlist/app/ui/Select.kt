package com.wishlist.app.ui

import android.content.Context
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.wishlist.app.ReceivedFlow
import com.wishlist.app.Repo
import com.wishlist.app.Wish
import com.wishlist.app.currencySymbol
import com.wishlist.app.hasCopies
import com.wishlist.app.label
import com.wishlist.app.paidOnSave
import com.wishlist.app.paidStart
import com.wishlist.app.parsePaid
import com.wishlist.app.receive
import com.wishlist.app.receiveEverywhere
import com.wishlist.app.savedNow
import com.wishlist.app.tr

/** The bar on top while selecting: stop, how many, all or none. */
@Composable
internal fun SelectBar(n: Int, all: Boolean, onStop: () -> Unit, onAll: () -> Unit) =
    Row(Modifier.fillMaxWidth().padding(start = 6.dp, end = 12.dp, top = 4.dp, bottom = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconTap(Icons.close, tr("Stop selecting"), onTap = onStop)
        Name(when (n) { 0 -> tr("Tap the wishes you want"); 1 -> tr("1 selected"); else -> tr("%d selected", n) }, Modifier.weight(1f).padding(start = 4.dp), size = 17f)
        Words(if (all) tr("None") else tr("Select all"), Modifier.clip(RoundedCornerShape(22.dp)).tap(onTap = onAll).heightIn(min = 44.dp).padding(horizontal = 12.dp, vertical = 11.dp), size = 15.5f, weight = W6, color = if (ink.chaos) ink.ink else ink.accent)
    }

/** What to do with the selected wishes, in a bar at the bottom. */
@Composable
internal fun SelectActions(on: Boolean, own: Boolean, modifier: Modifier, onGot: () -> Unit, onMove: (copy: Boolean) -> Unit, onDelete: () -> Unit) {
    val k = ink
    val shape = RoundedCornerShape(if (k.chaos) 18.dp else 26.dp)
    Row(
        modifier.windowInsetsPadding(WindowInsets.navigationBars).padding(horizontal = 14.dp, vertical = 16.dp).fillMaxWidth().floats(k, shape).block(k, shape, k.raised, 5.dp).padding(6.dp),
        horizontalArrangement = Arrangement.SpaceEvenly
    ) {
        @Composable fun act(g: Glyph, t: String, danger: Boolean = false, go: () -> Unit) = Column(
            Modifier.weight(1f).alpha(if (on) 1f else 0.4f).clip(RoundedCornerShape(19.dp)).tap(enabled = on, onTap = go).heightIn(min = 62.dp).padding(vertical = 8.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val c = if (danger) k.danger else k.ink
            Pic(g, tint = c); Words(t, size = 12.5f, weight = W6, color = c, max = 2, line = 1.2f, align = androidx.compose.ui.text.style.TextAlign.Center)
        }
        if (own) act(Icons.received, tr("Bought or received"), go = onGot)
        act(Icons.move, tr("Move")) { onMove(false) }
        act(Icons.copy, tr("Copy")) { onMove(true) }
        act(Icons.bin, tr("Delete"), true, onDelete)
    }
}

/** Moves [ws] to Bought and received at once, with what was [paid] when you bought them yourself. */
internal fun gotThem(c: Context, ws: List<Wish>, paid: Map<Long, Double>? = null) {
    ws.forEach { w ->
        val p = paid?.get(w.id)
        if (Repo.hasCopies(w.id)) Repo.receiveEverywhere(c, w.id, p) else Repo.receive(c, Repo.openMine, setOf(w.id), p)
    }
    ReceivedFlow.tell(ws.map { it.id }, paid?.let { savedNow(ws, it) })
}

/** "How did you get it?" in the menu of a held wish. */
internal fun gotChoices(c: Context, ws: List<Wish>): List<Choice> = listOf(
    Choice(tr("It was a gift"), Icons.gift) { gotThem(c, ws) },
    Choice(tr("I bought it"), Icons.bag) { ReceivedFlow.ask(ws.first()) }
)

/** The same question for several wishes at once, in a sheet; then what you paid for each. */
@Composable
internal fun GotSheet(ws: List<Wish>, onClose: () -> Unit, done: () -> Unit) {
    val ctx = LocalContext.current
    val many = ws.size > 1
    var paying by remember { mutableStateOf(false) }
    if (paying) { PaidSheet(ws, onClose) { p -> gotThem(ctx, ws, p); done() }; return }
    Sheet(onClose, if (many) tr("How did you get them?") else tr("How did you get it?")) { st ->
        Small(if (many) tr("The wishes leave your wishlist and move to Bought and received.") else tr("The wish leaves your wishlist and moves to Bought and received."), size = 15f)
        BigButton(if (many) tr("They were gifts") else tr("It was a gift"), Modifier.padding(top = 16.dp)) { gotThem(ctx, ws); done(); st.close() }
        BigButton(if (many) tr("I bought them myself") else tr("I bought it myself"), Modifier.padding(top = 10.dp), soft = true) { paying = true }
        Small(if (many) tr("If a friend reserved one of them, they get a message that you have it.") else tr("If a friend reserved it, they get a message that you have it."), Modifier.padding(top = 14.dp))
    }
}

/** "What did you pay?": filled in with today's price. */
@Composable
internal fun PaidSheet(ws: List<Wish>, onClose: () -> Unit, onSave: (Map<Long, Double>) -> Unit) {
    val typed = remember(ws) { mutableStateMapOf<Long, String>().apply { ws.forEach { put(it.id, paidStart(it)) } } }
    fun bad(w: Wish) = typed[w.id].orEmpty().let { it.isNotBlank() && parsePaid(it) == null }
    Sheet(onClose, tr("What did you pay?"), pinned = { st ->
        BigButton(tr("Save")) { if (ws.none { bad(it) }) { onSave(ws.associate { it.id to paidOnSave(it, typed[it.id].orEmpty()) }); st.close() } }
    }) {
        Small(if (ws.size > 1) tr("Filled in with today’s price. Change it if you paid something else.") else tr("So you can see what you saved."), size = 15f)
        ws.forEach { w ->
            Row(Modifier.padding(top = 14.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Thumb(w, 54.dp, 58.dp)
                Field(w.label + " (" + currencySymbol(w.currency).trim() + ")", typed[w.id].orEmpty(), { typed[w.id] = it }, Modifier.weight(1f), type = KeyboardType.Decimal, error = if (bad(w)) tr("Type an amount, like 39.95") else null)
            }
        }
    }
}
