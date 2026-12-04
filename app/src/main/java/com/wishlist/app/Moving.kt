package com.wishlist.app

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.SeekableTransitionState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.rememberTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/*
 * Screens moving (design reset part 6, owner 4 December 2026; Motion.kt has the numbers): [Moving] for the places
 * inside a screen that aren't routes (the open chat, a friend's page and lists, an exchange, Profile's and App
 * settings' pages), [MovingLayer] for every screen while it moves (the routes in AppScreen.kt use it too): the dim of
 * the screen behind and the soft shadow on the left edge of the one sliding in. Back follows the finger ([Back]).
 */

/** Going back from a place: the state it goes back to ([to]) and what makes it so ([go]). */
class Back<S>(val to: S, val go: () -> Unit)

/**
 * A place inside a screen that changes without being a route of its own: [content] is drawn for [target], moving like
 * a route would. [depth] says how deep each state is (deeper slides in, shallower slides back, the same depth fades
 * through); [key] says which states count as the same screen (no movement between them). With [back], the phone's
 * Back goes there, and its back swipe drags the screen along (Android 14 and newer; let go past halfway or flick and it
 * finishes, otherwise it springs back; older phones play the slide at once).
 */
@Composable
fun <S> Moving(
    target: S,
    depth: (S) -> Int,
    modifier: Modifier = Modifier,
    key: (S) -> Any? = { it },
    back: Back<S>? = null,
    content: @Composable (S) -> Unit
) {
    // Gen Z chaos moves as 2.312 did (Chaos.kt): no back swipe dragging the screen, no dim or edge shadow.
    if (LocalLook.current.design == "chaos") {
        if (back != null) androidx.activity.compose.BackHandler { back.go() }
        androidx.compose.animation.AnimatedContent(
            target, modifier,
            transitionSpec = { Motion.transform(Motion.kind(depth(initialState), depth(targetState))) },
            contentKey = key,
            label = "moving"
        ) { content(it) }
        return
    }
    val seek = remember { SeekableTransitionState(target) }
    val transition = rememberTransition(seek, label = "moving")
    val latest = rememberUpdatedState(target)
    var dragging by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    // An ordinary change (a tap, a notification) plays the whole movement.
    LaunchedEffect(key(target)) {
        if (!dragging && key(seek.targetState) != key(target)) seek.animateTo(target)
    }
    val b = rememberUpdatedState(back)
    // Stays on while a back is under way: switching it off then would cancel it halfway.
    PredictiveBackHandler(enabled = back != null || dragging) { progress ->
        val to = b.value ?: return@PredictiveBackHandler
        val from = latest.value
        dragging = true
        try {
            progress.collect { e -> seek.seekTo(e.progress.coerceIn(0f, 1f), to.to) }
            // Let go far enough (or the phone's Back without a swipe): finish the movement, then go there.
            seek.animateTo(to.to)
            to.go()
        } catch (c: CancellationException) {
            // Changed your mind: spring back.
            scope.launch { seek.animateTo(from) }
            throw c
        } finally {
            dragging = false
        }
    }
    val kind = Motion.kind(depth(transition.currentState), depth(transition.targetState))
    transition.AnimatedContent(
        modifier,
        transitionSpec = { Motion.transform(Motion.kind(depth(initialState), depth(targetState))) },
        contentKey = key
    ) { s ->
        // The same screen with newer data: draw the newest.
        val now = latest.value
        MovingLayer(kind) { content(if (key(s) == key(now)) now else s) }
    }
}

/**
 * One screen while it moves: dimmed to 94 % while it sits behind a deeper one ([kind] DEEPER, leaving; or BACK,
 * coming back), and a soft shadow on its left edge (-10 dp, 30 dp blur, 10 % black), which only shows while it slides.
 */
@Composable
fun AnimatedVisibilityScope.MovingLayer(kind: Motion.Kind, content: @Composable () -> Unit) {
    if (LocalLook.current.design == "chaos") { content(); return }
    val k = rememberUpdatedState(kind)
    val dim by transition.animateFloat(transitionSpec = { tween(Motion.MS, easing = Motion.ease) }, label = "dim") { st ->
        when {
            st == EnterExitState.PostExit && k.value == Motion.Kind.DEEPER -> 1f
            st == EnterExitState.PreEnter && k.value == Motion.Kind.BACK -> 1f
            else -> 0f
        }
    }
    Box(
        Modifier.fillMaxSize().drawWithContent {
            // The shadow lies just left of the screen: off screen when it rests, seen while it slides.
            val reach = 40.dp.toPx()
            drawRect(
                Brush.horizontalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.10f)), -reach, 0f),
                topLeft = Offset(-reach, 0f), size = Size(reach, size.height)
            )
            drawContent()
            if (dim > 0f) drawRect(Color.Black.copy(alpha = Motion.DIM * dim))
        }
    ) { content() }
}
