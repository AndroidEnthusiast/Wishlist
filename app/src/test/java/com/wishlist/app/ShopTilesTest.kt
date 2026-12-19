package com.wishlist.app

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.File

/**
 * The app's tile maker (ShopTiles.kt, used by Add shop) makes the same tile as GitHub's logo run (tests/shops/tile.js)
 * from the same made-up icons (tests/shops/tile-cases.json; owner, 16–17 December 2026).
 */
class ShopTilesTest {
    private fun inRound(x: Int, y: Int, r: List<Int>, rad: Int): Boolean {
        if (x < r[0] || x >= r[2] || y < r[1] || y >= r[3]) return false
        val cx = minOf(maxOf(x, r[0] + rad), r[2] - 1 - rad)
        val cy = minOf(maxOf(y, r[1] + rad), r[3] - 1 - rad)
        return (x - cx) * (x - cx) + (y - cy) * (y - cy) <= rad * rad
    }

    private fun argb(a: org.json.JSONArray): Int =
        (a.getInt(3) shl 24) or (a.getInt(0) shl 16) or (a.getInt(1) shl 8) or a.getInt(2)

    @Test fun theSameTilesAsGitHubsLogoRun() {
        val f = listOf("../tests/shops/tile-cases.json", "tests/shops/tile-cases.json").map(::File).first { it.exists() }
        val cases = JSONObject(f.readText()).getJSONArray("cases")
        assert(cases.length() >= 10)
        for (i in 0 until cases.length()) {
            val c = cases.getJSONObject(i)
            val w = c.getInt("w"); val h = c.getInt("h")
            val layers = c.getJSONArray("layers")
            val px = IntArray(w * h) { k ->
                val x = k % w; val y = k / w
                var col = argb(c.getJSONArray("bg"))
                for (j in 0 until layers.length()) {
                    val l = layers.getJSONObject(j)
                    val r = l.getJSONArray("rect").let { a -> (0..3).map { a.getInt(it) } }
                    val inside = if (l.has("round")) inRound(x, y, r, l.getInt("round")) else x >= r[0] && x < r[2] && y >= r[1] && y < r[3]
                    val stripe = l.optJSONArray("stripe")
                    if (inside && (stripe == null || x % stripe.getInt(0) < stripe.getInt(1))) col = argb(l.getJSONArray("colour"))
                }
                col
            }
            val p = ShopTiles.plan(px, w, h)
            val name = c.getString("name")
            // expect null: no tile at all (a picture with nothing on it, 19 December 2026).
            if (c.isNull("expect")) { assertEquals(name, null, p); continue }
            val e = c.getJSONObject("expect")
            assertEquals(name, e.getString("fill"), p?.fill)
            assertEquals(name, e.getString("scale"), p?.scale)
            assertEquals(name, e.getBoolean("sharp"), p?.sharp)
            assertEquals(name, if (e.isNull("recolour")) null else e.getString("recolour"), p?.recolour)
        }
    }

    @Test fun iconsBestFirstAsOnGitHub() {
        val r = ShopTiles.rankIcons(
            listOf(
                ShopTiles.LinkTag("icon", "/favicon.ico"), ShopTiles.LinkTag("icon", "/f-32.png", "32x32"),
                ShopTiles.LinkTag("apple-touch-icon", "/apple.png"), ShopTiles.LinkTag("icon", "/logo.svg", type = "image/svg+xml")
            ),
            listOf("/icon-512.png" to "512x512", "/icon-192.png" to "192x192")
        )
        assertEquals(listOf("/logo.svg", "/icon-512.png", "/icon-192.png", "/apple.png", "/f-32.png", "/favicon.ico"), r.map { it.href })
    }
}
