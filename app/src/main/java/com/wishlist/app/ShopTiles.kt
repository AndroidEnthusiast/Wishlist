package com.wishlist.app

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/*
 * The full-colour shop tile, made on the phone for a shop you add yourself (owner, 16 December 2026: "When a shop is
 * added the logo of that shop should be added immediately after"; "Ask the shop; drawn tile if none"). The same logic,
 * step for step, as tests/shops/tile.js, which makes the tiles of the shopping tab's list on GitHub: change both
 * together (like Rule 2); tests/shops/tile-cases.json holds the made-up icons both must turn into the same tile
 * (ShopTilesTest, tests/shops/test.js). Pure logic on pixels (ARGB ints, as Android's Bitmap.getPixels gives them).
 */

data class TileBox(val x: Int, val y: Int, val w: Int, val h: Int)

/** How to make the tile: the background, which part of the icon, cover or fit (with [pad] room), sharp enough. */
data class TilePlan(
    val fill: String, val src: TileBox, val scale: String, val pad: Double, val sharp: Boolean, val why: String,
    val recolour: String? = null
)

object ShopTiles {
    const val MIN_SHARP = 160
    const val TILE = 256

    private class Edge(val colour: IntArray, val share: Double, val clear: Boolean, val clearShare: Double)

    private fun px(d: IntArray, w: Int, x: Int, y: Int): IntArray {
        val c = d[y * w + x]
        return intArrayOf((c shr 16) and 255, (c shr 8) and 255, c and 255, (c ushr 24) and 255)
    }

    private fun near(a: IntArray, b: IntArray, tol: Int): Boolean {
        if (a[3] < 40 && b[3] < 40) return true
        if ((a[3] < 40) != (b[3] < 40)) return false
        return abs(a[0] - b[0]) <= tol && abs(a[1] - b[1]) <= tol && abs(a[2] - b[2]) <= tol
    }

    // As tile.js: the average colour keeps its fractions when compared.
    private fun near(a: IntArray, b: DoubleArray, tol: Int): Boolean {
        if (a[3] < 40 && b[3] < 40) return true
        if ((a[3] < 40) != (b[3] < 40)) return false
        return abs(a[0] - b[0]) <= tol && abs(a[1] - b[1]) <= tol && abs(a[2] - b[2]) <= tol
    }

    fun hex(c: DoubleArray): String = "#" + (0..2).joinToString("") { "%02x".format(c[it].toInt()) }

    private fun edgeColour(d: IntArray, w: Int, box: TileBox): Edge {
        val counts = LinkedHashMap<String, Pair<IntArray, LongArray>>()
        var n = 0
        fun add(x: Int, y: Int) {
            val c = px(d, w, x, y)
            val k = if (c[3] < 40) "clear" else "${c[0] shr 4},${c[1] shr 4},${c[2] shr 4}"
            val e = counts.getOrPut(k) { intArrayOf(0) to LongArray(4) }
            e.first[0]++
            for (j in 0..3) e.second[j] += c[j].toLong()
            n++
        }
        for (x in box.x until box.x + box.w) { add(x, box.y); add(x, box.y + box.h - 1) }
        for (y in box.y + 1 until box.y + box.h - 1) { add(box.x, y); add(box.x + box.w - 1, y) }
        var best: Pair<IntArray, LongArray>? = null
        for ((k, v) in counts) if (k != "clear" && (best == null || v.first[0] > best.first[0])) best = v
        val clearShare = counts["clear"]?.let { it.first[0].toDouble() / n } ?: 0.0
        if (best == null || clearShare >= 0.5) return Edge(intArrayOf(0, 0, 0, 0), clearShare, true, clearShare)
        val bn = best.first[0]
        val c = IntArray(4) { (best.second[it].toDouble() / bn).roundToInt() }
        return Edge(c, bn.toDouble() / n, false, clearShare)
    }

    private fun contentBox(d: IntArray, w: Int, box: TileBox, bg: IntArray): TileBox? {
        var x0 = Int.MAX_VALUE; var y0 = Int.MAX_VALUE; var x1 = -1; var y1 = -1
        for (y in box.y until box.y + box.h) for (x in box.x until box.x + box.w) {
            if (!near(px(d, w, x, y), bg, 40)) { x0 = min(x0, x); x1 = max(x1, x); y0 = min(y0, y); y1 = max(y1, y) }
        }
        if (x1 < 0) return null
        return TileBox(x0, y0, x1 - x0 + 1, y1 - y0 + 1)
    }

    private fun light(c: DoubleArray) = (0.2126 * c[0] + 0.7152 * c[1] + 0.0722 * c[2]) / 255
    private fun light(c: IntArray) = light(DoubleArray(4) { c[it].toDouble() })

    private fun inkColour(d: IntArray, w: Int, box: TileBox, bg: IntArray): DoubleArray {
        val s = DoubleArray(3); var n = 0
        for (y in box.y until box.y + box.h) for (x in box.x until box.x + box.w) {
            val c = px(d, w, x, y)
            if (c[3] >= 40 && !near(c, bg, 40)) { s[0] += c[0]; s[1] += c[1]; s[2] += c[2]; n++ }
        }
        return if (n > 0) doubleArrayOf(s[0] / n, s[1] / n, s[2] / n, 255.0) else doubleArrayOf(0.0, 0.0, 0.0, 255.0)
    }

    private fun oneColour(d: IntArray, w: Int, box: TileBox, bg: IntArray, ink: DoubleArray): Boolean {
        var same = 0; var n = 0
        for (y in box.y until box.y + box.h) for (x in box.x until box.x + box.w) {
            val c = px(d, w, x, y)
            if (c[3] >= 200 && !near(c, bg, 40)) { n++; if (near(c, ink, 48)) same++ }
        }
        return n > 0 && same.toDouble() / n >= 0.85
    }

    private fun strong(c: DoubleArray): Boolean {
        val sat = (maxOf(c[0], c[1], c[2]) - minOf(c[0], c[1], c[2])) / 255
        return sat >= 0.3 && light(c) <= 0.6 && light(c) >= 0.08
    }

    private fun inset(b: TileBox, f: Double): TileBox {
        val dx = (b.w * f).roundToInt(); val dy = (b.h * f).roundToInt()
        return TileBox(b.x + dx, b.y + dy, max(1, b.w - 2 * dx), max(1, b.h - 2 * dy))
    }

    private fun done(src: TileBox, fill: DoubleArray, scale: String, pad: Double, why: List<String>, recolour: String? = null): TilePlan {
        val side = if (scale == "fit") max(src.w, src.h) else min(src.w, src.h)
        val need = if (scale == "fit") MIN_SHARP * (1 - 2 * pad) else MIN_SHARP.toDouble()
        return TilePlan(hex(fill), src, scale, pad, side >= need, why.joinToString(", "), recolour)
    }

    private fun d(c: IntArray) = DoubleArray(4) { c[it].toDouble() }

    /** As tile.js `plan`: how the tile is made from an icon of [w] × [h] pixels; null when it is empty. */
    fun plan(px: IntArray, w: Int, h: Int): TilePlan? {
        var box = TileBox(0, 0, w, h)
        val why = mutableListOf<String>()
        for (depth in 0 until 3) {
            var edge = edgeColour(px, w, box)
            if (!edge.clear && edge.clearShare >= 0.15) edge = Edge(intArrayOf(0, 0, 0, 0), edge.clearShare, true, edge.clearShare)
            if (edge.share < 0.6 && !edge.clear) return block(box, d(edge.colour), why + "full picture")
            if (edge.clear) {
                val cb = contentBox(px, w, box, edge.colour) ?: return null
                val inner = edgeColour(px, w, inset(cb, 0.12))
                val solid = !inner.clear && inner.share >= 0.6 && cb.w >= box.w * 0.7 && cb.h >= box.h * 0.7
                if (solid && depth < 2) { box = inset(cb, 0.08); why += "rounded block"; continue }
                val ink = inkColour(px, w, cb, edge.colour)
                if (oneColour(px, w, cb, edge.colour, ink) && strong(ink))
                    return done(cb, ink, "fit", padFor(cb), why + "one-colour logo, in white on its colour", "#ffffff")
                val fill = if (light(ink) < 0.55) doubleArrayOf(255.0, 255.0, 255.0, 255.0) else doubleArrayOf(17.0, 17.0, 17.0, 255.0)
                return done(cb, fill, "fit", padFor(cb), why + "see-through logo")
            }
            // Nothing on it (owner, 19 December 2026: Uniqlo was a plain red tile): never a tile.
            val c = contentBox(px, w, box, edge.colour) ?: return null
            val big = c.w >= box.w * 0.6 && c.h >= box.h * 0.6
            val innerEdge = if (big) edgeColour(px, w, inset(c, 0.1)) else null
            if (big && innerEdge != null && !innerEdge.clear && innerEdge.share >= 0.6 && !near(innerEdge.colour, edge.colour, 40) && depth < 2) {
                box = inset(c, 0.08); why += "rim removed"; continue
            }
            // A small logo in a big block: drawn bigger, but only when it stays sharp.
            if (max(c.w.toDouble() / box.w, c.h.toDouble() / box.h) < 0.45) {
                val z = done(c, d(edge.colour), "fit", padFor(c), why + "small logo drawn bigger")
                if (z.sharp) return z
            }
            return block(box, d(edge.colour), why + "logo on its colour")
        }
        return block(box, d(edgeColour(px, w, box).colour), why)
    }

    /** As tile.js `padFor`: a wide word gets less room around it, so it reads bigger. */
    private fun padFor(b: TileBox): Double = if (b.w >= b.h * 2.5) 0.08 else 0.18

    /** As tile.js `block`: cut to a square only when about square; a wide or tall block is shown whole. */
    private fun block(box: TileBox, fill: DoubleArray, why: List<String>): TilePlan =
        if (max(box.w, box.h) <= min(box.w, box.h) * 1.2) done(box, fill, "cover", 0.0, why)
        else done(box, fill, "fit", 0.06, why + "wide, shown whole")

    /** An icon a page offers: its address, its size (a drawing counts as 1024), whether the page said the size. */
    data class Icon(val href: String, val size: Int, val said: Boolean, val kind: String)

    /** As tile.js `rankIcons`: the page's icons and its manifest's, best first. */
    data class LinkTag(val rel: String, val href: String, val sizes: String = "", val type: String = "")

    fun rankIcons(links: List<LinkTag>, manifest: List<Pair<String, String>>): List<Icon> {
        fun size(s: String, type: String, href: String): Int {
            if (type.contains("svg") || Regex("\\.svg(\\?|$)", RegexOption.IGNORE_CASE).containsMatchIn(href)) return 1024
            return s.split(Regex("\\s+")).mapNotNull { p -> Regex("^(\\d+)x(\\d+)$", RegexOption.IGNORE_CASE).find(p)?.let { min(it.groupValues[1].toInt(), it.groupValues[2].toInt()) } }.maxOrNull() ?: 0
        }
        val all = mutableListOf<Icon>()
        for (l in links) {
            val r = l.rel.lowercase(); val href = l.href
            if (!r.contains("icon") || href.isEmpty()) continue
            val apple = r.contains("apple-touch-icon")
            val said = size(l.sizes, l.type, href)
            all += Icon(href, if (said > 0) said else if (apple) 180 else 32, said > 0, if (apple) "apple" else "icon")
        }
        for ((src, sizes) in manifest) if (src.isNotEmpty()) all += Icon(src, size(sizes, "", src).takeIf { it > 0 } ?: 192, true, "manifest")
        val seen = HashSet<String>()
        return all.filter { seen.add(it.href) }.sortedWith { a, b ->
            (b.size - a.size).takeIf { it != 0 }
                ?: (if (a.kind == "apple" && b.kind != "apple") -1 else if (b.kind == "apple" && a.kind != "apple") 1 else 0).takeIf { it != 0 }
                ?: if (a.said == b.said) 0 else if (a.said) -1 else 1
        }
    }
}
