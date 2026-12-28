package com.mahjongbot.core

import com.mahjongbot.core.bot.BotEngine
import com.mahjongbot.core.vision.PixelImage
import com.mahjongbot.core.vision.Screen
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tiles lie exactly on top of others and the round button of the phone lies on the tray, like in the video of level 13. */
class BotPilesTest {
    @Test fun wins() {
        val games = (500L..507L).map { Player(SimGame.piles(it, 2 + (it % 3).toInt(), if (it % 2 == 0L) 0.03 else 0.0), maxGames = 4).play() }
        assertTrue(games.joinToString("\n"), games.count { it.game.won } >= 7)
        assertEquals("ads", 0, games.sumOf { it.game.adsTouched })
    }

    /** Version 1.0.0 took a panda here and lost: the tray holds wolf, 6 and 9 bamboo, and only the wolf can be matched. */
    @Test fun lastMoveOfTheVideo() {
        class Done : RuntimeException()
        val picture = Frames.image("h0090"); var first: List<Float>? = null; var time = 0L; val log = ArrayList<String>()
        val device = object : BotEngine.Device {
            override suspend fun screenshot(): PixelImage { time += 340; return picture }
            override fun now() = time
            override suspend fun pause(ms: Long) { time += ms }
            override suspend fun taps(points: FloatArray, gapMs: Long): Boolean { first = points.toList(); throw Done() }
        }
        val ui = object : BotEngine.Ui, BotEngine.Tuning {
            override val tapGapMs = 260L; override val autoRestart = true; override val useShuffle = false
            override fun status(text: String) { log += text }
            override fun trace(text: String) { log += text }
            override fun show(screen: Screen?, next: List<Pair<Float, Float>>) = Unit
            override suspend fun beforeCapture() = Unit
            override suspend fun afterCapture() = Unit
            override suspend fun beforeTaps() = Unit
            override suspend fun afterTaps() = Unit
        }
        runBlocking { try { BotEngine(ui, ui) { device }.auto() } catch (_: Done) { } }
        val text = log.joinToString("\n")
        assertEquals(text, 175f, first!![0], 8f); assertEquals(text, 896f, first!![1], 8f)
        assertTrue(text, log.none { "Bí nước" in it })
    }
}
