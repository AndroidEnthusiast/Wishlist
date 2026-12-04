package com.wishlist.app

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally

/**
 * How screens change: the design reset's movement (owner, 4 December 2026; docs/designs/reset/SPEC.md "Movement",
 * docs/decisions/design-reset.md "Part 6"; replaces "like Signal" of 12 November 2026):
 * - **Deeper** (a list, a chat, a friend's page, Profile, App settings…): the new screen slides in from the right
 *   edge (340 ms, cubic-bezier(.2,.8,.2,1)) with a soft shadow on its left edge, while the screen behind moves left by
 *   24 % and dims to 94 % brightness ([MovingLayer]). **Back** reverses both exactly, and follows the finger with the
 *   phone's back swipe (Android 14 and newer; on older phones the same slide plays at once).
 * - **Side by side** (the bottom bar's tabs, Home's own pages): the new screen fades up 6 dp in 240 ms; no slide.
 * Android's "Remove animations" (and the app's checks, which switch animations off) make every change instant:
 * Compose follows the phone's animation scale by itself.
 */
object Motion {
    /** A screen sliding in or back. */
    const val MS = 340
    /** The bar's tabs: fading up. */
    const val TAB_MS = 240
    /** How far the screen behind moves left, and how dark it gets (94 % brightness). */
    const val BEHIND = 0.24f
    const val DIM = 0.06f

    /** 6 dp in pixels for this phone. */
    val lift: Int get() = (6f * android.content.res.Resources.getSystem().displayMetrics.density).toInt()

    enum class Kind { DEEPER, BACK, THROUGH }

    /** Which movement goes from a screen at depth [from] to one at depth [to]. */
    fun kind(from: Int, to: Int): Kind = when {
        to > from -> Kind.DEEPER
        to < from -> Kind.BACK
        else -> Kind.THROUGH
    }

    /**
     * How deep a route is: Home and the bar's tabs 0; a list, a group and Gift exchanges (opened from Home, bar still
     * there) 1; a screen on top (Profile, App settings, Bin, a friend's list from its link…) 2.
     */
    fun depthOf(route: String?): Int = when (route) {
        null, Route.MAIN -> 0
        in Route.tabs -> 0
        in Route.sections -> 1
        else -> 2
    }

    /**
     * The movement between two routes. A tab of the bottom bar always fades through (tapped from a list it is a
     * side step, not a step back), unless a screen on top closes back onto it.
     */
    fun routeKind(from: String?, to: String?): Kind =
        if (to in Route.tabs && depthOf(from) < 2) Kind.THROUGH else kind(depthOf(from), depthOf(to))

    /** The prototype's cubic-bezier(.2,.8,.2,1): quick start, long soft landing. */
    val ease = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
    /** Sheets and the Undo bar: cubic-bezier(.32,.72,0,1). */
    val rise = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

    fun enter(k: Kind): EnterTransition = if (chaosApp) Old.enter(k) else when (k) {
        Kind.DEEPER -> slideInHorizontally(tween(MS, easing = ease)) { it }
        Kind.BACK -> slideInHorizontally(tween(MS, easing = ease)) { -(it * BEHIND).toInt() }
        Kind.THROUGH -> fadeIn(tween(TAB_MS)) + slideInVertically(tween(TAB_MS, easing = ease)) { lift }
    }

    fun exit(k: Kind): ExitTransition = if (chaosApp) Old.exit(k) else when (k) {
        Kind.DEEPER -> slideOutHorizontally(tween(MS, easing = ease)) { -(it * BEHIND).toInt() }
        Kind.BACK -> slideOutHorizontally(tween(MS, easing = ease)) { it }
        // The old tab goes at once (the prototype swaps it); a very short fade so it never flashes.
        Kind.THROUGH -> fadeOut(tween(60))
    }

    // Going back, the screen that leaves stays on top while it slides away.
    fun transform(k: Kind): ContentTransform =
        ContentTransform(enter(k), exit(k), targetContentZIndex = if (k == Kind.BACK) -1f else 1f, sizeTransform = null)
    // No size animation (sizeTransform = null, owner 16 November 2026: going back from a chat "bounced" Messages): the screen
    // always has the room it is given. With one, it kept its old, taller size for a moment while the bottom bar came
    // back, so it was drawn centred, too high, and then slid down.

    /** Gen Z chaos moves as 2.312 did ("like Signal", owner 12 November 2026; Chaos.kt). */
    private object Old {
        const val MS = 250
        const val OUT_MS = 90
        private val ease = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
        fun enter(k: Kind): EnterTransition = when (k) {
            Kind.DEEPER -> slideInHorizontally(tween(MS, easing = ease)) { it / 4 } + fadeIn(tween(MS, easing = ease))
            Kind.BACK -> slideInHorizontally(tween(MS, easing = ease)) { -it / 10 } + fadeIn(tween(MS, easing = ease))
            Kind.THROUGH -> fadeIn(tween(MS - OUT_MS, delayMillis = OUT_MS, easing = ease)) +
                androidx.compose.animation.scaleIn(tween(MS - OUT_MS, delayMillis = OUT_MS, easing = ease), initialScale = 0.92f)
        }
        fun exit(k: Kind): ExitTransition = when (k) {
            Kind.DEEPER -> slideOutHorizontally(tween(MS, easing = ease)) { -it / 10 } + fadeOut(tween(MS / 2))
            Kind.BACK -> slideOutHorizontally(tween(MS, easing = ease)) { it / 4 } + fadeOut(tween(MS / 2))
            Kind.THROUGH -> fadeOut(tween(OUT_MS))
        }
    }
}
