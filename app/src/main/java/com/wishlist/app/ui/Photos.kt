package com.wishlist.app.ui

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.wishlist.app.BrokenPhotos
import com.wishlist.app.Wish

import com.wishlist.app.rememberWishPhoto

/* Photos of the overhaul: nothing around them, white backgrounds melt into one soft colour. Chaos: loud frames. */

/** How wide each photo is for its height, kept so a page of loose photos never jumps when it opens again. */
object PhotoShape {
    private val known = mutableStateMapOf<String, Float>()
    private var store: android.content.SharedPreferences? = null
    fun of(c: Context, url: String): Float? {
        known[url]?.let { return it }
        val p = store ?: c.getSharedPreferences("photo_shapes", Context.MODE_PRIVATE).also { store = it }
        val v = p.getFloat(url.hashCode().toString(), 0f)
        return if (v > 0f) v.also { known[url] = it } else null
    }
    fun keep(url: String, ratio: Float) {
        if (known[url] == ratio) return
        known[url] = ratio
        store?.let { p -> if (p.all.size > 3000) p.edit().clear().apply(); p.edit().putFloat(url.hashCode().toString(), ratio).apply() }
    }
}

/** A photo filling its box: cut to fit when it nearly fits ([cut]), whole on the soft colour otherwise. */
@Composable
fun Photo(url: String, modifier: Modifier = Modifier, corner: Dp = 20.dp, label: String? = null, i: Int = 0, cut: Boolean? = null, line: Dp = 3.dp, faded: Boolean = false) {
    val k = ink
    val shape = RoundedCornerShape(if (k.chaos) minOf(corner.value, if (line < 3.dp) 9f else 14f).dp else corner)
    val ctx = LocalContext.current
    val mat = if (k.chaos) (if (url.isBlank()) Loud.all[Math.floorMod(i, 4)] else Color.White) else photoMat(k)
    Box(
        modifier.clip(shape).background(mat).then(if (k.chaos && line > 0.dp) Modifier.insideLine(line, k.ink, shape) else Modifier),
        contentAlignment = Alignment.Center
    ) {
        if (url.isBlank() || BrokenPhotos.isBroken(url)) {
            if (url.isNotBlank()) Image(rememberWishPhoto(url).first, null, Modifier.size(1.dp))
            NoPhoto(i); return@Box
        }
        val (painter, ratio) = rememberWishPhoto(url)
        if (ratio != null) LaunchedEffect(url, ratio) { PhotoShape.of(ctx, url); PhotoShape.keep(url, ratio) }
        androidx.compose.foundation.layout.BoxWithConstraints(Modifier.fillMaxSize()) {
            val box = if (maxHeight.value > 0f) maxWidth.value / maxHeight.value else 1f
            val near = ratio != null && (ratio / box).let { it in 0.7f..1.45f }
            Image(
                painter, label, Modifier.fillMaxSize(), contentScale = if (cut ?: near) ContentScale.Crop else ContentScale.Fit,
                alpha = if (faded) 0.45f else 1f,
                colorFilter = if (k.chaos) null else ColorFilter.tint(mat, BlendMode.Multiply)
            )
        }
    }
}

/** A wish without a photo: a small present on the soft colour. */
@Composable
private fun NoPhoto(i: Int) {
    val k = ink
    Pic(Icons.gift, size = 30.dp, tint = if (k.chaos) Loud.ink else if (k.dark) Color(0xFF8A8883) else k.muted.copy(alpha = 0.75f))
}

/** An empty place for a photo. */
@Composable
fun NoPhotoYet(modifier: Modifier = Modifier, corner: Dp = 18.dp, plus: Boolean = false, i: Int = 0) {
    val k = ink
    val shape = RoundedCornerShape(if (k.chaos) 14.dp else corner)
    val fill = if (k.chaos) (if (plus || i > 0) listOf(Loud.sun, Loud.lime, Loud.mix)[i % 3] else k.card) else if (LocalSheet.current != null) k.softRaised else k.soft
    Box(modifier.clip(shape).background(fill).then(if (k.chaos) Modifier.insideLine(3.dp, k.ink, shape) else Modifier), contentAlignment = Alignment.Center) {
        if (plus) Pic(Icons.plus, size = 30.dp, tint = if (k.chaos) Loud.ink else k.muted)
    }
}

/** A wishlist's cover: one big photo and two small ones, or your own photo ([own]). */
@Composable
fun Cover(pics: List<String>, modifier: Modifier = Modifier, own: String = "", height: Dp = 236.dp, first: Dp = 26.dp, rest: Dp = 18.dp, gap: Dp = 8.dp, plus: Boolean = false) {
    if (own.isNotBlank()) { Photo(own, modifier.fillMaxWidth().height(height), first, cut = true); return }
    Row(modifier.fillMaxWidth().height(height), horizontalArrangement = Arrangement.spacedBy(gap)) {
        val a = pics.getOrNull(0)
        if (a != null) Photo(a, Modifier.weight(1.7f).fillMaxHeight(), first, cut = true) else NoPhotoYet(Modifier.weight(1.7f).fillMaxHeight(), first, plus = plus, i = 0)
        Column(Modifier.weight(1f).fillMaxHeight(), verticalArrangement = Arrangement.spacedBy(gap)) {
            for (n in 1..2) {
                val p = pics.getOrNull(n)
                if (p != null) Photo(p, Modifier.weight(1f).fillMaxWidth(), rest, i = n, cut = true) else NoPhotoYet(Modifier.weight(1f).fillMaxWidth(), rest, i = if (plus) n else 0)
            }
        }
    }
}

/** Up to three small photos in a row, at the end of a list's row. */
@Composable
fun Three(pics: List<String>, own: String = "", modifier: Modifier = Modifier) {
    Row(modifier, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        if (own.isNotBlank()) Photo(own, Modifier.size(146.dp, 54.dp), 13.dp, cut = true, line = 2.dp)
        else for (n in 0..2) {
            val p = pics.getOrNull(n)
            if (p != null) Photo(p, Modifier.size(46.dp, 54.dp), 13.dp, i = n, cut = true, line = 2.dp) else NoPhotoYet(Modifier.size(46.dp, 54.dp), 13.dp)
        }
    }
}

/** A wish's photo as a small tile. */
@Composable
fun Thumb(w: Wish, width: Dp = 48.dp, height: Dp = 52.dp, corner: Dp = 13.dp, faded: Boolean = false) =
    Photo(w.image, Modifier.size(width, height), corner, i = w.id.toInt(), line = 2.dp, faded = faded)

private val PASTELS = listOf(0xFFCFE3EE, 0xFFF2D5DA, 0xFFD9E6D3, 0xFFDCD8F0, 0xFFF3DCC9, 0xFFCFE8E2, 0xFFE7DFC8).map { Color(it) }

/** Someone's colour, always the same for the same name. */
fun faceColour(name: String): Color = PASTELS[Math.floorMod(name.trim().lowercase().hashCode(), PASTELS.size)]

/** A person: their photo, or their first letter on their own soft colour (your own: your colour's wash). */
@Composable
fun Face(photo: String?, name: String, size: Dp = 52.dp, me: Boolean = false, modifier: Modifier = Modifier) {
    val k = ink
    val fill = when { k.chaos -> k.button; me -> k.tint; else -> faceColour(name) }
    val on = when { k.chaos -> k.onButton; me -> k.onTint; else -> Color(0xFF191918) }
    Box(modifier.size(size).clip(CircleShape).background(fill), contentAlignment = Alignment.Center) {
        if (!photo.isNullOrEmpty()) AsyncImage(photo, null, Modifier.fillMaxSize(), contentScale = ContentScale.Crop)
        else Words(name.trim().take(1).uppercase().ifEmpty { "?" }, size = size.value * 0.39f, weight = W7, color = on, line = 1f)
    }
}

/** A few people, overlapping. */
@Composable
fun Faces(people: List<Pair<String?, String>>, size: Dp = 28.dp, max: Int = 4, modifier: Modifier = Modifier) {
    val k = ink
    Row(modifier) {
        people.take(max).forEachIndexed { n, (photo, name) ->
            Box(Modifier.offset(x = (-7 * n).dp).clip(CircleShape).background(k.page), contentAlignment = Alignment.Center) { Box(Modifier.size(size + 4.dp), contentAlignment = Alignment.Center) { Face(photo, name, size) } }
        }
    }
}

/** A round icon in the place of a face (a group, reserved gifts). */
@Composable
fun RoundIcon(g: Glyph, size: Dp = 52.dp, i: Int = 0) {
    val k = ink
    Box(Modifier.size(size).block(k, CircleShape, if (k.chaos) Loud.hot else k.tint, 0.dp), contentAlignment = Alignment.Center) {
        Pic(g, size = size * 0.44f, tint = if (k.chaos) Loud.ink else k.onTint)
    }
}

/** Chaos hangs photos a little crooked. */
fun Modifier.crooked(k: Ink, i: Int) = if (k.chaos) rotate(k.tilt(i)) else this
