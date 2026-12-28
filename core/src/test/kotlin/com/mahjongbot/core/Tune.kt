package com.mahjongbot.core

import com.mahjongbot.core.game.Solver
import java.util.Random
import java.util.stream.IntStream

/** Looks for better weights of the solver for about a minute; the last line is measured on other levels. */
fun main() {
    fun won(from: Int, n: Int) = IntStream.range(from, from + n).parallel().map { if (Level.random(it.toLong(), 2 + it % 3).play(400) == 0) 1 else 0 }.sum()
    val r = Random(3); var best = Solver.K.copyOf()
    val start = best.copyOf(); var top = won(1000, 600)
    println("$top of 600 with ${best.toList()}")
    val until = System.currentTimeMillis() + 50_000
    while (System.currentTimeMillis() < until) {
        val k = best.copyOf(); repeat(1 + r.nextInt(3)) { val i = r.nextInt(k.size); k[i] = maxOf(0.05f, k[i] * Math.exp(r.nextGaussian() * 0.6).toFloat()) }
        k.copyInto(Solver.K)
        val w = won(1000, 600)
        if (w > top) { top = w; best = k; println("$w with ${k.toList()}") }
    }
    start.copyInto(Solver.K); val a = won(5000, 1200)
    best.copyInto(Solver.K); println("fresh levels: before $a, after ${won(5000, 1200)} of 1200")
}
