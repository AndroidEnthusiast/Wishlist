package com.wishlist.app

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.background
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.runtime.derivedStateOf
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.foundation.layout.RowScope
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * One wish on a friend's list (split out of Friend.kt, design reset part 5, 4 December 2026): its card in the chosen
 * view, the Reserve button, the ⋮ sheet, the glow when opened from elsewhere and the "New" ribbon.
 */

@Composable
internal fun FriendWishCell(
    w: Wish, f: Friend, st: FriendListState, deco: WishDeco, chatWith: String?, overBudget: ((Wish) -> Boolean)?,
    place: Modifier = Modifier, view: String = Repo.view
) {
    val go = LocalGo.current
    val ctx = LocalContext.current
    val r = st.res[w.id]
    val c = ResCounts.of(f.code, w.id)
    val rs = reserveState(w, c, r)
    // The reservation is on the button (owner, 23 November 2026); the line keeps "Owned",
    // "1 of 3 reserved" and "Over budget".
    val label = if (w.got) tr("Owned") else reserveLine(w, c)
        ?: if (overBudget?.invoke(w) == true) tr("Over budget") else null
    val ico = cardIcon(view)
    // A tap opens the wish's own page (design reset part 2; WishPage.kt).
    val lover = LocalLover.current
    val open = rememberWishOpener(w.id) { friendPageSource(f.code, w.id, st, deco, lover) }
    val actions: @Composable RowScope.() -> Unit = {
        // Reserve left, share, then the ⋮ last (owner, 18 November 2026; CardButtons).
        CardButtons(
            spread = view == "rows",
            // "Unreserve" says exactly what it does (owner: "Undo" could be forgotten).
            reserve = rs?.let { state -> {
                ReserveButton(w, state, reserveButtonText(w, c, state), { on -> st.toggle(w, on) }, onTaken = deco.onBadge?.let { b -> { b(w) } })
            } },
            // Quiet: Share is in the ⋮ sheet (design reset, owner 3 December 2026).
            icons = if (LocalLook.current.design == "quiet") ({}) else ({
                // Share as its own button too (owner, 12 November 2026).
                IconButton(onClick = { shareItem(ctx, w, idea = true) }) {
                    Icon(AppIcons.CardShare, tr("Share"), tint = LocalLook.current.cardMuted(w.id), modifier = Modifier.size(ico))
                }
            })
        ) {
            // The wish's ⋮ sheet, as on every list (WishSheet.kt, 12 November 2026): Reserve and
            // Share this gift idea (its shop link, owner 7 November 2026).
            WishMoreButton(
                w, LocalLook.current.cardMuted(w.id), ico,
                WishActions(
                    reserve = if (w.got) null else Reserving(r, label, c) { on -> st.toggle(w, on) }, shareAsIdea = true,
                    chatAbout = chatWith?.let { p -> { go(Deep.Chat(p, ChatWish.of(w, f.code))) } }
                )
            )
        }
    }
    // Glides to its new place when the order changes, like your own lists (owner, 25 November
    // 2026); "Add to my wishlist" peels a copy off it (CardMotion.kt).
    Box(place.morphCard(w.id)) {
    GlowBox(w.id, small = view != "rows") {
    Box(Modifier.motionCard(w.id)) {
    when (view) {
        "board" -> BoardCard(
            w, readOnly = true,
            reserve = if (w.got) null else Reserving(r, label, c) { on -> st.toggle(w, on) },
            chatAbout = chatWith?.let { p -> { go(Deep.Chat(p, ChatWish.of(w, f.code))) } },
            onOpen = open
        ) {}
        "grid" -> CompactCard(
            w, readOnly = true,
            reserve = if (w.got) null else Reserving(r, label, c) { on -> st.toggle(w, on) },
            chatAbout = chatWith?.let { p -> { go(Deep.Chat(p, ChatWish.of(w, f.code))) } },
            onOpen = open
        ) {}
        else -> RowCard(w, badge = label, dim = w.got || rs == "taken", onOpen = open, actions = actions)
    }
    // New since you last opened this list (owner, 23 November 2026).
    if (w.id in st.fresh) NewRibbon(LocalLook.current.cardShape(w.id, view != "rows"))
    }
    }
    }
}
