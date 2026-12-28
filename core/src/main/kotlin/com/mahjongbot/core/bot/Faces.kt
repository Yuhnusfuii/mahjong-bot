package com.mahjongbot.core.bot

import com.mahjongbot.core.vision.Face
import com.mahjongbot.core.vision.Flowers

/** Gives equal faces equal numbers. Faces are learned as they come; only the flowers are known from the start. */
class Faces {
    private class Known(val type: Int, val face: Face)

    private val known = ArrayList<Known>()
    private var limit = LIMIT
    private var next = 0
    /** Pairs of types that turned out not to vanish together. */
    private val different = HashSet<Pair<Int, Int>>()

    init { clear() }

    private fun clear() {
        known.clear(); different.clear(); next = 1
        // all flowers match each other, although they look different
        for (f in Flowers.all) known += Known(FLOWER, f)
    }

    /** Type of a tile on the board; a new one if nothing like it was seen before. */
    fun type(face: Face): Int {
        var best: Known? = null; var dist = Float.MAX_VALUE
        for (k in known) { val d = k.face.distance(face); if (d < dist) { dist = d; best = k } }
        if (best != null && dist < limit) {
            // remember some variety: bright, dark
            if (dist > limit * 0.5f && known.count { it.type == best.type } < 5) known += Known(best.type, face)
            return best.type
        }
        known += Known(next, face)
        return next++
    }

    /** Type of a tile in the tray: smaller, less sharp, but it must have been on the board before. */
    fun trayType(face: Face): Int {
        val best = known.minByOrNull { it.face.distance(face) }
        return if (best != null && best.face.distance(face) < TRAY_LIMIT) best.type else type(face)
    }

    /** Two tiles in the tray were taken for equal but didn't vanish. */
    fun notEqual(a: Face, b: Face) {
        val d = a.distance(b)
        limit = minOf(limit, maxOf(0.02f, d * 0.7f))
        val kept = HashSet(different); clear(); different += kept
    }

    fun notEqual(a: Int, b: Int) { different += minOf(a, b) to maxOf(a, b) }

    /**
     * If everything is visible, every type must be there an even number of times. What is left over belongs together
     * (flowers, seasons). Returns the type to use for each type.
     */
    fun groups(types: List<Int>): Map<Int, Int> {
        val odd = types.groupingBy { it }.eachCount().filter { it.value % 2 == 1 }.keys.sorted()
        val out = HashMap<Int, Int>()
        val left = ArrayList(odd)
        while (left.size > 1) {
            val a = left.removeAt(0)
            // two are clear, of more any may match
            val fit = left.filter { (minOf(a, it) to maxOf(a, it)) !in different }
            if (fit.isEmpty()) continue
            val b = fit.minByOrNull { it }!!
            out[b] = a; left.remove(b)
        }
        return out
    }

    companion object {
        const val FLOWER = 0
        /** On frames of the video: equal ones up to 0.052, different ones from 0.097 on. */
        const val LIMIT = 0.074f
        const val TRAY_LIMIT = 0.1f
    }
}
