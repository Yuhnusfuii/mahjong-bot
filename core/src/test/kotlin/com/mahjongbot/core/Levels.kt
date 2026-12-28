package com.mahjongbot.core

import com.mahjongbot.core.game.Board
import com.mahjongbot.core.game.Heights
import com.mahjongbot.core.game.Solver
import com.mahjongbot.core.game.Tile
import java.util.Random

/** A level with known tiles in several layers; positions in half tiles. */
class Level(val cells: List<Cell>) {
    class Cell(val hx: Int, val hy: Int, val z: Int, val type: Int)

    fun covers(a: Cell, b: Cell) = a.z > b.z && Math.abs(a.hx - b.hx) < 2 && Math.abs(a.hy - b.hy) < 2
    private fun side(a: Cell, b: Cell, d: Int) = a.z == b.z && a.hx == b.hx + d && Math.abs(a.hy - b.hy) < 2
    fun free(c: Cell, rest: Collection<Cell>) = rest.none { covers(it, c) } && (rest.none { side(it, c, 2) } || rest.none { side(it, c, -2) })

    /** Higher tiles are only shifted away from the middle of the screen a little. */
    fun x(c: Cell) = c.hx * 45.1f + c.z * (c.hx - 6) * 0.5f
    fun y(c: Cell) = c.hy * 53.1f + c.z * (c.hy - 5) * 0.2f
    /** In the same pile: nothing can be seen of the lower one. */
    private fun pile(a: Cell, b: Cell) = a.hx == b.hx && a.hy == b.hy

    /** What is visible of the level when only [rest] is left; with [all], also what isn't. In the order of [rest], but without what can't be seen. */
    fun board(rest: List<Cell>, all: Boolean = false): Pair<Board, List<Cell>> {
        if (all) return Board(rest.map { c -> Tile(x(c).toInt(), y(c).toInt(), c.type, rest.any { covers(it, c) }, free(c, rest), c.z + 1, -c.z) }, 77, 93) to rest
        val (low, top) = rest.partition { c -> rest.any { covers(it, c) } }
        val parts = low.filter { c -> rest.none { it.z > c.z && pile(it, c) } }
        val tiles = Heights.tiles(top.map { Heights.Whole(x(it).toInt(), y(it).toInt(), it.type, free(it, rest), false) }, emptyList(), parts.map { x(it).toInt() to y(it).toInt() }, 77, 93)
        return Board(tiles, 77, 93) to top + parts
    }

    companion object {
        /** Types are dealt at random (pairs), like in the video: such a level may be impossible. */
        fun random(seed: Long, layers: Int, types: Int = 14): Level {
            val r = Random(seed)
            val pos = ArrayList<IntArray>()
            var rows = 5 + r.nextInt(3); val cols = 7
            for (z in 0 until layers) {
                val inset = z * (1 + r.nextInt(2))
                for (y in 0 until rows) {
                    if (y * 2 + inset > rows * 2 - 2 - inset + 1) break
                    val cut = r.nextInt(2)
                    for (x in cut until cols - cut) if (x * 2 + inset <= cols * 2 - 2 - inset) pos += intArrayOf(x * 2 + inset, y * 2 + inset, z)
                }
            }
            if (pos.size % 2 == 1) pos.removeAt(pos.size - 1)
            val t = (0 until pos.size / 2).flatMap { i -> val k = if (i < types) i else r.nextInt(types); listOf(k, k) }.shuffled(r)
            return Level(pos.mapIndexed { i, p -> Cell(p[0], p[1], p[2], t[i]) })
        }

        /** Piles of different heights, like in level 13. */
        fun piles(seed: Long, layers: Int, types: Int = 14): Level {
            val r = Random(seed); val rows = 4 + r.nextInt(3)
            val pos = ArrayList<IntArray>()
            for (y in 0 until rows) for (x in 0 until 7) if (r.nextDouble() < 0.85) for (z in 0 until layers) { if (z > 0 && r.nextDouble() > 0.55) break; pos += intArrayOf(x * 2, y * 2, z) }
            if (pos.size % 2 == 1) pos.removeAt(pos.size - 1)
            val t = (0 until pos.size / 2).flatMap { i -> val k = if (i < types) i else r.nextInt(types); listOf(k, k) }.shuffled(r)
            return Level(pos.mapIndexed { i, p -> Cell(p[0], p[1], p[2], t[i]) })
        }

        /** Level 2 of the video; the two flowers belong together. */
        fun two(): Level {
            val s = Frames.read("f0000")
            val names = Frames.all.map { if (it == "mum" || it == "bamboo") "flower" else it }.distinct()
            return Level(s.tiles.map { t -> Cell(((t.x - 45) / 45.1f).let(Math::round), ((t.y - 505) / 53f).let(Math::round), 0, names.indexOf(Frames.type(t).let { if (it == "mum" || it == "bamboo") "flower" else it })) })
        }
    }

    /** Plays with what can be seen; returns how many tiles are left. */
    fun play(ms: Long, all: Boolean = false): Int {
        var rest = cells; var tray = IntArray(0); var wrong = 0
        while (rest.isNotEmpty()) {
            val (b, now) = board(rest, all)
            val plan = Solver(b, tray, 4).solve(ms)
            if (plan.taps.isEmpty()) return rest.size
            for (i in plan.taps) {
                val c = now[i]
                // the game ignores such a tap, then the bot looks again
                if (!free(c, rest)) { check(!all) { "not free" }; if (++wrong > 50) return rest.size; break }
                rest = rest - c
                tray = if (c.type in tray) tray.filter { it != c.type }.toIntArray() else tray + c.type
                if (tray.size >= 4) return rest.size
            }
        }
        return 0
    }
}
