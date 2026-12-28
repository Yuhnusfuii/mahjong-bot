package com.mahjongbot.core.game

import kotlin.math.abs

/**
 * How high the piles are at least. The picture hardly shows it, but the light of the tiles does: a bright one with
 * neighbours on both sides must be higher than one of them, a dark one is as low as both of them or lower.
 */
object Heights {
    class Top(val x: Int, val y: Int, val bright: Boolean, /** Tiles known to be below. */ val below: Int)

    fun of(tops: List<Top>, w: Int, h: Int, pitch: Float): IntArray {
        val out = IntArray(tops.size) { 1 + tops[it].below }
        fun side(i: Int, d: Int) = tops.indices.filter { j -> abs(tops[j].y - tops[i].y) < h * 0.85f && abs(tops[j].x - tops[i].x - d * pitch) <= w * Board.NEXT }
        val left = tops.indices.map { side(it, -1) }; val right = tops.indices.map { side(it, 1) }
        repeat(MAX * tops.size) {
            var changed = false
            for (i in tops.indices) {
                if (left[i].isEmpty() || right[i].isEmpty()) continue
                val l = left[i].maxOf { out[it] }; val r = right[i].maxOf { out[it] }
                if (tops[i].bright) { if (out[i] <= minOf(l, r) && out[i] < MAX) { out[i] = minOf(l, r) + 1; changed = true } }
                else for (side in listOf(left[i], right[i])) if (side.maxOf { out[it] } < out[i]) {
                    out[side.maxByOrNull { out[it] }!!] = out[i]; changed = true
                }
            }
            if (!changed) return out
        }
        return out
    }

    /** A tile that can be seen whole. [complete]: nothing unknown is below it. */
    class Whole(val x: Int, val y: Int, val type: Int, val bright: Boolean, val complete: Boolean)
    /** A tile that is known although others cover it, [depth] of them in its own pile. */
    class Below(val x: Int, val y: Int, val type: Int, val rank: Int, val depth: Int)

    fun near(x: Int, y: Int, u: Int, v: Int) = abs(x - u) <= SAME && abs(y - v) <= SAME

    /** All tiles there must be: [whole] ones, then the ones [below], then unknown ones: [parts] of them can be seen, others are below tiles that lie high. */
    fun tiles(whole: List<Whole>, below: List<Below>, parts: List<Pair<Int, Int>>, w: Int, h: Int): List<Tile> {
        val tops = whole.map { t -> Top(t.x, t.y, t.bright, below.count { near(it.x, it.y, t.x, t.y) }) }
        val high = of(tops, w, h, Board.pitch(whole.map { Tile(it.x, it.y, 0, false, it.bright) }, w))
        fun half(x: Int, y: Int, t: Whole) = !near(x, y, t.x, t.y) && abs(x - t.x) < w * 0.9f && abs(y - t.y) < h * 0.9f
        val hidden = whole.flatMapIndexed { i, t ->
            // where it lies on tiles that can be seen beside it, nothing has to be in its own pile
            if (t.complete || parts.any { half(it.first, it.second, t) } || below.any { half(it.x, it.y, t) }) emptyList()
            else (1 until high[i] - tops[i].below).map { z -> Tile(t.x, t.y, Tile.UNKNOWN, true, false, z, Int.MAX_VALUE - z) }
        }
        return whole.mapIndexed { i, t -> Tile(t.x, t.y, t.type, false, t.bright, high[i]) } +
            below.map { b -> val top = whole.indexOfFirst { near(it.x, it.y, b.x, b.y) }; Tile(b.x, b.y, b.type, true, false, if (top >= 0) high[top] - b.depth else 1, b.rank) } +
            parts.map { Tile(it.first, it.second, Tile.UNKNOWN, true, false, 1) } + hidden
    }

    private const val MAX = 6
    /** Tiles of the same pile are at nearly the same place. */
    private const val SAME = 12
}
