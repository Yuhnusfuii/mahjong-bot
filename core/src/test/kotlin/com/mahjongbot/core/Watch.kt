package com.mahjongbot.core

import java.io.File
import java.util.stream.IntStream
import javax.imageio.ImageIO

/** Lets the bot play drawn games: gradlew :core:look -Pmain=com.mahjongbot.core.WatchKt */
fun main() {
    File("core/build/look").mkdirs()
    ImageIO.write(SimGame.piles(3, 3).draw(), "png", File("core/build/look/layers.png"))
    ImageIO.write(SimGame.two().draw(), "png", File("core/build/look/two.png"))
    val p = Player(SimGame.two()).play(); println("level 2: $p"); File("core/build/look/two.txt").writeText(p.log.joinToString("\n"))
    println("level 2, 1080 wide, 5% taps lost: " + Player(SimGame.two(lose = 0.05, width = 1080)).play())
    val t = System.currentTimeMillis()
    val all = IntStream.range(0, 24).parallel().mapToObj { i ->
        val q = Player((if (i % 2 == 0) SimGame.random(100L + i, 1 + i % 4, if (i >= 12) 0.03 else 0.0) else SimGame.piles(100L + i, 1 + i / 2 % 4, if (i >= 12) 0.03 else 0.0)), maxGames = 6).play()
        File("core/build/look/r$i.txt").writeText(q.log.joinToString("\n")); "r$i ${if (i % 2 == 0) "layers ${1 + i % 4}" else "piles ${1 + i / 2 % 4}"}: won ${q.game.won} ads ${q.game.adsTouched} $q" }.toList()
    all.forEach(::println); println("${System.currentTimeMillis() - t} ms")
}
