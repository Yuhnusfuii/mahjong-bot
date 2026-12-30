package com.mahjongbot.core

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BotShuffleTest {
    /** The shuffle is only used when nothing can be taken any more, and never more than three times in a game (that may play an ad). */
    @Test fun shufflesWhenStuck() {
        val games = (400L..407L).map { Player(SimGame.random(it, 4), useShuffle = true).play() }
        assertTrue(games.joinToString("\n"), games.any { it.game.shuffled > 0 })
        assertEquals("ads", 0, games.sumOf { it.game.adsTouched })
        for (g in games) g.log.indexOfFirst { "xáo bài" in it }.let { i ->
            if (i >= 0) assertTrue("nothing else to do", g.log.take(i).last { "plan [" in it }.contains("plan []"))
        }
    }
}
