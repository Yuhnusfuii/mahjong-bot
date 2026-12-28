package com.mahjongbot.core.bot

import kotlin.math.abs

/**
 * What was where in the current level. Tiles can lie completely below others, so when the same deal is played again
 * the bot knows more than what is on the screen.
 */
class Deal {
    /** [rank]: when it was seen for the first time; tiles seen later were below. */
    class Spot(val x: Int, val y: Int, val type: Int, val rank: Int) {
        var taken = false
        /** It was taken once, so what is below it is known. */
        var opened = false
    }

    private val spots = ArrayList<Spot>()
    private var rank = 0
    /** How the game looked at its start. What little can be seen of covered tiles may be misread, but always in the same way. */
    private var opening = emptyList<Triple<Int, Int, Int>>()
    /** Tiles have come to light, so there may be more of them. */
    var deep = false
    /** After shuffling, nothing is where it was. */
    var mixed = false

    val size get() = spots.size

    fun clear() { spots.clear(); mixed = false; deep = false; rank = 0 }

    private fun at(x: Int, y: Int, far: Int = SAME) =
        spots.filter { abs(it.x - x) <= far && abs(it.y - y) <= far }.minByOrNull { abs(it.x - x) + abs(it.y - y) }

    /** Called with everything visible, whenever the board stands still. */
    fun learn(seen: List<Triple<Int, Int, Int>>) {
        if (mixed) return
        if (rank == 0) opening = seen
        val start = seen == opening || alike(seen) >= seen.size * 0.95f && seen.size >= opening.size * 0.95f
        for ((x, y, t) in seen) {
            val s = at(x, y)
            if (s == null) spots += Spot(x, y, t, rank) else {
                s.taken = false
                if (s.type != t && !start) { spots -= s; spots += Spot(x, y, t, s.rank) }
            }
        }
        rank++
    }

    private fun alike(seen: List<Triple<Int, Int, Int>>) = seen.count { (x, y, t) -> opening.any { it.third == t && abs(it.first - x) <= SAME && abs(it.second - y) <= SAME } }

    /** What is known about the tile at this place, better than its picture. */
    fun type(x: Int, y: Int): Int? = if (mixed) null else at(x, y)?.type

    fun take(x: Int, y: Int) { at(x, y)?.run { taken = true; opened = true } }
    fun opened(x: Int, y: Int) = at(x, y)?.opened == true
    fun forget(s: Spot) { spots -= s }

    /** Everything that should still be there but isn't in [seen]. */
    fun below(seen: List<Triple<Int, Int, Int>>): List<Spot> =
        if (mixed) emptyList() else spots.filter { s -> !s.taken && seen.none { (x, y, _) -> abs(x - s.x) <= SAME && abs(y - s.y) <= SAME } }

    enum class Change { NONE, RESTARTED, OTHER_LEVEL }

    /** Did a new game start since the last look? [maybe]: something else was on the screen in between. */
    fun compare(seen: List<Triple<Int, Int, Int>>, maybe: Boolean): Change {
        if (spots.isEmpty()) return Change.OTHER_LEVEL
        val back = seen.count { (x, y, _) -> at(x, y)?.taken == true }
        if (back < 3 && !maybe) return Change.NONE
        if (alike(seen) >= seen.size * 0.85f && seen.size >= opening.size * 0.85f) return Change.RESTARTED
        // the same game after a pause (an ad, the phone was used for something else)?
        val known = seen.count { (x, y, t) -> at(x, y)?.run { type == t && !taken } == true }
        return if (known >= seen.size * 0.6f) Change.NONE else Change.OTHER_LEVEL
    }

    fun restart() { spots.forEach { it.taken = false }; mixed = false }

    private companion object { const val SAME = 4 }
}
