package com.mahjongbot.core.bot

import com.mahjongbot.core.vision.Face
import com.mahjongbot.core.vision.Flowers

/** Gives equal faces equal numbers. Faces are learned as they come; only flowers and seasons are known from the start. */
class Faces {
    private class Known(val type: Int, val face: Face)

    private val known = ArrayList<Known>()
    private var limit = LIMIT
    private var next = 0
    /** Pairs of types that turned out not to vanish together. */
    private val different = HashSet<Pair<Int, Int>>()

    init { clear() }

    private fun clear() {
        known.clear(); different.clear(); next = SEASON + 1
        // all flowers match each other, although they look different; so do the seasons
        for (f in Flowers.all) known += Known(FLOWER, f)
        for (f in Flowers.seasons) known += Known(SEASON, f)
    }

    private fun nearest(face: Face, limit: Float): Pair<Known, Float>? {
        var best: Known? = null; var dist = limit
        for (k in known) { val d = k.face.distance(face, dist); if (d < dist) { dist = d; best = k } }
        return best?.let { it to dist }
    }

    /** Type of a tile on the board; a new one if nothing like it was seen before. */
    fun type(face: Face): Int {
        val (best, dist) = nearest(face, limit) ?: run { known += Known(next, face); return next++ }
        // remember some variety: bright, dark
        if (face.from == 0 && dist > limit * 0.4f && known.count { it.type == best.type } < 6) known += Known(best.type, face)
        return best.type
    }

    /** Like [type], but learns nothing: for pictures taken while tiles fly. */
    fun peek(face: Face): Int? = nearest(face, limit)?.first?.type

    /**
     * Types of the tiles in the tray, all different. They are smaller, less sharp, and something may lie on them,
     * but they come from the board and their partners are still there: [board] = the types on it.
     */
    fun tray(full: List<Face>, board: Set<Int>): List<Int> {
        val out = arrayOfNulls<Int>(full.size)
        for ((i, f) in full.withIndex()) out[i] = peek(f)
        for ((i, f) in full.withIndex()) if (out[i] == null) {
            fun like(types: (Int) -> Boolean) = known.filter { types(it.type) && it.type !in out }.map { it.type to it.face.distanceCovered(f) }.minByOrNull { it.second }?.takeIf { it.second < COVERED_LIMIT }?.first
            out[i] = like { it in board } ?: like { true } ?: type(f)
        }
        return out.map { it!! }
    }

    /** Two tiles in the tray were taken for equal but didn't vanish. */
    fun notEqual(a: Face, b: Face) {
        val d = a.distance(b)
        limit = minOf(limit, maxOf(MIN_LIMIT, d * 0.7f))
        val kept = HashSet(different); clear(); different += kept
    }

    fun notEqual(a: Int, b: Int) { different += minOf(a, b) to maxOf(a, b) }

    /**
     * If everything is visible, every type must be there an even number of times. What is left over belongs together
     * (flowers that were never seen before). With more than [most] of them something else is wrong.
     * Returns the type to use for each type.
     */
    fun groups(types: List<Int>, most: Int): Map<Int, Int> {
        val odd = types.groupingBy { it }.eachCount().filter { it.value % 2 == 1 }.keys.sorted()
        val out = HashMap<Int, Int>()
        if (odd.size > most) return out
        val left = ArrayList(odd)
        while (left.size > 1) {
            val a = left.removeAt(0)
            // two are clear, of more any may match
            val b = left.filter { (minOf(a, it) to maxOf(a, it)) !in different }.minOrNull() ?: continue
            out[b] = a; left.remove(b)
        }
        return out
    }

    companion object {
        const val FLOWER = 0
        const val SEASON = 1
        /** In the videos the nearest equal one is closer than 0.09; cat and wolf, the most similar ones, differ by 0.104. */
        const val LIMIT = 0.092f
        private const val MIN_LIMIT = 0.06f
        private const val COVERED_LIMIT = 0.085f
    }
}
