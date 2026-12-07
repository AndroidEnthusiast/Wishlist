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
import androidx.compose.animation.core.animateFloat
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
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
class Morph(val shared: SharedTransitionScope, val scope: AnimatedVisibilityScope, val view: String, val area: () -> Size)

val LocalMorph = compositionLocalOf<Morph?> { null }

@OptIn(ExperimentalSharedTransitionApi::class)
private val glide = BoundsTransform { _, _ -> tween(MORPH_MS, easing = FastOutSlowInEasing) }

/**
 * Which corners of a photo are rounded in [view] (top-left, top-right, bottom-right, bottom-left): a photo takes its
 * rounding from its card, Rows on the left side, Grid along the top.
 */
internal fun photoCorners(view: String): FloatArray = if (view == "rows") floatArrayOf(1f, 0f, 0f, 1f) else floatArrayOf(1f, 1f, 0f, 0f)

/** The view on the other side of the morph from [view]. */
internal fun otherView(view: String): String = VIEWS.firstOrNull { it != view } ?: view

/**
 * The morph's photos draw above the list, outside their cards, so each carries its card's rounded corners itself
 * (owner's recording, 7 December 2026: the flying photos had square corners and seemed to flicker). The corners change
 * smoothly from the old card's shape to the new one ([own] = how far the photo is in this view's shape, 0 to 1, in step
 * with its glide), and the photo stays inside the list's own area.
 */
@OptIn(ExperimentalSharedTransitionApi::class)
private class Inside(val m: Morph, val own: State<Float>, val radius: Float, val smoothing: Float) : SharedTransitionScope.OverlayClip {
    // One path of each, reused on every frame (light on the phone: nothing new to tidy away while the photos fly).
    private val path = Path()
    private val box = Path()
    private val mine = photoCorners(m.view)
    private val theirs = photoCorners(otherView(m.view))
    override fun getClipPath(
        sharedContentState: SharedTransitionScope.SharedContentState, bounds: Rect, layoutDirection: LayoutDirection, density: Density
    ): Path {
        val k = own.value.coerceIn(0f, 1f)
        fun corner(i: Int) = radius * (theirs[i] + (mine[i] - theirs[i]) * k)
        // Right to left the card's rounded side is mirrored, as the card's own shape is.
        val rtl = layoutDirection == LayoutDirection.Rtl
        squirclePath(bounds.size, corner(if (rtl) 1 else 0), corner(if (rtl) 0 else 1), corner(if (rtl) 3 else 2), corner(if (rtl) 2 else 3), smoothing, path)
        path.translate(bounds.topLeft)
        val area = Rect(Offset.Zero, m.area())
        if (!area.contains(bounds.topLeft) || !area.contains(bounds.bottomRight)) {
            box.reset(); box.addRect(area)
            path.op(path, box, PathOperation.Intersect)
        }
        return path
    }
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
    val look = LocalLook.current
    val radius = with(LocalDensity.current) { (if (look.design == "chaos") 14.dp else 20.dp).toPx() }
    // 1 = this view's own shape; the same timing as the glide, so corners and size change together.
    val own = m.scope.transition.animateFloat({ tween(MORPH_MS, easing = FastOutSlowInEasing) }, label = "corners") {
        if (it == EnterExitState.Visible) 1f else 0f
    }
    return with(m.shared) {
        this@morphPhoto.sharedBounds(
            rememberSharedContentState("photo-$id"), m.scope,
            enter = EnterTransition.None, exit = fadeOut(tween(MORPH_MS / 4)), boundsTransform = glide,
            resizeMode = SharedTransitionScope.ResizeMode.RemeasureToBounds, zIndexInOverlay = 1f,
            // The card's corners (DesignShapes.kt cardShape: a 20 dp squircle in Quiet, 14 dp round in Gen Z chaos).
            clipInOverlayDuringTransition = remember(m, radius, look.design) { Inside(m, own, radius, if (look.design == "chaos") 0f else 0.6f) }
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
