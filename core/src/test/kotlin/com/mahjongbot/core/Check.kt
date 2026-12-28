package com.mahjongbot.core

import com.mahjongbot.core.vision.ScreenReader
import java.util.stream.IntStream
import kotlin.math.abs

/** Compares what is read from drawn boards with what is there. */
fun main() {
    var miss = 0; var extra = 0; var light = 0; var whole = 0; var frag = 0; var fragSeen = 0; var fragBad = 0
    for (seed in 0L until 40) {
        val g = (if (seed % 2 == 0L) SimGame.piles(seed, 1 + (seed % 4).toInt()) else SimGame.random(seed, 1 + (seed % 4).toInt())); val truth = g.truth(); val s = ScreenReader.read(Frames.toPixels(g.draw()))
        val w = truth.filter { !it.covered }; whole += w.size
        for (t in w) { val m = s.tiles.firstOrNull { abs(it.x - t.x) <= 5 && abs(it.y - t.y) <= 5 }
            if (m == null) { miss++; if (miss < 12) println("seed $seed miss ${t.x},${t.y} z${t.z} bright ${t.bright} ${t.type}") } else if (m.free != t.bright) light++ }
        for (m in s.tiles) if (w.none { abs(it.x - m.x) <= 5 && abs(it.y - m.y) <= 5 }) { extra++; if (extra < 12) println("seed $seed extra ${m.x},${m.y} ${m.free}") }
        val c = truth.filter { t -> t.covered && truth.none { it.z > t.z && abs(it.x - t.x) < 12 && abs(it.y - t.y) < 12 } }; frag += c.size
        fragSeen += c.count { t -> s.fragments.any { abs(it.x - t.x) <= 6 && abs(it.y - t.y) <= 6 } }
        fragBad += s.fragments.count { m -> c.none { abs(it.x - m.x) <= 6 && abs(it.y - m.y) <= 6 } }
    }
    println("whole $whole: missed $miss, wrong $extra, wrong light $light; covered $frag: found $fragSeen, wrong $fragBad")
}
