package com.mahjongbot.core.bot

import com.mahjongbot.core.game.Heights
import com.mahjongbot.core.game.Heights.near
import kotlin.math.abs

/**
 * What was where in the current level. Tiles lie exactly on top of others (only the perspective shifts them by some
 * pixels), so each place has a pile. When the same deal is played again the bot knows more than what is on the screen.
 */
class Deal(private val w: () -> Int, private val h: () -> Int) {
    class Seen(val x: Int, val y: Int, val type: Int, val bright: Boolean)

    /** [rank]: when it was seen for the first time; of two tiles the later one was below. */
    class Layer(var type: Int, val rank: Int, var sure: Boolean)

    class Pile(val x: Int, val y: Int) {
        /** From top to bottom, as far as it is known. */
        val layers = ArrayList<Layer>()
        var taken = 0
        /** Nothing is below the last known layer. */
        var bottom = false
        val top get() = layers.getOrNull(taken)
    }

    private val piles = ArrayList<Pile>()
    private var rank = 0
    /** How the game looked at its start. */
    private var opening = emptyList<Seen>()
    /** Tiles have come to light, so there may be more of them. */
    var deep = false
        private set
    /** After shuffling, nothing is where it was. */
    var mixed = false

    val size get() = piles.sumOf { it.layers.size }

    fun clear() { piles.clear(); mixed = false; deep = false; rank = 0 }

    fun at(x: Int, y: Int): Pile? = piles.filter { near(it.x, it.y, x, y) }.minByOrNull { abs(it.x - x) + abs(it.y - y) }
    private fun covers(x: Int, y: Int, p: Pile) = abs(x - p.x) < w() - SAME && abs(y - p.y) < h() - SAME

    /** Called with everything visible, whenever the board stands still. */
    fun learn(seen: List<Seen>) {
        if (mixed) return
        if (rank == 0) opening = seen
        for (s in seen) {
            val p = at(s.x, s.y) ?: Pile(s.x, s.y).also { piles += it }
            val top = p.top
            if (top == null) {
                if (p.layers.isNotEmpty()) deep = true
                p.layers += Layer(s.type, rank, s.bright); p.bottom = false
            } else if (s.bright || !top.sure) { top.type = s.type; top.sure = s.bright }
        }
        // covered are also tiles below others that can't be seen themselves
        val there = piles.filterTo(HashSet()) { p -> seen.any { covers(it.x, it.y, p) } }
        do { val more = piles.filter { p -> p !in there && p.top != null && there.any { it.top != null && covers(it.x, it.y, p) } } } while (there.addAll(more))
        for (p in piles) if (p !in there) {
            // nothing is there: that was the last one
            while (p.layers.size > p.taken) p.layers.removeAt(p.layers.size - 1)
            p.bottom = true
        }
        piles.removeAll { it.layers.isEmpty() }
        rank++
    }

    /** What is known about the tile at this place, better than its picture. */
    fun type(x: Int, y: Int): Int? = if (mixed) null else at(x, y)?.top?.type

    fun take(x: Int, y: Int) { if (!mixed) at(x, y)?.let { if (it.taken < it.layers.size) it.taken++ } }

    /** The game has ignored a tap. */
    fun untake(x: Int, y: Int) { if (!mixed) at(x, y)?.let { if (it.taken > 0) it.taken-- } }

    /** Is it known what comes to light if this tile is taken? */
    fun opened(x: Int, y: Int) = !mixed && at(x, y)?.run { bottom || taken + 1 < layers.size } == true

    /** Nothing more can be in the pile than what is known. */
    fun complete(x: Int, y: Int) = !mixed && at(x, y)?.bottom == true

    /** Every known tile that should still be there but can't be seen. */
    fun below(seen: List<Seen>): List<Heights.Below> = if (mixed) emptyList() else piles.flatMap { p ->
        val from = p.taken + if (seen.any { near(it.x, it.y, p.x, p.y) }) 1 else 0
        (from until p.layers.size).map { Heights.Below(p.x, p.y, p.layers[it].type, p.layers[it].rank, it - p.taken) }
    }

    enum class Change { NONE, RESTARTED, OTHER_LEVEL }

    /** Did a new game start since the last look? [maybe]: something else was on the screen in between. */
    fun compare(seen: List<Seen>, maybe: Boolean): Change {
        if (piles.isEmpty()) return Change.OTHER_LEVEL
        val back = if (mixed) 0 else seen.count { s -> at(s.x, s.y)?.run { bottom && top == null } == true }
        if (back < 3 && !maybe) return Change.NONE
        val known = if (mixed) 0 else seen.count { s -> at(s.x, s.y)?.top?.type == s.type }
        val alike = seen.count { s -> opening.any { it.type == s.type && near(it.x, it.y, s.x, s.y) } }
        // the same game after a pause (an ad, the phone was used for something else)?
        if (known > alike && known >= seen.size * 0.6f) return Change.NONE
        if (alike >= seen.size * 0.8f && seen.size >= opening.size * 0.85f) return Change.RESTARTED
        return if (known >= seen.size * 0.6f) Change.NONE else Change.OTHER_LEVEL
    }

    fun restart() { piles.forEach { it.taken = 0 }; mixed = false }

    private companion object { const val SAME = 12 }
}
