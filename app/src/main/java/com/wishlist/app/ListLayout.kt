package com.wishlist.app

import androidx.compose.foundation.gestures.ScrollableState
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.staggeredgrid.LazyStaggeredGridState
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.staggeredgrid.items as boardItems

/*
 * The three views of a list (owner, 7 December 2026; docs/decisions/views.md): Rows and Grid are a grid of rows of the
 * same height, the Moodboard ("board") two columns packed tightly, each wish as tall as its photo. One set of items for
 * all three ([WishCells]): the top of the list across the whole width, then the wishes.
 */

/** The views, in the order the one view button goes through them (owner: Rows → Grid → Moodboard → Rows). */
val VIEWS = listOf("rows", "grid", "board")

/** The view the button switches to from [view]. */
fun nextView(view: String): String = VIEWS[(VIEWS.indexOf(view).coerceAtLeast(0) + 1) % VIEWS.size]

/** What a list holds, the same in every view. */
interface WishCells {
    /** Something across the whole width (the top, the filters, a tip). */
    fun full(key: Any, content: @Composable () -> Unit)
    /** The wishes; [place] makes a wish glide to its new place when the order changes. */
    fun wishes(list: List<Wish>, content: @Composable (w: Wish, place: Modifier) -> Unit)
}

/**
 * Where the list is scrolled to, in whichever view shows. Each layout keeps its own state; on a switch the new one
 * starts at the item the old one showed first, so you stay at the same wishes.
 */
@Stable
class ListScroll {
    val grid = LazyGridState()
    val board = LazyStaggeredGridState()
    var onBoard by mutableStateOf(false)
        internal set

    val firstIndex: Int get() = if (onBoard) board.firstVisibleItemIndex else grid.firstVisibleItemIndex
    val firstOffset: Int get() = if (onBoard) board.firstVisibleItemScrollOffset else grid.firstVisibleItemScrollOffset
    /** For the drag, which scrolls along near the edges. */
    val scrollable: ScrollableState get() = if (onBoard) board else grid

    /** The height of item [index] while it is in sight, or null. */
    fun heightOf(index: Int): Int? =
        if (onBoard) board.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }?.size?.height
        else grid.layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }?.size?.height

    /** Scrolls item [index] fully into sight below [cover] (the pinned top), in any view (FocusScroll.kt). */
    suspend fun showWhole(index: Int, cover: () -> Int, margin: Int) {
        if (!onBoard) { grid.showWhole(index, cover, margin); return }
        if (board.layoutInfo.visibleItemsInfo.none { it.index == index }) board.animateScrollToItem(index, -(cover() + margin))
        repeat(3) {
            withFrameNanos { }; withFrameNanos { }
            val info = board.layoutInfo
            val it = info.visibleItemsInfo.firstOrNull { v -> v.index == index } ?: return
            val by = focusScrollBy(it.offset.y, it.offset.y + it.size.height, info.viewportStartOffset + cover() + margin, info.viewportEndOffset - margin)
            if (by == 0) return
            board.animateScrollBy(by.toFloat())
        }
    }
}

/**
 * The list's scroll position; follows [view] and keeps your place when it changes. The switch happens while the screen
 * is put together, so not a single frame shows the new view in the wrong layout (the flash in the owner's recording).
 */
@Composable
fun rememberListScroll(view: String): ListScroll {
    val s = remember { ListScroll() }
    val toBoard = view == "board"
    if (s.onBoard != toBoard) {
        val i = s.firstIndex
        val o = s.firstOffset
        s.onBoard = toBoard
        if (toBoard) s.board.requestScrollToItem(i, o) else s.grid.requestScrollToItem(i, o)
    }
    return s
}

/** The list in [view]: Rows, Grid or the Moodboard, with the same items ([content]). */
@Composable
fun WishLazy(
    view: String, scroll: ListScroll, modifier: Modifier, contentPadding: PaddingValues, gap: Dp = 12.dp,
    content: WishCells.() -> Unit
) {
    if (scroll.onBoard) LazyVerticalStaggeredGrid(
        columns = StaggeredGridCells.Fixed(2), state = scroll.board, modifier = modifier, contentPadding = contentPadding,
        // The Moodboard sits closer together than the cards (no card box around a wish).
        verticalItemSpacing = BOARD_GAP, horizontalArrangement = Arrangement.spacedBy(BOARD_GAP)
    ) {
        val scope = this
        object : WishCells {
            override fun full(key: Any, content: @Composable () -> Unit) {
                scope.item(key = key, span = StaggeredGridItemSpan.FullLine) { content() }
            }
            override fun wishes(list: List<Wish>, content: @Composable (Wish, Modifier) -> Unit) {
                scope.boardItems(list, key = { it.id }) { w -> content(w, Modifier.animateItem(placementSpec = glideUnless(view))) }
            }
        }.content()
    } else LazyVerticalGrid(
        columns = if (view == "grid") GridCells.Fixed(2) else GridCells.Adaptive(300.dp), state = scroll.grid,
        modifier = modifier, contentPadding = contentPadding,
        horizontalArrangement = Arrangement.spacedBy(gap), verticalArrangement = Arrangement.spacedBy(gap)
    ) {
        val scope = this
        object : WishCells {
            override fun full(key: Any, content: @Composable () -> Unit) {
                scope.item(key = key, span = { GridItemSpan(maxLineSpan) }) { content() }
            }
            override fun wishes(list: List<Wish>, content: @Composable (Wish, Modifier) -> Unit) {
                scope.gridItems(list, key = { it.id }) { w -> content(w, Modifier.animateItem(placementSpec = glideUnless(view))) }
            }
        }.content()
    }
}

/** The space between the Moodboard's photos, across and down. */
val BOARD_GAP = 10.dp
