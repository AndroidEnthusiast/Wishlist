package com.wishlist.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.wishlist.app.animationsOff
import com.wishlist.app.tr
import kotlinx.coroutines.launch

/** The zoom of a photo on the whole screen: up to 4×, a double tap 2.5×, let go below 1.05× and it springs back. */
object ImageZoom {
    const val MIN = 0.8f
    const val MAX = 4f
    const val DOUBLE_TAP = 2.5f
    const val SETTLE = 1.05f
}

/**
 * A photo on the whole screen, on black: a wish's, a chat's, or ([onSend]) the one you are about to send. Pinch or
 * double tap to zoom, drag to look around, the cross or Back closes it.
 */
@Composable
internal fun FullPhoto(photo: Any, label: String, onClose: () -> Unit, onSend: (() -> Unit)? = null) {
    val scope = rememberCoroutineScope()
    val still = animationsOff(LocalContext.current)
    val shown = remember { Animatable(if (still) 1f else 0f) }
    LaunchedEffect(Unit) { shown.animateTo(1f, tween(260)) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var box by remember { mutableStateOf(IntSize.Zero) }

    // A zoomed photo can be moved only as far as its edges.
    fun clamp(o: Offset, s: Float): Offset {
        val x = (box.width * (s - 1f) / 2f).coerceAtLeast(0f); val y = (box.height * (s - 1f) / 2f).coerceAtLeast(0f)
        return Offset(o.x.coerceIn(-x, x), o.y.coerceIn(-y, y))
    }
    fun settle() {
        if (scale >= ImageZoom.SETTLE || scale == 1f) return
        val s0 = scale; val o0 = offset
        scope.launch { animate(0f, 1f, animationSpec = spring(dampingRatio = 0.8f)) { t, _ -> scale = s0 + (1f - s0) * t; offset = o0 * (1f - t) } }
    }

    Dialog(onClose, DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = shown.value }.background(Color.Black)) {
            AsyncImage(
                model = photo, contentDescription = label, contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(vertical = 72.dp).onSizeChanged { box = it }
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { tap ->
                            if (scale > 1f) { scale = 1f; offset = Offset.Zero } else {
                                // Zoom in on the spot that was tapped.
                                scale = ImageZoom.DOUBLE_TAP
                                offset = clamp((Offset(box.width / 2f, box.height / 2f) - tap) * 1.5f, scale)
                            }
                        })
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(ImageZoom.MIN, ImageZoom.MAX)
                            offset = if (scale <= 1f) Offset.Zero else clamp(offset + pan, scale)
                        }
                    }
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do { val e = awaitPointerEvent(PointerEventPass.Final) } while (e.changes.any { it.pressed })
                            settle()
                        }
                    }
                    .graphicsLayer { scaleX = scale; scaleY = scale; translationX = offset.x; translationY = offset.y }
            )
            Box(
                Modifier.align(Alignment.TopStart).statusBarsPadding().padding(8.dp).size(48.dp).clip(CircleShape)
                    .background(Color.White.copy(alpha = 0.16f)).tap(label = tr("Close")) { onClose() },
                contentAlignment = Alignment.Center
            ) { Pic(Icons.close, size = 24.dp, tint = Color.White) }
            if (onSend != null) Row(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth().navigationBarsPadding().padding(16.dp), horizontalArrangement = Arrangement.End
            ) {
                Row(
                    Modifier.clip(RoundedCornerShape(50)).background(Color.White).tap(label = tr("Send")) { onSend() }.padding(horizontal = 24.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) { Words(tr("Send"), size = 16f, weight = W7, color = Color.Black); Pic(Icons.send, size = 20.dp, tint = Color.Black) }
            }
        }
    }
}
