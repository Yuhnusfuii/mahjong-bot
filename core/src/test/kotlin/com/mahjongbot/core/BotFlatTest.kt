package com.mahjongbot.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BotFlatTest {
    private fun check(p: Player) { assertTrue(p.log.takeLast(12).joinToString("\n"), p.game.won); assertEquals("ads", 0, p.game.adsTouched) }

    @Test fun levelOfTheVideo() { val p = Player(SimGame.two()).play(); check(p); assertEquals("a tap for each tile", 34, p.game.taps) }
    @Test fun bigScreenAndLostTaps() = check(Player(SimGame.two(lose = 0.08, width = 1080)).play())
    @Test fun otherLevels() { for (s in 200L..204L) check(Player(SimGame.random(s, 1)).play()) }
}
