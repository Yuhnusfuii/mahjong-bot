package com.mahjongbot.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Layers that are shifted by half a tile. They were never seen in the game so far, only piles (see [BotPilesTest]). */
class BotLayersTest {
    @Test fun winsAfterSomeTries() {
        val games = (300L..305L).map { Player(SimGame.random(it, 2 + (it % 2).toInt()), maxGames = 6).play() }
        assertTrue(games.joinToString("\n"), games.count { it.game.won } >= 5)
        assertEquals("ads", 0, games.sumOf { it.game.adsTouched })
    }
}
