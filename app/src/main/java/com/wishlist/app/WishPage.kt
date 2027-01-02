package com.wishlist.app

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImagePainter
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
            LocalWishDeco provides o.src.deco,
            LocalLover provides o.src.lover
        ) {
            if (NewApp.on) com.wishlist.app.ui.WishBody(w, o.src, model, snack, rise = { (1f - t.value) * 24f * density })
            else WishPageBody(w, o.src, model, snack, rise = { (1f - t.value) * 24f * density })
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
 * The big photo at the top (390 dp, the wish's photo surface): a grey shimmer while it loads, the gift when there is
 * none or it can't be loaded. Tapping it shows it full screen (ImageViewer).
 */
@Composable
internal fun WishPagePhoto(w: Wish, onClose: () -> Unit, top: @Composable () -> Unit) {
    val look = LocalLook.current
    var viewing by remember { mutableStateOf(false) }
    if (viewing) ImageViewer(w, bare = true) { viewing = false }
    val hasPhoto = w.image.isNotEmpty() && !BrokenPhotos.isBroken(w.image)
    Box(
        Modifier.fillMaxWidth().height(390.dp).background(look.photoSurface(w.id))
            .then(if (hasPhoto) Modifier.clickable(onClickLabel = tr("See the photo full screen"), role = Role.Image) { viewing = true } else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (hasPhoto) {
            val (painter, ratio) = rememberWishPhoto(w.image)
            val loading = (painter as? AsyncImagePainter)?.state.let { it is AsyncImagePainter.State.Loading || it is AsyncImagePainter.State.Empty }
            val quiet = look.design == "quiet"
            Image(
                painter, w.label, contentScale = ContentScale.Fit,
                // Quiet: the photo laid over its surface with "multiply", as on the cards (StyledPhotos.kt).
                colorFilter = if (quiet) androidx.compose.ui.graphics.ColorFilter.tint(look.photoSurface(w.id), androidx.compose.ui.graphics.BlendMode.Multiply) else null,
                modifier = Modifier.windowInsetsPadding(WindowInsets.statusBars).padding(horizontal = 28.dp, vertical = 40.dp)
                    .then(if (ratio == null) Modifier.fillMaxSize() else Modifier.aspectRatio(ratio, matchHeightConstraintsFirst = true))
                    .clip(Squircle(12.dp))
            )
            if (loading) Box(Modifier.fillMaxSize().padding(horizontal = 60.dp, vertical = 70.dp).clip(Squircle(16.dp)).shimmer())
        } else PlaceholderIcon("gift", 96.dp, look.photoInk)
        // ⌄ closes (top left); the heart and ⋮ on your own wish (top right).
        Row(
            Modifier.align(Alignment.TopStart).fillMaxWidth().windowInsetsPadding(WindowInsets.statusBars).padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PhotoDisc(AppIcons.ArrowDropDown, tr("Close"), onClose)
            Box(Modifier.weight(1f))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) { top() }
        }
        // The grey "Sold out" label on the photo, as on the cards (6 December 2026, SoldOut.kt).
        if (w.soldOut) SoldOutLabel(Modifier.align(Alignment.BottomEnd).padding(16.dp))
    }
}

/** A round white button on the photo (44 dp), as in the prototype. */
@Composable
internal fun PhotoDisc(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, onClick: () -> Unit) {
    Box(
        Modifier.size(44.dp).clip(CircleShape).background(Color.White.copy(alpha = 0.9f))
            .clickable(onClickLabel = null, role = Role.Button, onClick = onClick)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center
    ) { Icon(icon, null, tint = Color(0xFF1B1B1F), modifier = Modifier.size(22.dp)) }
}

/**
 * Waiting (designs/reset/SPEC.md): grey shapes with a light band sweeping across every 1.1 s, never a spinner or a
 * blank. Still grey with the phone's "Remove animations".
 */
fun Modifier.shimmer(): Modifier = composed {
    val ctx = LocalContext.current
    val base = androidx.compose.material3.MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
    // Still in picture checks (StillSpinners), as the spinners: an endless shimmer never lets a picture be taken.
    if (StillSpinners.on || remember { animationsOff(ctx) }) return@composed background(base)
    val x by rememberInfiniteTransition(label = "shimmer").animateFloat(
        -0.5f, 1.5f, infiniteRepeatable(tween(1100, easing = LinearEasing)), label = "band"
    )
    background(base).drawWithContent {
        drawContent()
        val band = size.width * 0.5f
        val at = size.width * x
        drawRect(Brush.linearGradient(
            listOf(Color.Transparent, Color.White.copy(alpha = 0.45f), Color.Transparent),
            start = Offset(at - band, 0f), end = Offset(at, 0f)
        ))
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
