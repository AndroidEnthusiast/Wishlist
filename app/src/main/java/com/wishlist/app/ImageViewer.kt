package com.wishlist.app

import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.ui.input.pointer.PointerEventPass
import coil.compose.AsyncImage
import kotlinx.coroutines.launch

/**
 * The picture of a wish over the whole screen, on a dark background: pinch or double-tap to zoom in, drag to look
 * around, X or Back to close. At the bottom the name and "View in shop", so you can go on to buy it; not from a
 * wish's own page ([bare]), which has both already.
 * As in the design reset (owner, 4 December 2026; designs/reset/SPEC.md "Photo full screen"): it fades in on black
 * (260 ms), zooms up to 4×, a double tap toggles 2.5×, and let go below 1.05× it springs back to 1×.
 */
@Composable
fun ImageViewer(w: Wish, bare: Boolean = false, onClose: () -> Unit) {
    val ui = LocalUriHandler.current
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    // Gen Z chaos: no fade in, as 2.312 (Chaos.kt).
    val shown = remember { androidx.compose.animation.core.Animatable(if (animationsOff(ctx) || chaosApp) 1f else 0f) }
    androidx.compose.runtime.LaunchedEffect(Unit) { shown.animateTo(1f, androidx.compose.animation.core.tween(260)) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var box by remember { mutableStateOf(IntSize.Zero) }

    // Let go just above (or below) 1×: back to 1× with a spring.
    fun settle() {
        if (chaosApp) return
        if (scale >= ImageZoom.SETTLE || scale == 1f) return
        val s0 = scale; val o0 = offset
        scope.launch {
            androidx.compose.animation.core.animate(0f, 1f, animationSpec = androidx.compose.animation.core.spring(dampingRatio = 0.8f)) { t, _ ->
                scale = s0 + (1f - s0) * t; offset = o0 * (1f - t)
            }
        }
    }

    // A zoomed picture can be moved only as far as its edges.
    fun clamp(o: Offset, s: Float): Offset {
        val maxX = box.width * (s - 1f) / 2f
        val maxY = box.height * (s - 1f) / 2f
        return Offset(o.x.coerceIn(-maxX, maxX), o.y.coerceIn(-maxY, maxY))
    }

    Dialog(
        onDismissRequest = onClose,
        properties = DialogProperties(usePlatformDefaultWidth = false, decorFitsSystemWindows = false)
    ) {
        Box(Modifier.fillMaxSize().graphicsLayer { alpha = shown.value }.background(Color.Black.copy(alpha = 0.94f))) {
            AsyncImage(
                model = w.image, contentDescription = w.label, contentScale = ContentScale.Fit,
                modifier = Modifier.fillMaxSize().padding(vertical = 72.dp)
                    .onSizeChanged { box = it }
                    .pointerInput(Unit) {
                        detectTapGestures(onDoubleTap = { tap ->
                            if (scale > 1f) {
                                scale = 1f; offset = Offset.Zero
                            } else {
                                // Zoom in on the spot that was tapped.
                                scale = ImageZoom.DOUBLE_TAP
                                offset = clamp((Offset(box.width / 2f, box.height / 2f) - tap) * 1.5f, scale)
                            }
                        })
                    }
                    .pointerInput(Unit) {
                        detectTransformGestures { _, pan, zoom, _ ->
                            scale = (scale * zoom).coerceIn(if (chaosApp) 1f else ImageZoom.MIN, if (chaosApp) 5f else ImageZoom.MAX)
                            offset = if (scale <= 1f) Offset.Zero else clamp(offset + pan, scale)
                        }
                    }
                    // The fingers are lifted: settle back to 1× when only just zoomed.
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            do { val e = awaitPointerEvent(PointerEventPass.Final) } while (e.changes.any { it.pressed })
                            settle()
                        }
                    }
                    .graphicsLayer {
                        scaleX = scale; scaleY = scale
                        translationX = offset.x; translationY = offset.y
                    }
            )
            IconButton(
                onClick = onClose,
                modifier = Modifier.align(Alignment.TopStart).windowInsetsPadding(WindowInsets.statusBars).padding(8.dp)
                    .clip(CircleShape).background(Color.White.copy(alpha = 0.15f))
            ) { Icon(AppIcons.Close, tr("Close"), tint = Color.White, modifier = Modifier.size(24.dp)) }
            if (!bare) Column(
                Modifier.align(Alignment.BottomCenter).fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.navigationBars).padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    w.label, color = Color.White, style = MaterialTheme.typography.titleMedium,
                    maxLines = 2, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center
                )
                if (w.url.isNotBlank()) {
                    Button(onClick = { try { ui.openUri(w.url) } catch (e: Exception) { } }) { Text(tr("View in shop")) }
                }
            }
        }
    }
}

/** The photo's zoom (designs/reset/SPEC.md): up to 4×, a double tap 2.5×, let go below 1.05× and it springs back. */
object ImageZoom {
    const val MIN = 0.8f
    const val MAX = 4f
    const val DOUBLE_TAP = 2.5f
    const val SETTLE = 1.05f
}
