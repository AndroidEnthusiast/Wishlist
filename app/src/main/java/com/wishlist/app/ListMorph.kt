package com.wishlist.app

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.BoundsTransform
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionScope
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection

/*
 * The cards morph when the view changes (owner, 7 December 2026; docs/decisions/views.md): every wish in sight in both
 * views has its photo fly from its old place and size to the new one, all at the same time, the cards' frames and words
 * fading across; the title and the pills stay still (the old and new copy lie exactly on top of each other); wishes in
 * sight in only one view fade where they stand. With the phone's "Remove animations" on, the view switches at once. A
 * tap during the morph opens the wish in the new view straight away.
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
private class Inside(val m: Morph) : SharedTransitionScope.OverlayClip {
    // One path per photo, reused on every frame (light on the phone: nothing new to tidy away while the photos fly).
    private val path = Path()
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState, bounds: Rect, layoutDirection: LayoutDirection, density: Density
    ): Path = path.apply { reset(); addRect(bounds.intersect(Rect(androidx.compose.ui.geometry.Offset.Zero, m.area()))) }
}

/**
 * A wish's card: its frame and words fade out where they were and fade in where they go (the old ones are gone in the
 * first third, the new ones come in just after), while its photo flies across ([morphPhoto]). A card in sight in only one
 * of the views simply fades where it stands (owner).
 */
@Composable
fun Modifier.morphCard(@Suppress("UNUSED_PARAMETER") id: Long): Modifier {
    val m = LocalMorph.current ?: return this
    return with(m.scope) {
        this@morphCard.animateEnterExit(
            enter = fadeIn(tween(MORPH_MS * 60 / 100, delayMillis = MORPH_MS * 25 / 100)),
            exit = fadeOut(tween(MORPH_MS * 30 / 100))
        )
    }
}

/**
 * A wish's photo (or its no-photo tile): flies from its old place and size to the new one, above everything, laid out
 * at each size on the way so the whole photo always fits its frame. Only the photo is laid out again on the way, which
 * keeps the morph light (whole cards laid out on every frame made it stutter and jumble). The new photo is there from
 * the start; the old one only fades quickly out from under it.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
@Composable
fun Modifier.morphPhoto(id: Long): Modifier {
    val m = LocalMorph.current ?: return this
    return with(m.shared) {
        this@morphPhoto.sharedBounds(
            rememberSharedContentState("photo-$id"), m.scope,
            enter = EnterTransition.None, exit = fadeOut(tween(MORPH_MS / 4)), boundsTransform = glide,
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds, zIndexInOverlay = 1f,
            clipInOverlayDuringTransition = remember(m) { Inside(m) }
        )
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
