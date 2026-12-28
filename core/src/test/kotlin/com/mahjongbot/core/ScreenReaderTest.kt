package com.mahjongbot.core

import com.mahjongbot.core.bot.BotEngine
import com.mahjongbot.core.bot.Faces
import com.mahjongbot.core.vision.ScreenReader
import com.mahjongbot.core.vision.Shuffle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class ScreenReaderTest {
    /** Frame, bright tiles, dark tiles, tiles in the tray. */
    private val still = listOf(listOf("f0000", 12, 22, 0), listOf("f0336", 11, 16, 3), listOf("f0948", 11, 15, 2), listOf("f1200", 11, 14, 3))

    @Test fun findsAllTiles() {
        for ((n, bright, dark, tray) in still) {
            val s = Frames.read(n as String)
            assertEquals(n, bright, s.tiles.count { it.free }); assertEquals(n, dark, s.tiles.count { !it.free })
            assertEquals(n, tray, s.tray!!.full.size); assertEquals(4, s.tray!!.slots.size)
            assertTrue(n, s.playing); assertTrue(n, s.fragments.isEmpty())
        }
    }

    @Test fun equalFacesGetEqualTypes() {
        val faces = Faces(); val names = HashMap<Int, String>()
        val trays = mapOf("f0336" to listOf("6o", "bunny", "cat"), "f0948" to listOf("bunny", "cat"), "f1200" to listOf("9b", "bunny", "cat"))
        fun flower(n: String) = if (n == "mum" || n == "bamboo") "flower" else n
        for ((n) in still) {
            val s = Frames.read(n as String)
            for (t in s.tiles) assertEquals(flower(Frames.type(t)), names.getOrPut(faces.type(t.face)) { flower(Frames.type(t)) })
            trays[n]?.let { want -> assertEquals(want, s.tray!!.full.map { names[faces.trayType(it)] }) }
        }
        assertEquals("one type for every face", names.size, names.values.toSet().size)
        assertEquals("flower", names[Faces.FLOWER])
    }

    @Test fun otherScreenSizes() {
        val small = Frames.read("f0000")
        for (w in listOf(1080, 1440)) {
            val b = java.awt.image.BufferedImage(w, 1600 * w / 720, java.awt.image.BufferedImage.TYPE_INT_RGB)
            b.createGraphics().run { setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION, java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC); drawImage(Sprites.frame, 0, 0, b.width, b.height, null) }
            val s = ScreenReader.read(Frames.toPixels(b))
            assertEquals(34, s.tiles.size); assertEquals(w / 720f, s.scale, 0.001f)
            for (t in small.tiles) assertTrue(s.tiles.any { abs(it.x - t.x) <= 3 && abs(it.y - t.y) <= 3 && it.free == t.free })
        }
    }

    @Test fun dialogs() {
        val lost = Frames.read("f1248"); assertTrue(!lost.playing)
        val no = BotEngine.dialogButton(lost.buttons)!!
        assertTrue("No, thanks and never Continue", !no.green && no.cy in 1230f..1280f)
        val again = BotEngine.dialogButton(Frames.read("f1404").buttons)!!
        assertTrue("Restart", again.green && again.cy in 950f..1020f)
        assertNull(BotEngine.dialogButton(Frames.read("f0000").buttons))
    }

    @Test fun shuffleButton() {
        val at = Shuffle.find(Frames.image("f0336")); assertNotNull(at)
        assertEquals(503f, at!!.first, 12f); assertEquals(1411f, at.second, 15f)
    }
}
