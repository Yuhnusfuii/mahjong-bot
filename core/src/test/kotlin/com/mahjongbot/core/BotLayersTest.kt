package com.mahjongbot.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Layers were not in the video: how they are drawn is an assumption. */
class BotLayersTest {
    @Test fun winsAfterSomeTries() {
        val games = (300L..305L).map { Player(SimGame.random(it, 2 + (it % 2).toInt()), maxGames = 6).play() }
        assertTrue(games.joinToString("\n"), games.count { it.game.won } >= 5)
        assertEquals("ads", 0, games.sumOf { it.game.adsTouched })
    }
}
