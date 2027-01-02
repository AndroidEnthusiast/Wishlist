package com.wishlist.app

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.geometry.Size

/*
 * The cards morph when the view changes (owner, 7 December 2026; docs/decisions/views.md): every wish in sight in both
 * views has its photo fly from its old place and size to the new one, all at the same time, the cards' frames and words
 * fading across; the title and the pills stay still (the old and new copy lie exactly on top of each other); wishes in
 * sight in only one view fade where they stand. With the phone's "Remove animations" on, the view switches at once. A
 * tap during the morph opens the wish in the new view straight away.
 */

/** The two scopes a card needs to take part in the morph; null when the view isn't changing in a morph (a preview). */
@OptIn(ExperimentalSharedTransitionApi::class)
class Morph(val shared: SharedTransitionScope, val scope: AnimatedVisibilityScope, val view: String, val area: () -> Size)

val LocalMorph = compositionLocalOf<Morph?> { null }

/**
 * True while this copy of the list is the one going away: its cards must not tell the drag or the card motion where
 * they are (the new view's cards are the real ones).
 */
@Composable
fun rememberLeaving(): () -> Boolean {
    val m = rememberUpdatedState(LocalMorph.current)
    return { m.value?.scope?.transition?.targetState.let { it != null && it != EnterExitState.Visible } }
}
