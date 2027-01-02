package com.wishlist.app

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.combinedClickable

/*
 * A wish's own page (design reset, part 2; owner 4 December 2026, docs/decisions/look.md): tapping a card opens it,
 * growing out of that card, and ⌄ or Back shrinks it back in. This file is its state holder; WishPage.kt draws it.
 */

/**
 * Where an open page gets its wish and its buttons: from the list the card is on, read live (a Co-op list or a
 * friend's list can change while it is open). [kind]: "own" (your own list), "coop" (a shared wishlist) or "friend".
 * [wish] is null once the wish has gone from that list (deleted, moved, in the bin).
 */
class WishPageSource(
    val kind: String,
    val wish: () -> Wish?,
    val reserve: (Wish) -> Reserving? = { null },
    val actions: (Wish) -> WishActions? = { null },
    val onStar: ((Wish) -> Unit)? = null,
    // The reactions row and "Jorai loves it", as on the card (Reactions.kt, MostWanted.kt).
    val deco: WishDeco? = null,
    val lover: String? = null,
    /** Whose surprise a reservation is ("Noor"), and reserving a number of them (a wish wanted more than once). */
    val owner: String? = null,
    val setCount: ((Wish, Int) -> Unit)? = null
)

/** The open page, if any. One per app (AppScreen.kt), reached through [LocalWishPage]. */
@Stable
class WishPageModel(private val bounds: (Long) -> Rect?) {
    class Opened(val id: Long, val from: Rect?, val src: WishPageSource, val route: String?)

    var open by mutableStateOf<Opened?>(null)
        private set
    /** Shrinking back into its card; [open] is cleared when that ends ([closed]). */
    var closing by mutableStateOf(false)
        private set
    /** The last copy of the wish shown, so the page can still shrink away once the wish is gone. */
    var last by mutableStateOf<Wish?>(null)
    /** The screen showing underneath (AppScreen keeps it up to date): another screen closes the page. */
    var route: String? = null
    private var said: String? = null
    private var ownAt = 0L

    fun show(id: Long, src: WishPageSource) {
        if (open?.id == id && !closing) return
        last = src.wish()
        open = Opened(id, bounds(id), src, route)
        closing = false
        said = null
    }

    /** ⌄ or Back: shrinks back into the card. [message]: said once it has closed ("This wish was removed"). */
    fun close(message: String? = null) {
        if (open == null || closing) return
        said = message
        closing = true
    }

    /** The shrinking is over: the page is gone. Returns what to say, if anything. */
    fun closed(): String? {
        val m = said
        open = null; closing = false; said = null; last = null
        return m
    }

    /** Gone at once, without the movement (another screen opened over it). */
    fun dismiss() { open = null; closing = false; said = null; last = null }

    /** Where to shrink back to: the card as it is now, else where it was when the page opened. */
    fun target(): Rect? = open?.let { bounds(it.id) ?: it.from }

    /** Something this phone did from the page's ⋮ (Delete, Move): the wish leaving is then no surprise. */
    fun ownAction(now: Long = System.currentTimeMillis()) { ownAt = now }

    /**
     * The wish left its list while the page was open. Your own lists only change from this phone; on a Co-op or a
     * friend's list someone else may have deleted or moved it (owner: shrink back and say "This wish was removed").
     */
    fun wishGone(now: Long = System.currentTimeMillis()) {
        val o = open ?: return
        close(if (o.src.kind == "own" || now - ownAt < 30_000L) null else tr("This wish was removed"))
    }
}

val LocalWishPage = staticCompositionLocalOf<WishPageModel?> { null }

/** The app's own message bar, for an Undo from deep inside a card (unreserving, design reset part 5). */
val LocalAppSnack = staticCompositionLocalOf<androidx.compose.material3.SnackbarHostState?> { null }

/**
 * What a card's tap does: open its page ([src] says where it comes from). Also opens it by itself when a
 * notification or a chat's wish card asked for this wish (WishFocus.page), once its list has glowed it into sight.
 * Null where there is no page (a preview, a test without the app around it).
 */
@Composable
fun rememberWishOpener(id: Long, src: () -> WishPageSource): (() -> Unit)? {
    val page = LocalWishPage.current ?: return null
    val glow = WishFocus.glowing
    LaunchedEffect(glow) {
        if (glow?.first == id && WishFocus.takePage(id)) {
            kotlinx.coroutines.delay(250)
            page.show(id, src())
        }
    }
    return { page.show(id, src()) }
}

/** The whole card opens the page with a tap ([onOpen]) and still selects with a long press; nothing without [onOpen]. */
@OptIn(androidx.compose.foundation.ExperimentalFoundationApi::class)
fun Modifier.openOnTap(onOpen: (() -> Unit)?, onLongPress: (() -> Unit)?, shape: androidx.compose.ui.graphics.Shape): Modifier =
    if (onOpen == null) this
    else this.clip(shape).combinedClickable(onClickLabel = tr("Open"), onClick = onOpen, onLongClick = onLongPress)
