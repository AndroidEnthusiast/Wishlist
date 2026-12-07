package com.wishlist.app

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.draw
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/*
 * Wish cards that move to where they go (owner, 25 November 2026: "animations that show clearly the user is doing
 * something", and "similar effects should be the same"; docs/decisions/look.md, last section). One family each:
 *  - leaving: the card shrinks and flies to the Home icon in the bottom bar when moved to another list;
 *  - a copy peels off: Copy and Add to my wishlist lift a copy off the card, which flies to the Home icon (the
 *    original stays);
 *  - arriving: a new wish (saved, imported, made from a screenshot, added from a friend's list, copied) drops into
 *    its place in the list.
 * A card is drawn into its own layer ([motionCard]), so the flight shows a real picture of it, drawn above the
 * screen ([FlightLayer]) while the list underneath has already changed. Kept in the app frame's state holder
 * ([LocalCardMotion], AppScreen.kt), not in a global object. "Remove animations": nothing flies, it just happens.
 * Deleting (design reset part 6, the prototype; replaces "no animation" of 27 November 2026): the card fades out and
 * shrinks to 82 % in 300 ms where it is, then the others close the gap ([leave]); Undo drops it back in like a new
 * wish, with the blue ring ([arriveAgain]).
 */

/** One card in flight to the Home icon. [peel]: a copy lifts first. */
@Stable
class Flight(
    val id: Long, val image: ImageBitmap, val from: Rect, val to: Rect, val peel: Boolean,
    // What changes the data once the card is at Home (a move waits for it, so the list doesn't jump underneath).
    val onLand: (() -> Unit)? = null
)

@Stable
class CardMotion(private val scope: CoroutineScope, private val off: () -> Boolean) {
    internal val layers = HashMap<Long, Snapper>()
    internal val bounds = HashMap<Long, Rect>()
    internal var homeAt: Rect? = null

    var flights by mutableStateOf(listOf<Flight>())
        private set
    /** Goes up when something lands on the Home icon, which gives a small bounce. */
    var homeBounce by mutableIntStateOf(0)
        private set
    /** Cards already seen on this run, so a card that scrolls back into sight doesn't arrive again. */
    private val seen = HashSet<Long>()
    private var batchAt = 0L
    private var batchN = 0
    /** Cards kept invisible while they fly to Home (a move). */
    var hidden by mutableStateOf(setOf<Long>())
        private set

    /**
     * The cards [ids] fly to the Home icon; [peel]: a copy lifts off and the card stays. A copy changes the data at
     * once ([then]); a move when the card reaches Home.
     */
    fun fly(ids: Collection<Long>, peel: Boolean = false, then: () -> Unit) {
        if (off()) { then(); return }
        scope.launch {
            val made = ids.mapNotNull { id ->
                val layer = layers[id] ?: return@mapNotNull null
                val from = bounds[id] ?: return@mapNotNull null
                val to = homeAt ?: return@mapNotNull null
                val image = try { layer.snap() } catch (e: Exception) {
                    // No picture (a card off screen, a phone that can't): it simply happens without a flight.
                    if (e is kotlinx.coroutines.CancellationException) throw e
                    null
                } ?: return@mapNotNull null
                Flight(id, image, from, to, peel = peel)
            }
            if (peel || made.isEmpty()) {
                then()
                if (made.isEmpty()) return@launch
                flights = flights + made
                return@launch
            }
            // Moved: its place stays until it reaches the Home icon (no jump underneath). A move can take a moment
            // online: the moving cards stay hidden while they fly (and a little after), so they are never on screen
            // twice; if the move fails they simply show again.
            hidden = hidden + made.map { it.id }
            var moved = false
            val go = { if (!moved) { moved = true; then() } }
            flights = flights + made.map { Flight(it.id, it.image, it.from, it.to, peel = false, onLand = go) }
        }
    }

    /** Cards fading out and shrinking where they are (deleted), with how far they are (0 to 1). */
    internal val leaving = androidx.compose.runtime.mutableStateMapOf<Long, Animatable<Float, androidx.compose.animation.core.AnimationVector1D>>()
    /** Cards that drop in again (Undo), even though they aren't new. */
    private val again = HashSet<Long>()

    /** The cards [ids] fade out and shrink to 82 % (300 ms), then [then] takes them away and the others close up. */
    fun leave(ids: Collection<Long>, then: () -> Unit) {
        val here = ids.filter { it in layers }
        if (off() || here.isEmpty()) { then(); return }
        val t = Animatable(0f)
        here.forEach { leaving[it] = t }
        scope.launch {
            try { t.animateTo(1f, tween(300, easing = FastOutSlowInEasing)) } finally {
                then()
                here.forEach { if (leaving[it] === t) leaving.remove(it) }
            }
        }
    }

    /** The cards [ids] drop into their places again when they show (Undo). */
    fun arriveAgain(ids: Collection<Long>) {
        if (off()) return
        again.addAll(ids)
    }

    /**
     * Whether card [id] is new and should drop into its place, and after how long. A wish's id is the moment it was
     * made, so one made in the last minute is new wherever it was made (the form, an import, a screenshot, Add
     * to my wishlist, a copy), all with the same animation. New cards that show together arrive one by one, 90 ms
     * apart (an import), at most about a second in all. Null: not new, or already seen.
     */
    internal fun claimArrival(id: Long, now: Long = System.currentTimeMillis()): Int? {
        if (again.remove(id)) return 0
        if (!seen.add(id) || off()) return null
        if (now - id !in 0L..60_000L) return null
        if (now - batchAt > 250L) { batchAt = now; batchN = 0 }
        return (batchN++ * 90).coerceAtMost(900)
    }

    internal fun landed(f: Flight) {
        flights = flights - f
        f.onLand?.invoke()
        homeBounce++
        // A move can take a moment online: the card stays hidden a little longer; if it failed, it shows again.
        if (!f.peel) scope.launch { delay(1500); hidden = hidden - f.id }
    }
}

val LocalCardMotion = androidx.compose.runtime.staticCompositionLocalOf<CardMotion?> { null }

@Composable
fun rememberCardMotion(): CardMotion {
    val ctx = LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    return remember { CardMotion(scope) { animationsOff(ctx) } }
}

/**
 * A wish card that can fly and arrive: it is drawn into its own layer (for the picture in flight), says where it is,
 * hides while it is being moved, and drops into its place when it is new.
 */
fun Modifier.motionCard(id: Long): Modifier = composed {
    val m = LocalCardMotion.current ?: return@composed this
    val snapper = remember { Snapper() }
    androidx.compose.runtime.DisposableEffect(id) {
        m.layers[id] = snapper
        onDispose { if (m.layers[id] === snapper) { m.layers.remove(id); m.bounds.remove(id) } }
    }
    // Arriving (design reset part 6, the prototype): it drops in from 28 dp above at 90 %, 560 ms with a little
    // overshoot, and a blue ring pulses round it once (1.6 s).
    val wait = remember(id) { m.claimArrival(id) }
    val t = remember(id) { Animatable(if (wait != null) 0f else 1f) }
    // Gen Z chaos arrives as 2.312 did (Chaos.kt): from a little above, a little bigger, settling with a spring; no ring.
    val old = LocalLook.current.design == "chaos"
    val ring = remember(id) { Animatable(if (wait != null && !old) 0f else 1f) }
    if (wait != null) LaunchedEffect(id) {
        if (wait > 0) delay(wait.toLong())
        if (old) { t.animateTo(1f, androidx.compose.animation.core.spring(dampingRatio = 0.62f, stiffness = androidx.compose.animation.core.Spring.StiffnessLow)); return@LaunchedEffect }
        launch { ring.animateTo(1f, tween(1600, easing = androidx.compose.animation.core.LinearEasing)) }
        t.animateTo(1f, tween(560, easing = ArriveEase))
    }
    val gone = id in m.hidden
    val leave = m.leaving[id]
    // While the view morphs (ListMorph.kt), only the new view's card says where it is.
    val leaving = rememberLeaving()
    this.onGloballyPositioned { if (!leaving()) m.bounds[id] = it.boundsInRoot() }
        .graphicsLayer {
            val p = t.value
            val l = leave?.value ?: 0f
            alpha = if (gone) 0f else p.coerceIn(0f, 1f) * (1f - l)
            translationY = (1f - p) * (if (old) -40f else -28f) * density
            val s = if (old) 1f + (1f - p) * 0.08f else (0.9f + 0.1f * p) * (1f - 0.18f * l)
            scaleX = s; scaleY = s
        }
        .drawWithContent {
            snapper.draw(this)
            // The ring: 4 dp of blue (#0A6CFF at 45 %) at a fifth of the way, fading to nothing.
            val r = ring.value
            if (r < 1f) {
                val k = if (r < 0.2f) r / 0.2f else (1f - r) / 0.8f
                if (k > 0f) {
                    val w = 4.dp.toPx() * k
                    drawRoundRect(
                        Color(0xFF0A6CFF).copy(alpha = 0.45f * k), topLeft = Offset(-w / 2f, -w / 2f),
                        size = androidx.compose.ui.geometry.Size(size.width + w, size.height + w),
                        cornerRadius = androidx.compose.ui.geometry.CornerRadius(20.dp.toPx() + w / 2f), style = Stroke(w)
                    )
                }
            }
        }
}

/**
 * Takes a picture of a card when asked ([snap]): on its next drawing it is drawn into a recording, which becomes the
 * picture and is drawn on screen as usual. Only then, so cards cost nothing extra otherwise.
 */
@Stable
internal class Snapper {
    private var want by mutableStateOf(false)
    private var result: kotlinx.coroutines.CompletableDeferred<ImageBitmap?>? = null

    suspend fun snap(): ImageBitmap? {
        val d = kotlinx.coroutines.CompletableDeferred<ImageBitmap?>()
        result = d
        want = true
        return kotlinx.coroutines.withTimeoutOrNull(400) { d.await() }
    }

    fun draw(scope: androidx.compose.ui.graphics.drawscope.ContentDrawScope) = with(scope) {
        val r = result
        if (!want || r == null) { drawContent(); return@with }
        val w = size.width.toInt()
        val h = size.height.toInt()
        if (w <= 0 || h <= 0) { drawContent(); r.complete(null); return@with }
        val picture = android.graphics.Picture()
        val canvas = androidx.compose.ui.graphics.Canvas(picture.beginRecording(w, h))
        draw(this, layoutDirection, canvas, size) { this@with.drawContent() }
        picture.endRecording()
        drawIntoCanvas { it.nativeCanvas.drawPicture(picture) }
        result = null
        // A picture of what was just drawn (photos included); an older phone that can't makes no flight.
        val bmp = try {
            if (android.os.Build.VERSION.SDK_INT >= 28) android.graphics.Bitmap.createBitmap(picture)
            else android.graphics.Bitmap.createBitmap(w, h, android.graphics.Bitmap.Config.ARGB_8888).also { android.graphics.Canvas(it).drawPicture(picture) }
        } catch (e: RuntimeException) {
            if (e is IllegalStateException || e is IllegalArgumentException || e is UnsupportedOperationException) null else throw e
        }
        r.complete(bmp?.asImageBitmap())
        // Asked once: the next drawing is plain again.
        want = false
    }
}

/** The prototype's cubic-bezier(.2,.9,.3,1.15): a little overshoot as it lands. */
internal val ArriveEase = androidx.compose.animation.core.CubicBezierEasing(0.2f, 0.9f, 0.3f, 1.15f)

/** Where the Home icon of the bottom bar is (moved and copied wishes fly to it). */
fun Modifier.motionHome(): Modifier = composed {
    val m = LocalCardMotion.current ?: return@composed this
    onGloballyPositioned { m.homeAt = it.boundsInRoot() }
}

/** The Home icon's small bounce when something lands on it. */
fun Modifier.homeBounce(): Modifier = composed {
    val m = LocalCardMotion.current ?: return@composed this
    val n = m.homeBounce
    val s = remember { Animatable(1f) }
    LaunchedEffect(n) {
        if (n == 0) return@LaunchedEffect
        s.snapTo(1.22f)
        s.animateTo(1f, spring(dampingRatio = 0.35f, stiffness = Spring.StiffnessMedium))
    }
    graphicsLayer { scaleX = s.value; scaleY = s.value }
}

/** Above every screen: the cards in flight (they never take taps). */
@Composable
fun FlightLayer(m: CardMotion) {
    m.flights.forEach { f -> key(f) { FlightView(f) { m.landed(f) } } }
}

@Composable
private fun FlightView(f: Flight, onDone: () -> Unit) {
    val t = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        t.animateTo(1f, tween(if (f.peel) 680 else 560, easing = FastOutSlowInEasing))
        onDone()
    }
    Canvas(Modifier.fillMaxSize()) { drawFlight(f, t.value) }
}
