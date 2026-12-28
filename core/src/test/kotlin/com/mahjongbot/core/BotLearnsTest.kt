package com.mahjongbot.core

import org.junit.Assert.assertTrue
import org.junit.Test

class BotLearnsTest {
    /** A level that is lost at first: the second game knows what was hidden. */
    @Test fun learnsFromALostGame() {
        val p = Player(SimGame.piles(622, 4), maxGames = 4).play()
        assertTrue(p.toString(), p.game.won && p.game.games > 1)
        assertTrue(p.log.any { "same deal" in it })
    }
}
