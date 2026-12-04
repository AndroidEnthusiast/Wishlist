package com.wishlist.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/*
 * The top of Home (2.89, owner): your picture with your name under it, and three numbers next to it: wishlists,
 * wishes and top wishes. Each number opens a page: all your wishlists (your own, then group wishlists), all wishes of
 * your own lists, or only the top wishes (with a star to take a wish off again).
 */

/**
 * A wish opened from "All your wishes" or "Top wishes" (2.91), or a notification about it (2.161): the list scrolls to [target] and lets it glow softly
 * twice ([GlowBox]).
 */
object WishFocus {
    var target by mutableStateOf<Long?>(null)
    /** The wish that glows and a counter, so the same wish can glow again. */
    var glowing by mutableStateOf<Pair<Long, Int>?>(null)
        private set

    /**
     * A notification about one wish on your own list or a collab wishlist (a price change, a gift moved, …), tapped on
     * the Notifications page or as a push: its list opens on that wish (owner, 8 November 2026, 2.161). Friends'
     * lists load from the server first, so they open at the top; "Still buying …?" news has its own (AskNav).
     */
    fun forNote(listKey: String, wishId: Long, kind: String) {
        if (wishId <= 0L || kind.startsWith("ask")) return
        if (listKey.startsWith("m:") || listKey.startsWith("s:")) { target = wishId; openPage(wishId) }
    }

    /**
     * Once the wish has glowed into sight, its own page opens too (design reset part 2, owner 4 December 2026): a
     * notification about a wish or a chat's wish card. Asked for a short while only, so a wish that was gone never
     * opens later by surprise. "All your wishes" only glows (owner: it stays as it is).
     */
    private var page: Pair<Long, Long>? = null

    // Gen Z chaos has no wish pages (the 2.312 app, Chaos.kt).
    fun openPage(id: Long, now: Long = System.currentTimeMillis()) { if (!chaosApp) page = id to now }

    /** True once for [id] when its page was asked for in the last 20 seconds. */
    fun takePage(id: Long, now: Long = System.currentTimeMillis()): Boolean {
        val p = page ?: return false
        if (p.first != id) return false
        page = null
        return now - p.second < 20_000L
    }

    fun glow(id: Long) { glowing = id to ((glowing?.second ?: 0) + 1) }

    /** The glow of [id] is over: the card goes back to how it was. */
    fun done(id: Long) { if (glowing?.first == id) glowing = null }
}

/**
 * Around a wish card on a list: a soft glow in the theme's colour that pulses twice and fades, when [WishFocus] says
 * so. One smooth wave (up, down, up, down) with no stops between (2.94: in 2.93 the steps each slowed down at their
 * end, so the last fade seemed to pause). The card is always inside the same Box: only the glow comes and goes, so
 * the card is never rebuilt and its photo doesn't flash (it did in 2.93). When it is over, or stopped halfway,
 * [WishFocus] forgets it.
 */
@Composable
fun GlowBox(id: Long, small: Boolean, content: @Composable () -> Unit) {
    val look = LocalLook.current
    val col = MaterialTheme.colorScheme.primary
    val p = remember { Animatable(0f) }
    val n = WishFocus.glowing?.takeIf { it.first == id }?.second ?: 0
    LaunchedEffect(n) {
        if (n == 0) return@LaunchedEffect
        try {
            p.snapTo(0f)
            p.animateTo(1f, tween(1800, easing = LinearEasing))
        } finally {
            // No suspending here (it may be a cancellation): forgetting it is enough, lit is 0 then.
            WishFocus.done(id)
        }
    }
    // Two pulses: 0 → 1 → 0 → 1 → 0, as a smooth wave.
    val lit = if (n == 0) 0f else ((1f - kotlin.math.cos(4f * Math.PI.toFloat() * p.value)) / 2f)
    val shape = look.cardShape(id, small)
    Box(
        if (lit > 0.01f) Modifier
            .shadow((18 * lit).dp, shape, clip = false, ambientColor = col, spotColor = col)
            .border(3.dp, col.copy(alpha = 0.8f * lit), shape)
        else Modifier
    ) { content() }
}


/**
 * A wish with the lists it is on (your own). A wish copied into other lists keeps its id, so it is one wish: counted
 * and shown once, with every list in "Added to …" (owner, 2.90). Top wish when any of its copies is.
 */
internal data class Placed(val w: Wish, val listIds: List<String>, val listNames: List<String>) {
    val starred: Boolean get() = w.star
}

// All your wishes (placedWishes, the page and Home's old numbers) went in 2.316 (owner, 4 December 2026).
