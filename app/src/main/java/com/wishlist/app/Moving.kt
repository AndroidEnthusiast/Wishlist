package com.wishlist.app

import androidx.compose.animation.AnimatedVisibilityScope
import androidx.compose.animation.EnterExitState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

/*
 * Screens moving (design reset part 6, owner 4 December 2026; Motion.kt has the numbers): [Moving] for the places
 * inside a screen that aren't routes (the open chat, a friend's page and lists, an exchange, Profile's and App
 * settings' pages), [MovingLayer] for every screen while it moves (the routes in AppScreen.kt use it too): the dim of
 * the screen behind and the soft shadow on the left edge of the one sliding in. Back follows the finger ([Back]).
 */

/** Going back from a place: the state it goes back to ([to]) and what makes it so ([go]). */
class Back<S>(val to: S, val go: () -> Unit)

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
