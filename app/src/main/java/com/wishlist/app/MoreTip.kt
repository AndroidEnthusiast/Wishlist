package com.wishlist.app

import android.content.Context
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp

/**
 * The one-time tip for the calmer cards (design reset, owner 3 December 2026): share and the bin left the card, so the
 * first open list with a wish says once "Tap ⋮ on a wish to share, move or delete it." with Got it. Quiet only (Gen Z
 * chaos keeps its buttons), your own and shared lists. It never comes back once closed or once a wish's ⋮ sheet was
 * opened anywhere. It comes before the heart's tip (LoveTip.kt), never together (one notice at a time).
 */
object MoreTip {
    private const val KEY = "more_tip_done"
    var version by mutableIntStateOf(0)
        private set

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("wishlist", Context.MODE_PRIVATE)

    fun done(c: Context): Boolean { @Suppress("UNUSED_EXPRESSION") version; return prefs(c).getBoolean(KEY, false) }

    fun finish(c: Context) { if (!done(c)) { prefs(c).edit().putBoolean(KEY, true).apply(); version++ } }

    /** Whether the tip shows above [wishes] (the open list) in [design]. */
    fun shows(c: Context, wishes: List<Wish>, design: String): Boolean =
        design == "quiet" && !done(c) && wishes.any { it.bin == 0L }
}

@Composable
fun MoreTipCard(ctx: Context) {
    val look = LocalLook.current
    Row(
        Modifier.fillMaxWidth().padding(vertical = 4.dp).lookSurface(look, look.cardShape(22L, small = true), look.cardFill(22L), depth = 4.dp)
            .padding(start = 14.dp, top = 4.dp, bottom = 4.dp, end = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(Modifier.size(36.dp), contentAlignment = Alignment.Center) {
            Icon(AppIcons.MoreVert, null, tint = look.cardMuted(22L), modifier = Modifier.size(22.dp))
        }
        Text(
            tr("Tap ⋮ on a wish to share, move or delete it."), style = MaterialTheme.typography.bodyMedium,
            color = look.cardInk(22L), modifier = Modifier.weight(1f).padding(start = 8.dp, end = 4.dp)
        )
        LinkButton(onClick = { MoreTip.finish(ctx) }) { Text(tr("Got it")) }
    }
}

/**
 * The tips above an open list's wishes: where share and delete went (once, this file), then the heart explained once
 * (LoveTip.kt, owner 16 November 2026, your own lists only). Never both at once.
 */
fun LazyGridScope.listTips(ctx: Context, wishes: List<Wish>, design: String, own: Boolean) {
    if (MoreTip.shows(ctx, wishes, design)) item(key = "moretip", span = { GridItemSpan(maxLineSpan) }) { MoreTipCard(ctx) }
    else if (own && LoveTip.shows(ctx, wishes)) item(key = "lovetip", span = { GridItemSpan(maxLineSpan) }) { LoveTipCard(ctx, wishes) }
}
