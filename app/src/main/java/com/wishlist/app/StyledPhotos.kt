package com.wishlist.app

import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import coil.compose.AsyncImagePainter
import coil.compose.rememberAsyncImagePainter
import coil.imageLoader
import coil.memory.MemoryCache
import coil.request.ImageRequest
import coil.size.Precision

/* The "Saved" tick and wish photos in the chosen style (see Styled.kt). */

/**
 * Blur stage (owner, 2.100): a soft blur of the photo fills the whole picture area and the photo itself ([PhotoCard])
 * sits big and uncut in the middle. The blur is a tiny copy of the photo stretched out (soft on every Android version),
 * blurred once more on Android 12 and newer; a light veil (dark in dark mode) keeps it calm. Colours come from the photo,
 * the theme stays as it is.
 */
/** The size (pixels) every wish photo is loaded at, so all screens and views share one copy in memory. */
const val PHOTO_PX = 720

/**
 * A wish photo, loaded once and then drawn straight from memory (owner, 2.102: "switch between pages where products
 * are listed without the images loading or doing something"). A photo that was shown before is in Coil's memory
 * under its own key (url + size); it is then drawn on the very first frame, without a loading step that could flash.
 * Otherwise it loads as usual (from the phone's disk cache or the shop). Returns the painter and the photo's
 * width/height (null while it loads). [exact]: exactly this small (the blur behind a photo).
 */
@Composable
fun rememberWishPhoto(url: String, px: Int = PHOTO_PX, exact: Boolean = false): Pair<androidx.compose.ui.graphics.painter.Painter, Float?> {
    val ctx = LocalContext.current
    val key = "$url#$px"
    val cached = remember(key) {
        try { ctx.imageLoader.memoryCache?.get(MemoryCache.Key(key))?.bitmap } catch (e: Exception) { null }
    }
    if (cached != null) {
        val p = remember(cached) { androidx.compose.ui.graphics.painter.BitmapPainter(cached.asImageBitmap()) }
        return p to (if (cached.height > 0) cached.width.toFloat() / cached.height else 1f)
    }
    val request = remember(key) {
        // An http:// picture saved before 2.215 loads over https (Android refuses plain http).
        ImageRequest.Builder(ctx).data(secureImage(url)).size(px).memoryCacheKey(key)
            .apply { if (exact) precision(Precision.EXACT) }.build()
    }
    val painter = rememberAsyncImagePainter(request)
    // A picture that can't be loaded (a shop that refuses, a broken address, offline) is remembered, so the cards show
    // the gift instead of a white box (owner, 16 November 2026, after a Barnes & Noble review and Baracuta).
    if (painter.state is AsyncImagePainter.State.Error) LaunchedEffect(url) { BrokenPhotos.mark(url) }
    else if (painter.state is AsyncImagePainter.State.Success) LaunchedEffect(url) { BrokenPhotos.clear(url) }
    val d = (painter.state as? AsyncImagePainter.State.Success)?.result?.drawable
    val ratio = d?.let { if (it.intrinsicWidth > 0 && it.intrinsicHeight > 0) it.intrinsicWidth.toFloat() / it.intrinsicHeight else null }
    return painter to ratio
}

/**
 * Wish pictures that couldn't be loaded since the app started (in memory only: online again, a new start tries again).
 * Cards then show the gift as for a wish without a picture; the wish form says so and offers your own photo.
 */
object BrokenPhotos {
    private val broken = androidx.compose.runtime.mutableStateMapOf<String, Boolean>()
    fun mark(url: String) { if (url.isNotBlank()) broken[url] = true }
    fun clear(url: String) { broken.remove(url) }
    fun isBroken(url: String): Boolean = broken[url] == true
}
