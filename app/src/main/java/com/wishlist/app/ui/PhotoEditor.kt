package com.wishlist.app.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.wishlist.app.*
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Matrix
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathFillType
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

/** What the photo is for: it decides the frame. */
enum class PhotoFor { WISH, COVER, ME, LOGO }

/**
 * Where the photo lies behind its frame, all in parts of the frame, so the preview and the saved photo agree:
 * [zoom] 1 fills the frame, [x] and [y] move it, [turn] is 0, 90, 180 or 270.
 */
@Immutable
internal data class Placed(val turn: Int = 0, val shape: Int = 0, val zoom: Float = 1f, val x: Float = 0f, val y: Float = 0f)

/** The frame's width and height (only the proportions count). */
internal fun frameOf(kind: PhotoFor, shape: Int): Size = when (kind) {
    PhotoFor.COVER -> Size(300f, 158f)
    PhotoFor.ME, PhotoFor.LOGO -> Size(272f, 272f)
    PhotoFor.WISH -> when (shape) { 1 -> Size(288f, 288f); 2 -> Size(300f, 200f); else -> Size(222f, 300f) }
}

/** The turned photo's size at zoom 1: just big enough to fill [f]. */
internal fun filling(w: Float, h: Float, turn: Int, f: Size): Size {
    val (a, b) = if (turn % 180 == 0) w to h else h to w
    val k = maxOf(f.width / a, f.height / b)
    return Size(a * k, b * k)
}

/** The smallest zoom: a wish may be shown whole, the rest always fills its frame. */
internal fun smallest(kind: PhotoFor, s: Size, f: Size) = if (kind == PhotoFor.WISH) minOf(f.width / s.width, f.height / s.height) else 1f

/** Keeps the photo over its frame: no gaps, except the even ones of a whole photo. */
internal fun Placed.kept(kind: PhotoFor, w: Float, h: Float): Placed {
    val f = frameOf(kind, shape); val s = filling(w, h, turn, f)
    val z = zoom.coerceIn(smallest(kind, s, f), 4f)
    val mx = maxOf(0f, (s.width * z - f.width) / 2); val my = maxOf(0f, (s.height * z - f.height) / 2)
    return copy(zoom = z, x = x.coerceIn(-mx, mx), y = y.coerceIn(-my, my))
}

/**
 * Moving a photo behind its frame: drag it, pinch or slide to zoom, turn it. The same page for a wish, a wishlist's
 * cover and your own photo. [onDone] gets a new file; the photo it came from stays.
 */
@Composable
fun PhotoEditor(src: String, kind: PhotoFor, onCancel: () -> Unit, onDone: (String) -> Unit) = PageOver(onCancel) {
    val ctx = LocalContext.current
    val k = ink
    val scope = rememberCoroutineScope()
    val photo by produceState<Bitmap?>(null, src) { value = openPhoto(src, 1600) }
    var p by remember { mutableStateOf(Placed()) }
    var busy by remember { mutableStateOf(false) }
    var bad by remember { mutableStateOf(false) }
    val b = photo
    fun put(n: Placed) { if (b != null) p = n.kept(kind, b.width.toFloat(), b.height.toFloat()) }
    // Plain behind the photo: what falls away is dimmed, and that would cut through chaos's circles.
    Column(Modifier.fillMaxSize().background(k.page).windowInsetsPadding(WindowInsets.systemBars)) {
        Bar(onCancel, title = when (kind) { PhotoFor.WISH -> tr("Edit photo"); PhotoFor.COVER -> tr("Cover photo"); PhotoFor.ME -> tr("Profile photo"); PhotoFor.LOGO -> tr("Shop logo") }, close = true) {
            val can = p != Placed()
            Words(tr("Reset"), Modifier.tap(enabled = can) { p = Placed() }.heightIn(min = 44.dp).padding(horizontal = 14.dp, vertical = 11.dp), size = 15.5f, weight = W6, color = if (can) k.ink else k.muted.copy(alpha = .5f))
        }
        Stage(b, p, kind, Modifier.weight(1f)) { zoom, move -> put(p.copy(zoom = p.zoom * zoom, x = (p.x + move.x) * 1f, y = p.y + move.y)) }
        Column(Modifier.fillMaxWidth().padding(horizontal = 22.dp).padding(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val f = frameOf(kind, p.shape)
            val low = if (b == null) 1f else smallest(kind, filling(b.width.toFloat(), b.height.toFloat(), p.turn, f), f)
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Name(tr("Zoom"), size = 15f)
                val at = (kotlin.math.ln(p.zoom / low) / kotlin.math.ln(4f / low)).coerceIn(0f, 1f)
                Slider(
                    at, { v -> val z = low * Math.pow((4f / low).toDouble(), v.toDouble()).toFloat(); put(p.copy(zoom = z, x = p.x * z / p.zoom, y = p.y * z / p.zoom)) }, Modifier.weight(1f).semantics { contentDescription = tr("Zoom") },
                    colors = SliderDefaults.colors(thumbColor = if (k.chaos) Loud.hot else k.accent, activeTrackColor = if (k.chaos) Loud.hot else k.accent, inactiveTrackColor = k.line)
                )
            }
            if (kind == PhotoFor.WISH) Segments(listOf(tr("Tall"), tr("Square"), tr("Wide")), p.shape) { put(p.copy(shape = it, zoom = maxOf(1f, p.zoom))) }
            val whole = kind == PhotoFor.WISH && low < 0.999f && kotlin.math.abs(p.zoom - low) < 0.001f
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                BigButton(tr("Turn"), Modifier.weight(1f), Icons.turn, soft = true) { put(p.copy(turn = (p.turn + 90) % 360, x = 0f, y = 0f, zoom = maxOf(1f, p.zoom))) }
                if (kind == PhotoFor.WISH) BigButton(if (whole) tr("Fill the frame") else tr("Whole photo"), Modifier.weight(1f), Icons.whole, soft = true) { put(p.copy(zoom = if (whole) 1f else low, x = 0f, y = 0f)) }
            }
            if (bad) Wrong(tr("Couldn’t use that photo. Try another one."))
            BigButton(tr("Done"), enabled = b != null, busy = busy) {
                busy = true
                scope.launch { val out = cutPhoto(ctx, src, kind, p); busy = false; if (out == null) bad = true else onDone(out) }
            }
        }
    }
}

@Composable
private fun Stage(b: Bitmap?, p: Placed, kind: PhotoFor, modifier: Modifier, onMove: (Float, Offset) -> Unit) {
    val k = ink
    val move by rememberUpdatedState(onMove)
    BoxWithConstraints(modifier.fillMaxWidth().semantics { contentDescription = tr("Your photo. Drag it to move it.") }, contentAlignment = Alignment.Center) {
        if (b == null) { Spinner(); return@BoxWithConstraints }
        val px = with(LocalDensity.current) { 1.dp.toPx() }
        // The frame as big as fits, with room around it to see what falls away.
        val fit = remember(maxWidth, maxHeight) { minOf((maxWidth.value - 56f) / 300f, (maxHeight.value - 36f) / 300f).coerceIn(0.4f, 1.6f) }
        val unit = fit * px
        val img = remember(b) { b.asImageBitmap() }
        val f = frameOf(kind, p.shape)
        Canvas(Modifier.fillMaxSize().pointerInput(unit) { detectTransformGestures { _, pan, zoom, _ -> move(zoom, Offset(pan.x / unit, pan.y / unit)) } }) {
            val s = filling(b.width.toFloat(), b.height.toFloat(), p.turn, f)
            val w = s.width * p.zoom * unit; val h = s.height * p.zoom * unit
            val mid = center + Offset(p.x * unit, p.y * unit)
            val (iw, ih) = if (p.turn % 180 == 0) w to h else h to w
            val fr = Rect(Offset(center.x - f.width * unit / 2, center.y - f.height * unit / 2), Size(f.width * unit, f.height * unit))
            drawRect(Color.White, fr.topLeft, fr.size)
            rotate(p.turn.toFloat(), mid) { drawImage(img, dstOffset = IntOffset((mid.x - iw / 2).toInt(), (mid.y - ih / 2).toInt()), dstSize = IntSize(iw.toInt(), ih.toInt())) }
            val r = if (kind == PhotoFor.ME) fr.width / 2 else 22.dp.toPx()
            val out = Path().apply { fillType = PathFillType.EvenOdd; addRect(Rect(Offset.Zero, size)); addRoundRect(RoundRect(fr, CornerRadius(r))) }
            drawPath(out, k.page.copy(alpha = 0.78f))
            drawRoundRect(if (k.chaos) k.ink else Color.White, fr.topLeft, fr.size, CornerRadius(r), Stroke((if (k.chaos) 4 else 2).dp.toPx()))
        }
    }
}

/** The photo from the phone's own files, at most about [max] pixels on its long side. */
private suspend fun openPhoto(src: String, max: Int): Bitmap? = withContext(Dispatchers.IO) {
    try {
        val path = Uri.parse(src).path ?: return@withContext null
        val o = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(path, o)
        var n = 1
        while (maxOf(o.outWidth, o.outHeight) / (n * 2) >= max) n *= 2
        BitmapFactory.decodeFile(path, BitmapFactory.Options().apply { inSampleSize = n })
    } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; null }
}

/** What is in the frame, as a new photo on this phone. */
internal suspend fun cutPhoto(c: Context, src: String, kind: PhotoFor, p: Placed): String? = withContext(Dispatchers.IO) {
    try {
        val b = openPhoto(src, 2400) ?: return@withContext null
        val f = frameOf(kind, p.shape)
        val s = filling(b.width.toFloat(), b.height.toFloat(), p.turn, f)
        val turned = if (p.turn % 180 == 0) b.width else b.height
        // As sharp as the photo allows, at most 1400 pixels.
        val k = (turned / (s.width * p.zoom)).coerceIn(200f / maxOf(f.width, f.height), 1400f / maxOf(f.width, f.height))
        val out = Bitmap.createBitmap((f.width * k).toInt(), (f.height * k).toInt(), Bitmap.Config.ARGB_8888)
        val m = Matrix().apply {
            postTranslate(-b.width / 2f, -b.height / 2f); postRotate(p.turn.toFloat())
            val z = s.width * p.zoom * k / turned
            postScale(z, z); postTranslate((f.width / 2 + p.x) * k, (f.height / 2 + p.y) * k)
        }
        android.graphics.Canvas(out).apply { drawColor(android.graphics.Color.WHITE); drawBitmap(b, m, android.graphics.Paint(android.graphics.Paint.FILTER_BITMAP_FLAG or android.graphics.Paint.ANTI_ALIAS_FLAG)) }
        val file = File(File(c.filesDir, "images").apply { mkdirs() }, "photo_" + System.currentTimeMillis() + ".jpg")
        FileOutputStream(file).use { out.compress(Bitmap.CompressFormat.JPEG, 90, it) }
        Uri.fromFile(file).toString()
    } catch (e: Exception) { if (e is kotlinx.coroutines.CancellationException) throw e; null } catch (e: OutOfMemoryError) { null }
}

/** Taking or choosing a photo; the copy on this phone comes back in [onPhoto] (null: it couldn't be used). */
class PhotoPick(val take: () -> Unit, val choose: () -> Unit)

@Composable
fun rememberPhotoPick(onPhoto: (String?) -> Unit): PhotoPick {
    val ctx = LocalContext.current
    val scope = rememberCoroutineScope()
    val got by rememberUpdatedState(onPhoto)
    val pick = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { u -> if (u != null) scope.launch { got(ImageStore.import(ctx, u)) } }
    val uri = remember { lazy { androidx.core.content.FileProvider.getUriForFile(ctx, ctx.packageName + ".files", File(File(ctx.cacheDir, "share").apply { mkdirs() }, "photo_camera.jpg")) } }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { ok -> if (ok) scope.launch { got(ImageStore.import(ctx, uri.value)) } }
    return remember { PhotoPick({ try { camera.launch(uri.value) } catch (_: RuntimeException) { got(null) } }, { pick.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) }) }
}

/** "Take photo" and "Choose photo" next to each other. */
@Composable
internal fun PhotoButtons(p: PhotoPick, modifier: Modifier = Modifier) = Two(modifier,
    a = { BigButton(tr("Take photo"), it, Icons.camera, soft = true, onTap = p.take) }, b = { BigButton(tr("Choose photo"), it, Icons.photo, soft = true, onTap = p.choose) })
