package com.wishlist.app

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

// A "Still buying …?" question at the top of Gifts I reserved (split out of Asks.kt in 2.335, files stay under 400 lines).

/** The questions at the top of Gifts I reserved: the gift, where, the time left and the two answers. */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
fun AskBlock(a: AskItem, onDone: (String) -> Unit) {
    val cs = MaterialTheme.colorScheme
    val look = LocalLook.current
    val scope = rememberCoroutineScope()
    var busy by remember { mutableStateOf(false) }
    // Quiet: a calm block in the group colour, like the gifts under it (owner, 5 December 2026, D3: "A calm white
    // block"); Gen Z chaos keeps its card.
    val quiet = look.design == "quiet"
    Column(
        Modifier.fillMaxWidth().then(
            if (quiet) Modifier.padding(horizontal = 16.dp, vertical = 6.dp).clip(Squircle(18.dp)).background(look.pageGroupFill())
            else Modifier.padding(horizontal = 12.dp, vertical = 6.dp).lookCard(look, a.ask, look.cardShape(a.ask, small = true))
        ).padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // The gift's photo next to the question (owner, 25 November 2026: "wishes are inherently visual"); the phone
        // remembers it from the reservation (FriendWatch) or the gift list's copy.
        val ctx = androidx.compose.ui.platform.LocalContext.current
        val img = remember(a.ask) {
            if (a.gift) Shared.cachedWishes(ctx, a.code).firstOrNull { it.id == a.item }?.image.orEmpty()
            else FriendWatch.images(ctx, a.code)[a.item].orEmpty()
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            WishThumb(Wish(a.item, "", a.title, "", img, null, null, "", ""), 56.dp)
            Text(
                tr("Still buying “%s”?", Asks.title(a.title)), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold,
                color = if (quiet) cs.onSurface else look.cardInk(a.ask), modifier = Modifier.padding(start = 12.dp)
            )
        }
        Text(
            (if (a.auto) tr("You reserved it on %s a month ago.", Asks.place(a.list, a.owner, a.gift))
            else tr("Someone else would like to buy it, on %s.", Asks.place(a.list, a.owner, a.gift))) + " " + Asks.left(a.until),
            style = MaterialTheme.typography.bodySmall, color = if (quiet) cs.onSurfaceVariant else look.cardMuted(a.ask)
        )
        // The app's own question (2.335): Still buying / I bought it / Unreserve (owner).
        val autoButtons: @Composable () -> Unit = {
            listOf("yes" to tr("Still buying"), "bought" to tr("I bought it"), "free" to tr("Unreserve")).forEachIndexed { i, (k, label) ->
                val go = {
                    busy = true
                    scope.launch {
                        val msg = try { if (Asks.reply(ctx, a, k)) Asks.replied(k) else tr("This question was already answered.") }
                        catch (e: Exception) {
                            busy = false
                            // Offline, or the server doesn't know the answer yet (supabase-together.sql version 3 not run).
                            if (e is java.io.IOException) tr("Couldn’t answer. Check your connection.") else tr("Couldn’t answer. Please try again later.")
                        }
                        onDone(msg)
                    }
                    Unit
                }
                if (i == 0) Button(enabled = !busy, onClick = go) { Text(label) } else OutlinedButton(enabled = !busy, onClick = go) { Text(label) }
            }
        }
        val buttons: @Composable () -> Unit = if (a.auto) autoButtons else { {
            Button(enabled = !busy, onClick = {
                busy = true
                scope.launch {
                    val msg = try { if (Asks.answer(a.ask, true)) tr("Thanks! They’ll hear you’re still buying it.") else tr("This question was already answered.") }
                    catch (e: Exception) { busy = false; tr("Couldn’t answer. Check your connection.") }
                    onDone(msg)
                }
            }) { Text(tr("Yes, I’m buying it")) }
            OutlinedButton(enabled = !busy, onClick = {
                busy = true
                scope.launch {
                    val msg = try { if (Asks.answer(a.ask, false)) tr("Done. Someone else can reserve it now.") else tr("This question was already answered.") }
                    catch (e: Exception) { busy = false; tr("Couldn’t answer. Check your connection.") }
                    onDone(msg)
                }
            }) { Text(tr("Let someone else")) }
        } }
        // Quiet (and the three answers in Gen Z chaos): a button goes onto its own line when they don't fit; Gen Z chaos's
        // two answers as they were.
        if (quiet || a.auto) androidx.compose.foundation.layout.FlowRow(
            Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) { buttons() }
        else Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) { buttons() }
    }
}

