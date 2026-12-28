package com.mahjongbot.core.game

import kotlin.math.abs

/** A tile on the board. [type] is [UNKNOWN] if its face can't be seen; [covered] if another tile lies on it. */
class Tile(val x: Int, val y: Int, val type: Int, val covered: Boolean, val bright: Boolean, /** Layer in its pile, 1 = lowest. */ val z: Int = 0,
           /** Of covered tiles: the ones with a lower rank are above. */ val rank: Int = 0) {
    companion object { const val UNKNOWN = -1 }
}

/**
 * Who blocks whom. A tile can be taken if nothing lies on it and nothing touches it on the left or nothing on the right.
 * The sets are bit masks of tile numbers, [words] longs each.
 */
class Board(val tiles: List<Tile>, val w: Int, val h: Int) {
    val n = tiles.size
    val words = (n + 63) / 64
    val above = Array(n) { LongArray(words) }
    val left = Array(n) { LongArray(words) }
    val right = Array(n) { LongArray(words) }
    /** The game shows it dark although nothing seems to block it: don't count on it. */
    val stuck = BooleanArray(n)

    init {
        val pitch = pitch(tiles, w)
        for (i in 0 until n) for (j in 0 until n) {
            if (i == j) continue
            val a = tiles[i]; val b = tiles[j]
            val dx = b.x - a.x; val dy = b.y - a.y
            if (a.covered && overlap(dx, dy) > 0.04f && over(b, a)) set(above[i], j)
            if (abs(dy) < h * 0.85f && a.z == b.z) {
                if (abs(dx - pitch) <= w * NEXT) set(right[i], j)
                if (abs(dx + pitch) <= w * NEXT) set(left[i], j)
            }
        }
        val none = LongArray(words)
        for (i in 0 until n) {
            val t = tiles[i]
            // the game knows better than the geometry: neighbours of a bright tile on one side are in another layer
            if (t.bright && !free(i, none)) { above[i].fill(0); (if (count(left[i]) <= count(right[i])) left else right)[i].fill(0) }
            if (!t.bright && free(i, none)) stuck[i] = true
        }
    }

    /** Is [b] on top of [a]? In a pile the layer tells it. Else whole tiles are above covered ones; of two covered ones the one that was seen first. */
    private fun over(b: Tile, a: Tile) = if (a.z != b.z && abs(a.x - b.x) < w * PILE && abs(a.y - b.y) < h * PILE) b.z > a.z else !b.covered || b.rank < a.rank

    private fun overlap(dx: Int, dy: Int): Float {
        val ow = w - abs(dx); val oh = h - abs(dy)
        return if (ow <= 0 || oh <= 0) 0f else ow * oh / (w * h).toFloat()
    }

    private fun set(m: LongArray, i: Int) { m[i shr 6] = m[i shr 6] or (1L shl (i and 63)) }
    private fun count(m: LongArray) = m.sumOf { java.lang.Long.bitCount(it) }

    private fun clear(m: LongArray, gone: LongArray): Boolean {
        for (k in m.indices) if (m[k] and gone[k].inv() != 0L) return false
        return true
    }

    fun uncovered(i: Int, gone: LongArray) = clear(above[i], gone)
    fun free(i: Int, gone: LongArray) = !stuck[i] && clear(above[i], gone) && (clear(left[i], gone) || clear(right[i], gone))

    companion object {
        /** Neighbours are one step away, give or take what the perspective does to higher layers. */
        const val NEXT = 0.11f
        private const val PILE = 0.2f

        /** From one tile to its neighbour. */
        fun pitch(tiles: List<Tile>, w: Int): Float {
            val d = ArrayList<Int>()
            for (a in tiles) for (b in tiles) if (!a.covered && !b.covered && abs(a.y - b.y) <= 4 && b.x - a.x in (w * 1.05f).toInt()..(w * 1.35f).toInt()) d += b.x - a.x
            return if (d.size < 3) w * 1.178f else d.sorted()[d.size / 2].toFloat()
        }
    }
}
