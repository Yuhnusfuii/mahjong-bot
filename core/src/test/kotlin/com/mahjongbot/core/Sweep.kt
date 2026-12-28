package com.mahjongbot.core

import java.util.stream.IntStream

/** How many random levels are won: gradlew :core:look -Pmain=com.mahjongbot.core.SweepKt */
fun main() {
    println("level 2: left " + Level.two().play(3000))
    for (layers in 1..4) for (all in if (layers == 1) listOf(true) else listOf(true, false)) {
        val t = System.currentTimeMillis()
        val left = IntStream.range(0, 40).parallel().map { Level.random(it.toLong(), layers).play(1500, all) }.toArray()
        println("layers $layers ${if (all) "all seen" else "hidden"}: tiles ${Level.random(1, layers).cells.size}, won ${left.count { it == 0 }}/40, ${System.currentTimeMillis() - t} ms; left ${left.filter { it > 0 }}")
    }
}
