package com.wishlist.app

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Rect
import android.graphics.RectF
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.net.URI

/*
 * The logo of a shop you add yourself, made at once (owner, 16 December 2026: "When a shop is added the logo of that
 * shop should be added immediately after"; "Ask the shop; drawn tile if none"): the shop's homepage is asked for its
 * icons (its <link> icons, its web app manifest, /apple-touch-icon.png), best first (ShopTiles.rankIcons), and the
 * first sharp one becomes the full-colour tile (ShopTiles.plan, the same way as GitHub's logo run). None sharp: the
 * drawn name tile in the colour of the best icon found. Kept on this phone (files/shops/own), never sent online.
 * Pictures the phone can't read (drawings, SVG) are skipped.
 */
object ShopOwnLogo {
    /** Goes up when a logo was made, so the tiles redraw. */
    var version by mutableIntStateOf(0)
        private set

    private fun dir(c: Context) = File(c.filesDir, "shops/own").apply { mkdirs() }
    private fun key(host: String) = host.removePrefix("www.").replace(Regex("[^a-z0-9.-]"), "_")
    fun file(c: Context, host: String): File? = File(dir(c), key(host) + ".webp").takeIf { it.exists() }

    /** The colour of the name tile when there's no sharp logo (from the best icon found), or null. */
    fun fill(c: Context, host: String): String? =
        c.getSharedPreferences("wishlist", Context.MODE_PRIVATE).getString("own_logo_fill_" + key(host), null)

    /** As tests/shops/check.js `googleIcon`: Google's logo service, up to 256 px. */
    internal fun googleIcon(site: String): String =
        "https://t1.gstatic.com/faviconV2?client=SOCIAL&type=FAVICON&fallback_opts=TYPE,SIZE,URL&size=256&url=" + java.net.URLEncoder.encode(site, "UTF-8")

    fun forget(c: Context, host: String) {
        File(dir(c), key(host) + ".webp").delete()
        c.getSharedPreferences("wishlist", Context.MODE_PRIVATE).edit().remove("own_logo_fill_" + key(host)).remove("own_logo_mine_" + key(host)).apply()
        version++
    }

    /** Whether the logo is a picture you chose yourself (then the shop's own icons never replace it). */
    fun isMine(c: Context, host: String): Boolean =
        c.getSharedPreferences("wishlist", Context.MODE_PRIVATE).getBoolean("own_logo_mine_" + key(host), false) && file(c, host) != null

    /**
     * Your own picture as the shop's logo (owner, 19 December 2026: "add the logo yourself"; ShopLogoPick.kt): the
     * square from the photo editor, made 256 px like every tile. The picture itself is deleted afterwards.
     */
    suspend fun useOwn(c: Context, host: String, picture: String): Boolean = withContext(Dispatchers.IO) {
        try {
            val path = android.net.Uri.parse(picture).path ?: return@withContext false
            val bmp = BitmapFactory.decodeFile(path) ?: return@withContext false
            val t = ShopTiles.TILE
            val tile = Bitmap.createBitmap(t, t, Bitmap.Config.ARGB_8888)
            val side = minOf(bmp.width, bmp.height)
            val from = Rect((bmp.width - side) / 2, (bmp.height - side) / 2, (bmp.width + side) / 2, (bmp.height + side) / 2)
            Canvas(tile).drawBitmap(bmp, from, Rect(0, 0, t, t), Paint(Paint.FILTER_BITMAP_FLAG))
            File(dir(c), key(host) + ".webp").outputStream().use { tile.compress(Bitmap.CompressFormat.WEBP, 92, it) }
            c.getSharedPreferences("wishlist", Context.MODE_PRIVATE).edit().putBoolean("own_logo_mine_" + key(host), true).apply()
            save(c, host, null)
            true
        } catch (e: java.io.IOException) {
            false
        } finally {
            ImageStore.delete(c, picture)
        }
    }

    /**
     * Asks the shop for its icons and makes the tile; then Google's logo service (owner, 19 December 2026: "Logo if
     * crisp", the shop's own icons and Google's logo service; it answers for shops that refuse the phone's request).
     * Only a sharp one is used. True when a sharp logo was made. A picture you chose yourself is kept.
     */
    suspend fun make(c: Context, url: String): Boolean = withContext(Dispatchers.IO) {
        if (Crash.onComputer) return@withContext false
        val host = try { URI(url).host.orEmpty() } catch (e: java.net.URISyntaxException) { "" }
        if (host.isEmpty()) return@withContext false
        if (isMine(c, host)) return@withContext true
        val origin = "https://$host"
        val links = mutableListOf<ShopTiles.LinkTag>()
        val manifest = mutableListOf<Pair<String, String>>()
        try {
            val doc = org.jsoup.Jsoup.connect(url).timeout(10000).maxBodySize(2 * 1024 * 1024).get()
            doc.select("link[rel]").forEach { l -> links += ShopTiles.LinkTag(l.attr("rel"), l.absUrl("href"), l.attr("sizes"), l.attr("type")) }
            doc.selectFirst("link[rel=manifest]")?.absUrl("href")?.takeIf { it.startsWith("https://") }?.let { m ->
                try {
                    val icons = org.json.JSONObject(org.jsoup.Jsoup.connect(m).ignoreContentType(true).timeout(8000).execute().body()).optJSONArray("icons")
                    if (icons != null) for (i in 0 until icons.length()) icons.optJSONObject(i)?.let { o ->
                        manifest += URI(m).resolve(o.optString("src")).toString() to o.optString("sizes")
                    }
                } catch (e: java.io.IOException) { /* no manifest: the page's own icons */ } catch (e: org.json.JSONException) { /* not a manifest */ } catch (e: IllegalArgumentException) { /* a bad address in it */ }
            }
        } catch (e: java.io.IOException) { /* the page refused: the usual icon address below */ } catch (e: IllegalArgumentException) { /* not a web page */ }
        val tries = (ShopTiles.rankIcons(links, manifest).map { it.href } + "$origin/apple-touch-icon.png")
            .filter { it.startsWith("https://") }.distinct().take(8) + googleIcon(origin)
        var bestFill: String? = null
        for (href in tries) {
            val bmp = try {
                val bytes = org.jsoup.Jsoup.connect(href).ignoreContentType(true).timeout(8000).maxBodySize(1024 * 1024).execute().bodyAsBytes()
                BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            } catch (e: java.io.IOException) { null } catch (e: IllegalArgumentException) { null } ?: continue
            val px = IntArray(bmp.width * bmp.height).also { bmp.getPixels(it, 0, bmp.width, 0, 0, bmp.width, bmp.height) }
            val plan = ShopTiles.plan(px, bmp.width, bmp.height) ?: continue
            if (bestFill == null) bestFill = plan.fill
            if (!plan.sharp) continue
            val tile = draw(bmp, plan)
            File(dir(c), key(host) + ".webp").outputStream().use { tile.compress(Bitmap.CompressFormat.WEBP, 92, it) }
            save(c, host, plan.fill)
            return@withContext true
        }
        save(c, host, bestFill)
        false
    }

    private fun save(c: Context, host: String, fill: String?) {
        c.getSharedPreferences("wishlist", Context.MODE_PRIVATE).edit().apply {
            if (fill != null) putString("own_logo_fill_" + key(host), fill) else remove("own_logo_fill_" + key(host))
        }.apply()
        version++
    }

    /** The tile as tests/shops/check.js draws it: the fill, then the icon part (cover, or fit with room). */
    internal fun draw(src: Bitmap, plan: TilePlan): Bitmap {
        val t = ShopTiles.TILE
        val out = Bitmap.createBitmap(t, t, Bitmap.Config.ARGB_8888)
        val g = Canvas(out)
        g.drawColor(android.graphics.Color.parseColor(plan.fill))
        var icon = src
        if (plan.recolour != null) {
            icon = src.copy(Bitmap.Config.ARGB_8888, true)
            Canvas(icon).drawColor(android.graphics.Color.parseColor(plan.recolour), PorterDuff.Mode.SRC_IN)
        }
        val s = plan.src
        val p = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
        if (plan.scale == "cover") {
            val side = minOf(s.w, s.h)
            val x = s.x + (s.w - side) / 2; val y = s.y + (s.h - side) / 2
            g.drawBitmap(icon, Rect(x, y, x + side, y + side), RectF(0f, 0f, t.toFloat(), t.toFloat()), p)
        } else {
            val room = t * (1 - 2 * plan.pad); val k = minOf(room / s.w, room / s.h)
            val w = (s.w * k).toFloat(); val h = (s.h * k).toFloat()
            g.drawBitmap(icon, Rect(s.x, s.y, s.x + s.w, s.y + s.h), RectF((t - w) / 2, (t - h) / 2, (t + w) / 2, (t + h) / 2), p)
        }
        return out
    }
}
