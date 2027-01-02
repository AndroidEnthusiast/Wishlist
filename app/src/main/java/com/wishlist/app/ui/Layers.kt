package com.wishlist.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.wishlist.app.animationsOff

import com.wishlist.app.tr
import kotlinx.coroutines.launch

/*
 * Everything that lies over a screen (menus, sheets, questions, full pages over the page) is drawn here, in the app's own window, in the
 * order it was opened; Back closes the top one first.
 */

@Stable
class Layers {
    internal class One(val draw: @Composable () -> Unit)
    internal val list = mutableStateListOf<One>()
    /** How many layers want the screen behind them blurred (holding a wish). */
    internal var blurs by androidx.compose.runtime.mutableIntStateOf(0)
}

val LocalLayers = staticCompositionLocalOf<Layers?> { null }

/** Draws [content] over the whole app for as long as this is on screen. */
@Composable
fun Over(content: @Composable () -> Unit) {
    val layers = LocalLayers.current
    val now by rememberUpdatedState(content)
    if (layers == null) { Box(Modifier.fillMaxSize()) { now() }; return }
    DisposableEffect(layers) {
        val one = Layers.One { now() }
        layers.list.add(one)
        onDispose { layers.list.remove(one) }
    }
}

/** The place where the layers show: around the whole app. */
@Composable
fun LayerHost(layers: Layers, content: @Composable () -> Unit) {
    androidx.compose.runtime.CompositionLocalProvider(LocalLayers provides layers) {
        Box(Modifier.fillMaxSize()) {
            val soft by androidx.compose.animation.core.animateDpAsState(if (layers.blurs > 0) 16.dp else 0.dp, tween(220), label = "blur")
            Box(Modifier.fillMaxSize().then(if (soft > 0.dp) Modifier.blur(soft) else Modifier).then(if (layers.list.isEmpty()) Modifier else Modifier.clearAndSetSemantics {})) { content() }
            layers.list.toList().forEach { one -> key(one) { one.draw() } }
        }
    }
}

internal val rise = CubicBezierEasing(0.32f, 0.72f, 0f, 1f)

/** What a sheet's own content can do: [close] slides it away first. */
@Stable
class SheetState(internal val leave: () -> Unit) {
    /** Something typed is not saved yet: a tap outside, a swipe down and Back ask first. */
    var unsaved by mutableStateOf(false)
    internal var asking by mutableStateOf(false)
    fun close() = leave()
    internal fun tryClose() { if (unsaved) asking = true else leave() }
}

val LocalSheet = staticCompositionLocalOf<SheetState?> { null }

/**
 * A panel from the bottom for filling something in or looking at something (owner, 1 January 2027: menus unfold, sheets
 * are for the rest). A swipe down, a tap outside or Back closes it; with something typed it asks first.
 */
@Composable
fun Sheet(onClose: () -> Unit, title: String? = null, full: Boolean = false, pinned: (@Composable ColumnScope.(SheetState) -> Unit)? = null, content: @Composable ColumnScope.(SheetState) -> Unit) = Over {
    val k = ink
    val still = animationsOff(LocalContext.current)
    val up = remember { Animatable(if (still) 0f else 1f) }
    var tall by remember { mutableStateOf(1) }
    val scope = rememberCoroutineScope()
    val done by rememberUpdatedState(onClose)
    var going by remember { mutableStateOf(false) }
    val st = remember { SheetState { if (!going) { going = true; scope.launch { up.animateTo(1f, tween(if (still) 0 else 260, easing = rise)); done() } } } }
    LaunchedEffect(Unit) { up.animateTo(0f, tween(if (still) 0 else 380, easing = rise)) }
    BackHandler { st.tryClose() }
    fun settle(v: Float) = scope.launch {
        if (up.value > 0.25f || v > 1400f) { if (st.unsaved) { up.animateTo(0f); st.asking = true } else st.close() } else up.animateTo(0f, tween(200))
    }
    val pull = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (up.value <= 0f || available.y >= 0f) return Offset.Zero
                scope.launch { up.snapTo((up.value + available.y / tall).coerceAtLeast(0f)) }
                return available
            }
            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (available.y <= 0f || source != NestedScrollSource.UserInput) return Offset.Zero
                scope.launch { up.snapTo((up.value + available.y / tall).coerceIn(0f, 1f)) }
                return available
            }
            override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                if (up.value > 0f) { settle(available.y); return available }
                return androidx.compose.ui.unit.Velocity.Zero
            }
        }
    }
    val drag = rememberDraggableState { dy -> scope.launch { up.snapTo((up.value + dy / tall).coerceIn(0f, 1f)) } }
    Box(Modifier.fillMaxSize()) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = 1f - up.value }.background(Color.Black.copy(alpha = 0.46f))
            .semantics { onClick(tr("Close")) { st.tryClose(); true } }
            .pointerInput(Unit) { detectTapGestures { st.tryClose() } })
        BoxWithConstraints(Modifier.fillMaxSize().imePadding(), contentAlignment = Alignment.BottomCenter) {
            val room = maxHeight
            val shape = RoundedCornerShape(topStart = if (k.chaos) 22.dp else 32.dp, topEnd = if (k.chaos) 22.dp else 32.dp)
            Column(
                Modifier.widthIn(max = 560.dp).fillMaxWidth().then(if (full) Modifier.height(room * 0.93f) else Modifier.heightIn(max = room * 0.93f))
                    .onSizeChanged { tall = it.height.coerceAtLeast(1) }
                    .graphicsLayer { translationY = up.value * size.height }
                    .clip(shape).background(k.card).then(if (k.chaos) Modifier.insideLine(4.dp, k.ink, shape) else Modifier)
                    .pointerInput(Unit) { detectTapGestures { } }
                    .semantics { paneTitle = title ?: tr("Options") }
                    .draggable(drag, Orientation.Vertical, onDragStopped = { settle(it) })
                    .nestedScroll(pull)
                    .windowInsetsPadding(WindowInsets.navigationBars)
            ) {
                Box(Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 12.dp), contentAlignment = Alignment.Center) {
                    Box(Modifier.size(if (k.chaos) 44.dp else 36.dp, if (k.chaos) 6.dp else 4.dp).clip(CircleShape).background(if (k.chaos) k.ink else k.edge.copy(alpha = 0.6f)))
                }
                androidx.compose.runtime.CompositionLocalProvider(LocalSheet provides st) {
                    Column(Modifier.weight(1f, fill = false).fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 22.dp).padding(bottom = if (pinned == null) 20.dp else 8.dp)) {
                        if (title != null) Title(title, Modifier.padding(bottom = 8.dp), size = 24f)
                        content(st)
                    }
                    if (pinned != null) Column(Modifier.fillMaxWidth().padding(start = 22.dp, end = 22.dp, top = 6.dp, bottom = 18.dp)) { pinned(st) }
                }
            }
        }
        if (st.asking) Ask(
            tr("Stop without saving?"), tr("What you typed will be gone."), tr("Stop without saving"), no = tr("Keep going"),
            onNo = { st.asking = false }
        ) { st.asking = false; st.close() }
    }
}

/** A whole page that comes up over the one you are on (editing a wish, moving a photo). Back closes it by [onBack]. */
@Composable
fun PageOver(onBack: () -> Unit, content: @Composable () -> Unit) = Over {
    val k = ink
    val still = animationsOff(LocalContext.current)
    val up = remember { Animatable(if (still) 0f else 1f) }
    LaunchedEffect(Unit) { up.animateTo(0f, tween(if (still) 0 else 340, easing = rise)) }
    BackHandler { onBack() }
    Box(Modifier.fillMaxSize().graphicsLayer { translationY = up.value * size.height }.backdrop(k).pointerInput(Unit) { detectTapGestures { } }) { content() }
}
