package com.mahjongbot.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SolverTest {
    @Test fun levelOfTheVideo() = assertEquals(0, Level.two().play(3000))

    @Test fun solvesWhateverIsVisible() {
        for (layers in 1..4) for (seed in 0L until 15) assertEquals("layers $layers seed $seed", 0, Level.random(seed, layers).play(3000, all = true))
    }

    /** Dealt at random and with hidden tiles, not every level can be won at the first try. */
    @Test fun hiddenTiles() {
        val won = (0L until 60).count { Level.random(it, 2 + (it % 3).toInt()).play(800) == 0 }
        assertTrue("$won of 60", won >= 42)
    }
}
