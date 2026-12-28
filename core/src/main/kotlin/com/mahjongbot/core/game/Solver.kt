package com.mahjongbot.core.game

import java.util.Random

/**
 * [taps]: numbers of tiles in the order to take them. [complete]: they clear the board.
 * Otherwise they lead to a place where a hidden tile can be seen ([reveals]) or, if there is none, to the best board found:
 * there may be tiles below that nobody knows of.
 */
class Plan(val taps: List<Int>, val complete: Boolean, val reveals: Boolean, val ms: Long) {
    val stuck get() = !complete && !reveals
}

/**
 * Tiles go to a tray with [capacity] slots; two equal ones vanish, a full tray loses.
 * Beam search: after every tap only the most promising boards are kept. All of them have taken equally many tiles,
 * so what counts is how full the tray is and how many pairs can be reached.
 */
class Solver(
    private val board: Board, private val tray: IntArray, private val capacity: Int,
    /** What taking each tile is worth if the level can't be solved with what is known. */
    private val worth: FloatArray = FloatArray(board.n) { PROGRESS },
    private val now: () -> Long = System::currentTimeMillis,
) {
    private val n = board.n
    private val words = board.words
    private val type = IntArray(n) { board.tiles[it].type }
    private val types = (type.maxOrNull() ?: -1).coerceAtLeast(tray.maxOrNull() ?: -1) + 1
    private val zobrist = Random(5).let { r -> LongArray(n) { r.nextLong() } }

    private class State(val gone: LongArray, val tray: IntArray, val parent: State?, val tap: Int, val hash: Long, val taken: Float) {
        var value = 0f
        val far get() = value + taken
    }

    fun solve(budgetMs: Long): Plan {
        val start = now()
        var best: State? = null; var reveals = false
        // a type that is there an odd number of times: something is hidden, so there is no complete way to look for
        val odd = IntArray(types).also { c -> type.forEach { if (it >= 0) c[it]++ }; tray.forEach { c[it]++ } }.any { it % 2 == 1 }
        for (width in WIDTHS) {
            if (odd && width > REVEAL_WIDTH) break
            val r = beam(width, start + budgetMs)
            if (r.done != null) return Plan(path(r.done), true, false, now() - start)
            if (r.reveal != null && (!reveals || r.reveal.value > best!!.value)) { best = r.reveal; reveals = true }
            if (!reveals && r.far != null && (best == null || r.far.far > best.far)) best = r.far
            // nothing was cut off: a wider search finds nothing new
            if (r.exhaustive || now() - start > budgetMs || (reveals && width >= REVEAL_WIDTH)) break
        }
        return Plan(best?.let(::path) ?: emptyList(), false, reveals, now() - start)
    }

    private fun path(s: State): List<Int> = generateSequence(s) { it.parent }.map { it.tap }.filter { it >= 0 }.toList().asReversed()

    private class Result(val done: State?, val reveal: State?, val far: State?, val exhaustive: Boolean)

    private fun beam(width: Int, until: Long): Result {
        var level = listOf(State(LongArray(words), tray.copyOf(), null, -1, 0L, 0f))
        var reveal: State? = null; var far: State? = null; var all = true
        val free = IntArray(n); val left = IntArray(types); val open = IntArray(types)
        repeat(n) {
            val next = HashMap<Long, State>()
            for (s in level) {
                if (now() > until) return Result(null, reveal, far, false)
                left.fill(0); open.fill(0)
                var nf = 0
                for (i in 0 until n) if (!gone(s, i)) {
                    val t = type[i]
                    if (t >= 0) left[t]++
                    if (t >= 0 && board.free(i, s.gone)) { free[nf++] = i; open[t]++ }
                }
                // moves that can't be wrong: nobody else needs these tiles
                var sure = -1
                for (k in 0 until nf) {
                    val t = type[free[k]]
                    if (s.tray.contains(t)) { if (left[t] == 1) { sure = free[k]; break } }
                    else if (left[t] == 2 && open[t] == 2 && s.tray.size + 2 <= capacity && sure < 0) sure = free[k]
                }
                for (k in 0 until nf) {
                    val i = if (sure >= 0) sure else free[k]
                    val t = type[i]
                    val at = s.tray.indexOf(t)
                    if (at >= 0 || s.tray.size + 1 < capacity) {
                        val gone = s.gone.copyOf().also { it[i shr 6] = it[i shr 6] or (1L shl (i and 63)) }
                        val hash = s.hash xor zobrist[i]
                        // the same tiles taken in another order leave the same tray
                        if (hash !in next) {
                            val tr = if (at >= 0) IntArray(s.tray.size - 1) { if (it < at) s.tray[it] else s.tray[it + 1] } else s.tray + t
                            val c = State(gone, tr, s, i, hash, s.taken + worth[i])
                            val shown = rate(c)
                            if (it + 1 == n && tr.isEmpty()) return Result(c, reveal, far, false)
                            if (shown > 0) {
                                c.value += K[4] * shown - (if (tr.size >= 3) K[6] else if (tr.size == 2) K[5] else 0f)
                                if (reveal == null || c.value > reveal!!.value) reveal = c
                            } else next[hash] = c
                        }
                    }
                    if (sure >= 0) break
                }
            }
            if (next.isEmpty()) return Result(null, reveal, far, all)
            level = if (next.size <= width) next.values.toList() else { all = false; next.values.sortedByDescending { s -> s.value }.take(width) }
            for (s in level) if (far == null || s.far > far!!.far) far = s
        }
        return Result(null, reveal, far, all)
    }

    private fun gone(s: State, i: Int) = s.gone[i shr 6] and (1L shl (i and 63)) != 0L

    private val seenFree = IntArray(types)
    private val seenAll = IntArray(types)

    /** Rates a board and returns how many hidden tiles can be seen now. */
    private fun rate(s: State): Int {
        seenFree.fill(0); seenAll.fill(0)
        var free = 0; var shown = 0
        for (i in 0 until n) if (!gone(s, i)) {
            val t = type[i]
            if (t < 0) { if (board.uncovered(i, s.gone)) shown++; continue }
            seenAll[t]++
            if (board.free(i, s.gone)) { free++; seenFree[t]++ }
        }
        var pairs = 0; var waiting = 0f
        for (t in s.tray) if (seenFree[t] > 0) { pairs++; seenFree[t]-- } else waiting += 1f
        for (t in 0 until types) pairs += seenFree[t] / 2
        s.value = -K[0] * s.tray.size - K[1] * waiting + K[2] * pairs + K[3] * free
        return shown
    }

    companion object {
        private val WIDTHS = intArrayOf(60, 400, 3000)
        private const val REVEAL_WIDTH = 400
        const val PROGRESS = 0.7f
        /** tray, tray without partner in reach, pairs in reach, free tiles; at a hidden tile: tiles shown, tray of 2, tray of 3 */
        val K = floatArrayOf(4.7f, 2.4f, 1.1f, 0.45f, 0.55f, 2.2f, 12f)
    }
}
