package com.wishlist.app

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/*
 * The cards morph when the view changes (owner, 7 December 2026; docs/decisions/views.md): every wish in sight in both
 * views glides from its old place and size to the new one, photo and all, all at the same time; the title and the
 * pills stay still (the old and new copy lie exactly on top of each other); wishes in sight in only one view fade where
 * they stand. With the phone's "Remove animations" on, the view switches at once. A tap during the morph opens the wish in the new view straight away.
 */

/** How long the morph takes: about a third of a second (owner). */
const val MORPH_MS = 350

/** The two scopes a card needs to take part in the morph; null when the view isn't changing in a morph (a preview). */
@OptIn(ExperimentalSharedTransitionApi::class)
class Morph(val shared: SharedTransitionScope, val scope: AnimatedVisibilityScope, val area: () -> Size)

val LocalMorph = compositionLocalOf<Morph?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
private val glide = BoundsTransform { _, _ -> tween(MORPH_MS, easing = FastOutSlowInEasing) }

/**
 * The morph's cards draw above the list, so each is kept inside its own frame as it glides (a card laid out at an
 * in-between size never spills over its neighbours or the title) and inside the list's own area.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
private fun inside(m: Morph) = object : SharedTransitionScope.OverlayClip {
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState, bounds: Rect, layoutDirection: LayoutDirection, density: Density
    ): Path = Path().apply { addRect(bounds.intersect(Rect(androidx.compose.ui.geometry.Offset.Zero, m.area()))) }
}

/**
 * A wish's card: its frame glides to the new place and size, laid out at each size on the way (never stretched), the
 * old card fading into the new one. A card in sight in only one of the views fades where it stands (owner).
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.morphCard(id: Long): Modifier {
    val m = LocalMorph.current ?: return this
    val leaving = m.scope.transition.targetState != EnterExitState.Visible
    return with(m.scope) {
        this@morphCard.animateEnterExit(enter = fadeIn(tween(MORPH_MS)), exit = fadeOut(tween(MORPH_MS)))
    }.let { faded ->
        with(m.shared) {
            faded.sharedBounds(
                rememberSharedContentState("card-$id"), m.scope,
                // The new card comes in on top within the first 40 %, the old one stays solid under it until then, so
                // the list never dims (a fade-through blinked) and the double exposure is short.
                enter = fadeIn(tween(MORPH_MS * 40 / 100)),
                exit = fadeOut(tween(1, delayMillis = MORPH_MS * 40 / 100)), boundsTransform = glide,
                zIndexInOverlay = if (leaving) 0f else 1f,
                resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds,
                clipInOverlayDuringTransition = inside(m)
            )
        }
    }
}

/**
 * True while this copy of the list is the one going away: its cards must not tell the drag or the card motion where
 * they are (the new view's cards are the real ones).
 */
@Composable
fun rememberLeaving(): () -> Boolean {
    val m = rememberUpdatedState(LocalMorph.current)
    return { m.value?.scope?.transition?.targetState.let { it != null && it != EnterExitState.Visible } }
}
