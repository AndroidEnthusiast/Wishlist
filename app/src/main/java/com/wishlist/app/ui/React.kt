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

import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items

/* Reacting with an emoji: five of them above the menu of a held wish or message, and all of them behind +. */

/** The five that are always there: the ones you used last first. */
internal fun fiveEmojis(recent: List<String>): List<String> = (recent + listOf("😍", "🎉", "👍", "😂", "🎁")).distinct().take(5)

/** The row above a held wish's or message's menu. [mine]: what you gave already; tapping it takes it away. */
@Composable
internal fun ReactRow(mine: String?, onMore: (() -> Unit)?, choices: List<String>? = null, onPick: (String) -> Unit) {
    val k = ink
    val ctx = LocalContext.current
    val five = remember { choices ?: fiveEmojis((listOfNotNull(mine) + Reactions.recent(ctx)).distinct()) }
    Row(Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        five.forEach { e ->
            Box(
                Modifier.size(40.dp).clip(CircleShape).background(if (e == mine) (if (k.chaos) Loud.lime else k.tint) else androidx.compose.ui.graphics.Color.Transparent)
                    .tap(label = if (e == mine) tr("Take %s away", e) else tr("React with %s", e)) { onPick(if (e == mine) "" else e) }, contentAlignment = Alignment.Center
            ) { Words(e, size = 23f, line = 1f) }
        }
        if (onMore != null) Box(Modifier.size(40.dp).clip(CircleShape).background(if (k.chaos) k.card else k.softRaised).tap(label = tr("More emojis"), onTap = onMore), contentAlignment = Alignment.Center) { Pic(Icons.plus, size = 19.dp, tint = k.ink) }
    }
    Box(Modifier.padding(horizontal = 13.dp, vertical = 4.dp).fillMaxWidth().height(1.dp).background(k.line))
}

/** Every emoji, with a search. */
@Composable
internal fun EmojiSheet(onClose: () -> Unit, onPick: (String) -> Unit) {
    val ctx = LocalContext.current
    val groups = remember { Reactions.groups(ctx) }
    val recent = remember { Reactions.recent(ctx) }
    var q by remember { mutableStateOf("") }
    Sheet(onClose, tr("React")) { st ->
        val pick = { e: String -> onPick(e); st.close() }
        Search(q, { q = it.take(30) }, tr("Search emojis"))
        val words = q.trim().lowercase().split(" ").filter { it.isNotEmpty() }
        val found = if (words.isEmpty()) emptyList() else groups.flatMap { it.emoji }.filter { e -> words.all { it in e.name } }.take(240)
        LazyVerticalGrid(GridCells.Adaptive(46.dp), Modifier.fillMaxWidth().height(400.dp).padding(top = 10.dp)) {
            if (words.isNotEmpty()) {
                if (found.isEmpty()) item(span = { GridItemSpan(maxLineSpan) }) { Small(tr("No emoji found. Try another word."), Modifier.padding(vertical = 12.dp), size = 15f) }
                items(found) { e -> OneEmoji(e.char, e.name) { pick(e.char) } }
            } else {
                if (recent.isNotEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) { Small(tr("Recently used"), Modifier.padding(top = 4.dp, bottom = 2.dp), weight = W6) }
                    items(recent) { e -> OneEmoji(e, e) { pick(e) } }
                }
                groups.forEach { g ->
                    item(span = { GridItemSpan(maxLineSpan) }) { Small(tr(g.name), Modifier.padding(top = 12.dp, bottom = 2.dp), weight = W6) }
                    items(g.emoji) { e -> OneEmoji(e.char, e.name) { pick(e.char) } }
                }
            }
        }
    }
}

@Composable
private fun OneEmoji(e: String, name: String, onTap: () -> Unit) =
    Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).tap(label = name, onTap = onTap), contentAlignment = Alignment.Center) { Words(e, size = 26f, line = 1f) }

/** Someone else reserved [w]: ask whether they're still buying it. */
@Composable
internal fun AskStill(code: String, w: Wish, owner: String?, snack: SnackbarHostState, onClose: () -> Unit) {
    val ctx = LocalContext.current
    val app = LocalApp.current
    var busy by remember { mutableStateOf(false) }
    Sheet(onClose, pinned = { st ->
        BigButton(tr("Ask"), busy = busy) {
            busy = true
            app.scope.launch {
                val r = try { Asks.ask(ctx, code, w.id) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; "offline" }
                st.close()
                snack.showToast(Asks.said(r))
                if (r == "ok") try { News.poll(ctx) } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e }
            }
        }
        PlainButton(tr("Cancel")) { st.close() }
    }) {
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Photo(w.image, Modifier.size(64.dp, 72.dp), 16.dp, cut = true, line = 2.dp)
            Column { Title(tr("Someone reserved this"), size = 21f); Small(tr("Do you want to give it too?"), Modifier.padding(top = 2.dp), size = 15.5f) }
        }
        Small(tr("Ask if they’re still buying it. If they don’t answer within 2 days, it’s free again.") + " " + tr("%s doesn’t see any of this.", owner ?: tr("The person who wished for it")), Modifier.padding(top = 14.dp, bottom = 4.dp), size = 15.5f)
    }
}

/** "It's free again": reserve it now? */
@Composable
internal fun FreeAgain(w: Wish, onClose: () -> Unit, onReserve: () -> Unit) =
    Sheet(onClose, tr("This gift is free again"), pinned = { st -> BigButton(tr("Reserve")) { st.close(); onReserve() }; PlainButton(tr("Not now")) { st.close() } }) { WishLine(w) }
