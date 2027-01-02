package com.wishlist.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

/*
 * A wish's own page (design reset, part 2; owner 4 December 2026, docs/decisions/look.md, designs/reset/SPEC.md):
 * over everything, the bottom bar too. It grows out of the tapped card (a clip from the card's bounds with 20 dp
 * corners to the whole screen, 420 ms, cubic-bezier(.2,.8,.2,1); it fades from 50% to 100% and its words rise 24 dp)
 * and ⌄ or Back shrinks it back into that card. The words and buttons: WishPageBody.kt; the state: WishPageModel.kt.
 */

private val Grow = CubicBezierEasing(0.2f, 0.8f, 0.2f, 1f)
internal const val WISH_PAGE_MS = 420
/**
 * Closing (owner, 4 December 2026, after a screen recording: it shrank fast, then crawled the last bit into the card
 * half see-through, which looked like a delay): 300 ms at an even pace, fading out over its last part so the real
 * card simply shows ("smooth and seamless"). Opening is unchanged.
 */
internal const val WISH_PAGE_CLOSE_MS = 300
private val Shrink = CubicBezierEasing(0.4f, 0f, 0.2f, 1f)

/** How see-through the page is at [t] (1 open, 0 in its card): opening 50 % → 100 %; closing it fades out below 40 %. */
internal fun wishPageAlpha(t: Float, closing: Boolean): Float {
    val open = 0.5f + 0.5f * t
    return if (closing) open * (t / 0.4f).coerceIn(0f, 1f) else open
}
/** The page on screen, for the checks (WishPageTest). */
const val WISH_PAGE_TAG = "wish_page"

/** Above every screen (AppScreen.kt): the open page, if any. Messages show on it too ([snack]). */
@Composable
fun WishPageHost(model: WishPageModel, snack: SnackbarHostState) {
    // Before the page is gone: a message said as it closes must outlive it (it was cancelled with the page).
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val o = model.open ?: return
    val ctx = LocalContext.current
    val off = remember { animationsOff(ctx) }
    val t = remember(o) { Animatable(if (off) 1f else 0f) }
    var rect by remember(o) { mutableStateOf(o.from) }
    var origin by remember { mutableStateOf(Offset.Zero) }
    LaunchedEffect(o) { t.animateTo(1f, tween(WISH_PAGE_MS, easing = Grow)) }
    LaunchedEffect(o, model.closing) {
        if (!model.closing) return@LaunchedEffect
        // Back into the card where it is now (it may have moved a little), else where it was.
        rect = model.target() ?: rect
        if (!off) t.animateTo(0f, tween((WISH_PAGE_CLOSE_MS * t.value).toInt().coerceAtLeast(120), easing = Shrink))
        val say = model.closed()
        if (say != null) scope.launch { snack.showToast(say) }
    }
    // Live: a Co-op or friend's list can change while the page is open; gone from its list, it shrinks back.
    val live = o.src.wish()
    SideEffect { if (live != null) model.last = live }
    LaunchedEffect(o, live == null) { if (live == null) model.wishGone() }
    val w = live ?: model.last ?: return
    // Back follows the finger (design reset part 6): the back swipe shrinks the page towards its card; let go far
    // enough and it closes, otherwise it grows back. Older phones: Back closes it with the whole movement.
    androidx.activity.compose.PredictiveBackHandler(enabled = !model.closing) { progress ->
        rect = model.target() ?: rect
        try {
            progress.collect { e -> if (!off) t.snapTo(1f - 0.5f * e.progress.coerceIn(0f, 1f)) }
            model.close()
        } catch (c: kotlinx.coroutines.CancellationException) {
            scope.launch { t.animateTo(1f, tween(WISH_PAGE_MS / 2, easing = Grow)) }
            throw c
        }
    }
    // Pulling the page down (when it is scrolled to the top) shrinks it towards its card the same way.
    var height by remember { mutableStateOf(1f) }
    val pull = remember(o) { WishPagePull(scope, t, { height }, off) { rect = model.target() ?: rect; model.close() } }
    val corner = with(androidx.compose.ui.platform.LocalDensity.current) { 20.dp.toPx() }
    Box(
        Modifier.fillMaxSize()
            .onGloballyPositioned { origin = it.positionInRoot(); height = it.size.height.toFloat().coerceAtLeast(1f) }
            .graphicsLayer {
                clip = true
                shape = GrowShape(rect?.translate(-origin), t.value, corner)
                alpha = wishPageAlpha(t.value, model.closing)
            }
            // Taps never reach the screen underneath, also while it grows or shrinks.
            .pointerInput(Unit) { detectTapGestures { } }
            .nestedScroll(pull)
            .testTag(WISH_PAGE_TAG)
    ) {
        androidx.compose.runtime.CompositionLocalProvider(
            LocalWishDeco provides o.src.deco
        ) {
            com.wishlist.app.ui.WishBody(w, o.src, model, snack, rise = { (1f - t.value) * 24f * density })
        }
    }
}

/** The clip of the growing page: from the card ([from], 20 dp corners) at [t] = 0 to the whole screen at 1. */
private class GrowShape(private val from: Rect?, private val t: Float, private val corner: Float) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val full = Rect(0f, 0f, size.width, size.height)
        // No card to grow from (it scrolled away): from a little smaller than the screen, in its middle.
        val f = from ?: full.deflate(minOf(size.width, size.height) * 0.08f)
        val r = Rect(
            f.left + (full.left - f.left) * t, f.top + (full.top - f.top) * t,
            f.right + (full.right - f.right) * t, f.bottom + (full.bottom - f.bottom) * t
        )
        val c = corner * (1f - t)
        return Outline.Rounded(RoundRect(r, CornerRadius(c, c)))
    }
}

/**
 * Pulling a wish's page down from its top (design reset part 6): it shrinks towards its card while the finger pulls;
 * let go past halfway (a third of the screen down) or with a flick down and it closes ([close]), otherwise it grows
 * back. Only what the page's own scrolling leaves over is used, so scrolling the page works as before.
 */
internal class WishPagePull(
    private val scope: kotlinx.coroutines.CoroutineScope,
    private val t: Animatable<Float, androidx.compose.animation.core.AnimationVector1D>,
    private val height: () -> Float,
    private val off: Boolean,
    private val close: () -> Unit
) : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
    private var pulled = 0f

    /** How far towards the card: 0 untouched, 1 a third of the screen down (it then closes when let go). */
    private fun progress() = (pulled / (height() / 3f)).coerceIn(0f, 1f)

    private fun follow() { if (!off) scope.launch { t.snapTo(1f - 0.5f * progress()) } }

    override fun onPreScroll(available: Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): Offset {
        // Pushing back up while pulled: the page grows back first.
        if (pulled > 0f && available.y < 0f) {
            val used = maxOf(available.y, -pulled)
            pulled += used
            follow()
            return Offset(0f, used)
        }
        return Offset.Zero
    }

    override fun onPostScroll(consumed: Offset, available: Offset, source: androidx.compose.ui.input.nestedscroll.NestedScrollSource): Offset {
        if (source != androidx.compose.ui.input.nestedscroll.NestedScrollSource.UserInput || available.y <= 0f) return Offset.Zero
        pulled += available.y
        follow()
        return Offset(0f, available.y)
    }

    override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
        if (pulled <= 0f) return androidx.compose.ui.unit.Velocity.Zero
        val done = progress() >= 0.5f || available.y > 2000f
        pulled = 0f
        if (done) close() else if (!off) t.animateTo(1f, tween(WISH_PAGE_MS / 2, easing = Grow))
        return available
    }
}
