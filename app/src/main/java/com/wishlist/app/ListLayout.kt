package com.wishlist.app

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.grid.items as gridItems

/*
 * The views of a list (docs/decisions/views.md): Rows and Grid, both a grid of rows of the same height. One set of
 * items for both ([WishCells]): the top of the list across the whole width, then the wishes. (The Moodboard, a third
 * view of two packed columns, was there in 2.343–2.346; removed by the owner on 7 December 2026.)
 */

/**
 * The views, in the order the one view button goes through them: Rows ↔ Grid. (The Moodboard, 2.343–2.346, was removed
 * by the owner on 7 December 2026: "it doesn't work the way I expected"; the morph between views stays.)
 */
val VIEWS = listOf("rows", "grid")

/** The view the button switches to from [view]. */
fun nextView(view: String): String = VIEWS[(VIEWS.indexOf(view).coerceAtLeast(0) + 1) % VIEWS.size]

/** What a list holds, the same in every view. */
interface WishCells {
    /** Something across the whole width (the top, the filters, a tip). */
    fun full(key: Any, content: @Composable () -> Unit)
    /**
     * The wishes; [place] makes a wish glide to its new place when the order changes. [view] is this list's own view:
     * during the morph the old view's list is still there for a moment, drawing its own cards.
     */
    fun wishes(list: List<Wish>, content: @Composable (w: Wish, place: Modifier, view: String) -> Unit)
}

/**
 * Where the list is scrolled to, in whichever view shows. Each view keeps its own state (during the morph the old and
 * the new view are both there for a moment); on a switch the new one starts at the item the old one showed first, so
 * you stay at the same wishes.
 */
@Stable
class ListScroll {
    private val rows = LazyGridState()
    private val grid = LazyGridState()
    // A plain value, not screen state: it is set while the screen is put together ([rememberListScroll]), and a change
    // to watched state there held up the screen's next update (2.344: the view button seemed to do nothing).
    var view = "rows"
        internal set

    /** The state of [v]'s list. */
    fun gridFor(v: String): LazyGridState = if (v == "grid") grid else rows

    val firstIndex: Int get() = gridFor(view).firstVisibleItemIndex
    val firstOffset: Int get() = gridFor(view).firstVisibleItemScrollOffset
    /** For the drag, which scrolls along near the edges. */
    val scrollable: ScrollableState get() = gridFor(view)

    /** The height of item [index] while it is in sight, or null. */
    fun heightOf(index: Int): Int? =
        gridFor(view).layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }?.size?.height

    /** Goes to [v], starting at the item the old view showed first. */
    internal fun switchTo(v: String) {
        if (v == view) return
        val i = firstIndex
        val o = firstOffset
        view = v
        gridFor(v).requestScrollToItem(i, o)
    }

    /** Scrolls item [index] fully into sight below [cover] (the pinned top), in any view (FocusScroll.kt). */
    suspend fun showWhole(index: Int, cover: () -> Int, margin: Int) = gridFor(view).showWhole(index, cover, margin)
}

/**
 * The list's scroll position; follows [view] and keeps your place when it changes. The switch happens while the screen
 * is put together, so the new view's first frame already shows the same wishes.
 */
@Composable
fun rememberListScroll(view: String): ListScroll {
    val s = remember { ListScroll().also { it.view = view } }
    if (s.view != view) s.switchTo(view)
    return s
}

/**
 * The list in [view]: Rows or Grid, with the same items ([content]). A change of view morphs the cards
 * (ListMorph.kt); with the phone's "Remove animations" on it switches at once.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun WishLazy(
    view: String, scroll: ListScroll, modifier: Modifier, contentPadding: PaddingValues, gap: Dp = 12.dp,
    content: WishCells.() -> Unit
) {
    if (animationsOff(LocalContext.current)) { ViewList(view, scroll, modifier, contentPadding, gap, content); return }
    var area by remember { mutableStateOf(Size.Zero) }
    // The morph keeps each view's list for a moment, and its content from when that view first showed; read the
    // newest items through a state, or the list (and its view button) stays as it was (2.344: the button seemed dead).
    val latest = rememberUpdatedState(content)
    val pad = rememberUpdatedState(contentPadding)
    val space = rememberUpdatedState(gap)
    SharedTransitionLayout(modifier.onSizeChanged { area = Size(it.width.toFloat(), it.height.toFloat()) }) {
        AnimatedContent(
            view, // Nothing fades as a whole: the cards fade or glide themselves (ListMorph.kt), the top stays put.
            transitionSpec = { EnterTransition.None togetherWith ExitTransition.None using null },
            contentAlignment = Alignment.TopStart, label = "views"
        ) { v ->
            // One Morph per view, kept: a new one on every redraw would make every card redraw too.
            val morph = remember(this) { Morph(this@SharedTransitionLayout, this, v) { area } }
            CompositionLocalProvider(LocalMorph provides morph) {
                ViewList(v, scroll, Modifier, pad.value, space.value, latest.value)
            }
        }
    }
}

/** One view's list. */
@Composable
private fun ViewList(view: String, scroll: ListScroll, modifier: Modifier, contentPadding: PaddingValues, gap: Dp, content: WishCells.() -> Unit) {
    LazyVerticalGrid(
        columns = if (view == "grid") GridCells.Fixed(2) else GridCells.Adaptive(300.dp), state = scroll.gridFor(view),
        modifier = modifier.fillMaxSize(), contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        val scope = this
        object : WishCells {
            override fun full(key: Any, content: @Composable () -> Unit) {
                scope.item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
            }
            override fun wishes(list: List<Wish>, content: @Composable (Wish, Modifier, String) -> Unit) {
                scope.gridItems(list, key = { it.id }) { w -> content(w, Modifier.animateItem(placementSpec = glideUnless(view)), view) }
            }
        }.content()
    }
}

