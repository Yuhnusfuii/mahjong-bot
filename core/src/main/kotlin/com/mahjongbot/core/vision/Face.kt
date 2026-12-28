package com.mahjongbot.core.vision

import kotlin.math.abs

/**
 * What is printed on a tile: a small picture in which the tile itself is 1.0, so that dimmed tiles
 * and the smaller tiles in the tray look the same as bright ones on the board.
 */
class Face(val px: FloatArray) {

    /**
     * 0 = same picture. Pictures are compared in patches and the worst patches count, because some tiles differ only
     * in a small digit; they may be shifted by a pixel.
     */
    fun distance(o: Face): Float {
        var best = Float.MAX_VALUE; var bx = 0; var by = 0
        for (dy in -2..2 step 2) for (dx in -2..2 step 2) { val d = at(o, dx, dy, best); if (d < best) { best = d; bx = dx; by = dy } }
        for (dy in by - 1..by + 1) for (dx in bx - 1..bx + 1) best = minOf(best, at(o, dx, dy, best))
        return best
    }

    private fun at(o: Face, dx: Int, dy: Int, limit: Float): Float {
        // the three worst patches
        var a = 0f; var b = 0f; var c = 0f
        for (py in 0 until (H - 2 * EDGE) / P) for (px0 in 0 until (W - 2 * EDGE) / P) {
            var sum = 0f; var n = 0
            for (y in EDGE + py * P until EDGE + py * P + P) {
                val v = y + dy
                if (v !in 0 until H) continue
                for (x in EDGE + px0 * P until EDGE + px0 * P + P) {
                    val u = x + dx
                    if (u !in 0 until W) continue
                    val i = (y * W + x) * 3; val j = (v * W + u) * 3
                    sum += abs(px[i] - o.px[j]) + abs(px[i + 1] - o.px[j + 1]) + abs(px[i + 2] - o.px[j + 2])
                    n++
                }
            }
            val d = if (n == 0) 0f else sum / (3 * n)
            if (d > a) { c = b; b = a; a = d } else if (d > b) { c = b; b = d } else if (d > c) c = d
            if ((a + b + c) / 3 >= limit) return limit
        }
        return (a + b + c) / 3
    }

    /** How much is printed on it at all; an empty place or a covered tile has no print. */
    val ink: Float by lazy { px.count { it < 0.8f } / px.size.toFloat() }

    fun encode(): String = buildString { for (v in px) append(CODE[(v * 40).toInt().coerceIn(0, CODE.length - 1)]) }

    companion object {
        const val W = 36
        const val H = 45
        /** The outermost part is shaded and tells nothing. */
        private const val EDGE = 3
        private const val P = 6
        private const val BLUR = 2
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

        /** Reads the face in the box [x], [y], [w], [h] (without the rim of the tile). */
        fun read(img: PixelImage, x: Float, y: Float, w: Float, h: Float): Face {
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
            // the tile itself is among the brightest parts
            for (c in 0..2) {
                val s = FloatArray(W * H) { out[it * 3 + c] }
                s.sort()
                val white = s[(s.size * 0.85f).toInt()].coerceAtLeast(1f)
                for (i in 0 until W * H) out[i * 3 + c] = (out[i * 3 + c] / white).coerceAtMost(1.05f)
            }
            return Face(smooth(out))
        }
    }
}
