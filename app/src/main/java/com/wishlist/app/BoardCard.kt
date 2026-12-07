package com.wishlist.app

import android.content.Context
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp

/*
 * A wish on the Moodboard (owner, 7 December 2026; docs/decisions/views.md): no card box, the photo in its own shape on
 * a very soft grey, the heart on the photo, then the name (up to 2 lines) with the ⋮ at its end and the price, small,
 * on the page itself. Nothing of a photo is ever cut off.
 */

/** The narrowest and widest tile (width / height): 2:3 and 3:2 (owner). A photo beyond them sits whole inside. */
const val BOARD_MIN = 2f / 3f
const val BOARD_MAX = 3f / 2f

/** The tile's shape for a photo of [ratio] (width / height); square while it isn't known. */
fun boardRatio(ratio: Float?): Float = (ratio?.takeIf { it > 0f && it.isFinite() } ?: 1f).coerceIn(BOARD_MIN, BOARD_MAX)

/**
 * The shape of each wish photo, remembered on this phone once it has loaded (owner, 7 December 2026: the tiles must not
 * jump while scrolling; only the first time a photo is ever seen it can still change from square to its shape).
 */
object PhotoShapes {
    private const val MAX = 2000
    private val known = androidx.compose.runtime.mutableStateMapOf<String, Float>()
    private var loaded = false

    private fun prefs(c: Context) = c.applicationContext.getSharedPreferences("photo_shapes", Context.MODE_PRIVATE)

    fun of(c: Context, url: String): Float? {
        if (!loaded) synchronized(this) {
            if (!loaded) {
                prefs(c).all.forEach { (k, v) -> if (v is Float) known[k] = v }
                loaded = true
            }
        }
        return known[url]
    }

    fun keep(c: Context, url: String, ratio: Float) {
        if (url.isEmpty() || !(ratio > 0f) || !ratio.isFinite()) return
        val old = known[url]
        if (old != null && kotlin.math.abs(old - ratio) < 0.01f) return
        known[url] = ratio
        val p = prefs(c)
        // A cap, so a phone that has seen thousands of photos doesn't keep them all for ever.
        if (p.all.size >= MAX) p.edit().clear().apply()
        p.edit().putFloat(url, ratio).apply()
    }
}

@Composable
fun BoardCard(
    w: Wish, onLongPress: (() -> Unit)? = null, onStar: (() -> Unit)? = null, reserve: Reserving? = null,
    onPrivate: (() -> Unit)? = null, readOnly: Boolean = false, onMove: (() -> Unit)? = null,
    onHistory: (() -> Unit)? = null, chatAbout: (() -> Unit)? = null, onOpen: (() -> Unit)? = null, onEdit: () -> Unit
) {
    val ctx = LocalContext.current
    val look = LocalLook.current
    val cs = MaterialTheme.colorScheme
    val ink = cs.onBackground
    val muted = cs.onSurfaceVariant
    var menu by remember { mutableStateOf(false) }
    val tile = Squircle(14.dp)
    Column(
        Modifier.fillMaxWidth().alpha(dimmed(w.got || reserveButton(w, reserve) == "taken"))
            .pressScale().openOnTap(onOpen, onLongPress, Squircle(14.dp))
    ) {
        Box(Modifier.fillMaxWidth()) {
            if (w.image.isNotEmpty() && !BrokenPhotos.isBroken(w.image)) BoardPhoto(ctx, w, tile)
            else Box(
                // No photo: a soft square in a calm shade of the list's colour, the gift and the name (owner).
                Modifier.morphPhoto(w.id).fillMaxWidth().aspectRatio(1f).clip(tile).background(cs.primary.copy(alpha = if (look.dark) 0.22f else 0.10f)),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    PlaceholderIcon("gift", 32.dp, cs.primary)
                    Text(
                        w.label, style = MaterialTheme.typography.labelLarge, color = ink, maxLines = 3,
                        overflow = TextOverflow.Ellipsis, textAlign = androidx.compose.ui.text.style.TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 12.dp)
                    )
                }
            }
            // On the photo, as on Grid: the price change at the top left, the heart at the top right.
            PictureTopRow(
                6.dp,
                left = if (priceDropped(w)) ({ PriceBadge(dropText(w), small = true) }) else null,
                right = { _ -> CalmHeartDisc(w, onStar) },
                modifier = Modifier.align(Alignment.TopStart)
            )
            PrivateBadge(Modifier.align(Alignment.BottomStart).padding(8.dp), size = 14.dp, onClick = onPrivate, shown = w.priv)
            if (w.soldOut) SoldOutLabel(Modifier.align(Alignment.BottomEnd).padding(8.dp), small = true)
        }
        // The name with the ⋮ at the end of its first line, then the price: small, on the page (owner).
        Row(Modifier.fillMaxWidth().padding(start = 2.dp, top = 6.dp), verticalAlignment = Alignment.Top) {
            Column(Modifier.weight(1f).padding(top = 2.dp)) {
                Text(
                    w.label, style = MaterialTheme.typography.bodyMedium, maxLines = 2, overflow = TextOverflow.Ellipsis,
                    color = if (w.title.isBlank()) ink.copy(alpha = 0.55f) else ink
                )
                wishTags(w).takeIf { it.isNotEmpty() }?.let { t -> Text(t, style = MaterialTheme.typography.labelSmall, color = muted) }
                PriceLine(w, MaterialTheme.typography.titleSmall, Modifier.padding(top = 1.dp))
            }
            // A 48 dp touch area, drawn up against the name's first line; it only takes 36 dp of the line's width (the
            // rest reaches into the gap), so a long name keeps as much room as it can.
            Box(Modifier.hiddenWhileSelecting().layout { m, c ->
                val p = m.measure(c)
                layout((p.width - 12.dp.roundToPx()).coerceAtLeast(0), (p.height - 12.dp.roundToPx()).coerceAtLeast(0)) {
                    p.place(0, -12.dp.roundToPx())
                }
            }) {
                IconButton(onClick = { menu = true }) { Icon(AppIcons.MoreVert, tr("More"), tint = muted, modifier = Modifier.size(20.dp)) }
                if (menu) WishSheet(
                    w, WishActions(
                        reserve = reserve, onEdit = if (readOnly) null else onEdit, onMove = onMove,
                        own = reserve == null && !readOnly, onHistory = onHistory,
                        shareAsIdea = readOnly || reserve != null, chatAbout = chatAbout,
                        onDelete = if (readOnly) null else ({ DeleteFlow.request(ctx, w) }),
                        category = !readOnly
                    )
                ) { menu = false }
            }
        }
        val status = if (w.got) tr("Owned") else reserve?.label
        if (status != null) StatusLine(w, status, Modifier.padding(start = 2.dp))
        val rs = reserveButton(w, reserve)
        if (rs != null && reserve != null) CompositionLocalProvider(LocalCardButton provides true) {
            val onBadge = LocalWishDeco.current?.onBadge
            ReserveButton(
                w, rs, reserveButtonText(w, reserve.counts, rs), reserve.set, onTaken = onBadge?.let { b -> { b(w) } },
                modifier = Modifier.fillMaxWidth().padding(top = 6.dp)
            )
        }
        ReactionBar(w, Modifier.padding(top = 2.dp), max = 2, compact = true)
    }
}

/**
 * The photo in its own shape between 2:3 and 3:2, whole, on the soft grey; the white of a shop photo takes the grey
 * ("multiply", as Quiet's photos do), so every tile has a clear edge without a line (owner).
 */
@Composable
private fun BoardPhoto(ctx: Context, w: Wish, tile: androidx.compose.ui.graphics.Shape) {
    val look = LocalLook.current
    val (painter, loaded) = rememberWishPhoto(w.image)
    LaunchedEffect(w.image, loaded) { loaded?.let { PhotoShapes.keep(ctx, w.image, it) } }
    val ratio = loaded ?: PhotoShapes.of(ctx, w.image)
    val surface = look.photoSurface(0)
    Box(Modifier.morphPhoto(w.id).fillMaxWidth().aspectRatio(boardRatio(ratio)).clip(tile).background(surface), contentAlignment = Alignment.Center) {
        Image(
            painter, w.label, contentScale = ContentScale.Fit,
            colorFilter = ColorFilter.tint(surface, BlendMode.Multiply),
            modifier = Modifier.fillMaxSize()
        )
    }
}
