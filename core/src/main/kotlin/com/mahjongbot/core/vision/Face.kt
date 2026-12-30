package com.mahjongbot.core.vision

import kotlin.math.abs

/**
 * What is printed on a tile: a small picture in which the tile itself is 1.0, so that dimmed tiles
 * and the smaller tiles in the tray look the same as bright ones on the board.
 */
class Face(val px: FloatArray, /** The rows above this one can't be seen. */ val from: Int = 0) {

    /**
     * 0 = same picture. Pictures are compared in patches and the worst patches count, because some tiles differ only
     * in a small digit; they may be shifted a little. From [limit] on the exact value doesn't matter.
     */
    fun distance(o: Face, limit: Float = Float.MAX_VALUE): Float = search(limit) { dx, dy, best -> at(o, dx, dy, WORST, 0, best) }

    /** Like [distance], but something may lie on the picture: the worst patches are left out. */
    fun distanceCovered(o: Face): Float = search(Float.MAX_VALUE) { dx, dy, best -> at(o, dx, dy, WORST, COVERED, best) }

    private inline fun search(limit: Float, at: (Int, Int, Float) -> Float): Float {
        var best = limit; var bx = 0; var by = 0
        for (dy in 1 - SHIFT until SHIFT step 2) for (dx in 1 - SHIFT until SHIFT step 2) { val d = at(dx, dy, best * ROUGH); if (d < best * ROUGH) { best = minOf(best, d); bx = dx; by = dy } }
        var fine = best
        for (dy in by - 1..by + 1) for (dx in bx - 1..bx + 1) fine = minOf(fine, at(dx, dy, fine))
        return fine
    }

    private fun at(o: Face, dx: Int, dy: Int, most: Int, skip: Int, limit: Float): Float {
        // the first row of patches that both show; with fewer patches fewer bad ones count
        val hidden = maxOf(from, o.from - dy); var first = 0
        while (first < ROWS - 2 && EDGE + first * P < hidden) first++
        val worst = maxOf(2, most * (ROWS - first) / ROWS)
        val top = FloatArray(worst + skip * (ROWS - first) / ROWS); var sum = 0f; val extra = top.size - worst
        for (py in first until ROWS) for (px0 in 0 until COLUMNS) {
            var s = 0f
            for (y in EDGE + py * P until EDGE + py * P + P) {
                var i = (y * W + EDGE + px0 * P) * 3; var j = ((y + dy) * W + EDGE + px0 * P + dx) * 3
                repeat(P * 3) { s += abs(px[i++] - o.px[j++]) }
            }
            var d = s / (3 * P * P)
            // keep the highest ones, sorted
            if (d <= top.last()) continue
            for (k in top.indices) if (d > top[k]) { val t = top[k]; top[k] = d; d = t }
            sum = 0f; for (k in extra until top.size) sum += top[k]
            if (sum / worst >= limit) return limit
        }
        return sum / worst
    }

    /** How much is printed on it at all; an empty place or a covered tile has no print. */
    val ink: Float by lazy { px.count { it < 0.8f } / px.size.toFloat() }

    fun encode(): String = buildString { for (v in px) append(CODE[(v * 40).toInt().coerceIn(0, CODE.length - 1)]) }

    companion object {
        const val W = 50
        const val H = 62
        /** The outermost part is shaded, or the rim of a higher tile lies on it. */
        private const val EDGE = 8
        private const val P = 7
        private const val COLUMNS = (W - 2 * EDGE) / P
        private const val ROWS = (H - 2 * EDGE) / P
        private const val SHIFT = 3
        private const val WORST = 8
        private const val COVERED = 8
        /** A place that isn't exact yet may be a bit worse than the limit. */
        private const val ROUGH = 1.6f
        private const val BLUR = 1
        /** Empty tile, and how much darker the game draws tiles that can't be taken. */
        private const val WHITE = 251f
        const val DIM = 0.53f
        private const val CODE = "0123456789abcdefghijklmnopqrstuvwxyzABCDEFGH"

        fun decode(s: String) = Face(FloatArray(s.length) { (CODE.indexOf(s[it]) + 0.5f) / 40 })

        /** Tiles in the tray are smaller and look softer, so everything is compared a bit blurred. */
        private fun smooth(a: FloatArray): FloatArray {
            val tmp = FloatArray(a.size); val out = FloatArray(a.size)
            for (y in 0 until H) for (x in 0 until W) for (c in 0..2) {
                var s = 0f; var n = 0
                for (u in maxOf(0, x - BLUR)..minOf(W - 1, x + BLUR)) { s += a[(y * W + u) * 3 + c]; n++ }
                tmp[(y * W + x) * 3 + c] = s / n
            }
            for (y in 0 until H) for (x in 0 until W) for (c in 0..2) {
                var s = 0f; var n = 0
                for (v in maxOf(0, y - BLUR)..minOf(H - 1, y + BLUR)) { s += tmp[(v * W + x) * 3 + c]; n++ }
                out[(y * W + x) * 3 + c] = s / n
            }
            return out
        }

        /** Reads the face in the box [x], [y], [w], [h] (without the rim of the tile). [light]: 1 or [DIM], null = unknown. */
        fun read(img: PixelImage, x: Float, y: Float, w: Float, h: Float, light: Float? = null, from: Int = 0): Face {
            val out = FloatArray(W * H * 3)
            for (v in 0 until H) for (u in 0 until W) {
                // average over the area, with fractions of pixels at its edges
                val x0 = x + w * u / W; val x1 = x + w * (u + 1) / W; val y0 = y + h * v / H; val y1 = y + h * (v + 1) / H
                var r = 0f; var g = 0f; var b = 0f; var n = 0f
                var yy = y0.toInt()
                while (yy < y1) {
                    val wy = minOf(y1, yy + 1f) - maxOf(y0, yy.toFloat())
                    var xx = x0.toInt()
                    while (xx < x1) {
                        val k = wy * (minOf(x1, xx + 1f) - maxOf(x0, xx.toFloat()))
                        val p = img.pixels[yy.coerceIn(0, img.height - 1) * img.width + xx.coerceIn(0, img.width - 1)]
                        r += k * (p shr 16 and 255); g += k * (p shr 8 and 255); b += k * (p and 255); n += k
                        xx++
                    }
                    yy++
                }
                val i = (v * W + u) * 3
                out[i] = r / n; out[i + 1] = g / n; out[i + 2] = b / n
            }
            for (c in 0..2) {
                // the tile itself is among the brightest parts
                val white = light?.times(WHITE) ?: FloatArray(W * H) { out[it * 3 + c] }.let { s -> s.sort(); s[(s.size * 0.85f).toInt()].coerceAtLeast(1f) }
                for (i in 0 until W * H) out[i * 3 + c] = (out[i * 3 + c] / white).coerceAtMost(1.05f)
            }
            return Face(smooth(out), from)
        }
    }
}
