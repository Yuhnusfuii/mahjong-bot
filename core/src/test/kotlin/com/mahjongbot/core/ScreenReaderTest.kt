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
            trays[n]?.let { want -> assertEquals(want, s.tray!!.full.map { names[faces.tray(listOf(it), names.keys).first()] }) }
        }
        assertEquals("one type for every face", names.size, names.values.toSet().size)
        assertEquals("flower", names[Faces.FLOWER])
    }

    /** Several layers: the rims of higher tiles cover edges of dark ones. */
    @Test fun level13() {
        for ((n, want) in Frames.level13) {
            val s = Frames.read(n); val faces = Faces(); val names = HashMap<Int, String>(); val types = HashMap<String, Int>()
            fun group(t: String) = when (t) { "mum", "bamboo", "orchid", "plum" -> "flower"; "spring", "summer" -> "season"; else -> t }
            assertEquals(n, want.size, s.tiles.size); assertTrue(n, s.fragments.isEmpty())
            for (t in want) {
                val m = s.tiles.firstOrNull { abs(it.x - t.x) <= 5 && abs(it.y - t.y) <= 5 }; val what = "$n ${t.x},${t.y} ${t.type}"
                assertNotNull(what, m); assertEquals(what, t.bright, m!!.free)
                val type = faces.type(m.face)
                assertEquals(what, group(t.type), names.getOrPut(type) { group(t.type) }); types[group(t.type)] = type
            }
            types["flower"]?.let { assertEquals(Faces.FLOWER, it) }; types["season"]?.let { assertEquals(Faces.SEASON, it) }
            // the round button of the phone lies on the second slot
            if (n == "h0090") assertEquals(listOf("wolf", "6b", "9b"), faces.tray(s.tray!!.full, names.keys).map { names[it] })
        }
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

    /** Another screen (9:16): the tray is smaller there, and in level 3 the tiles are so big that they cut through its rim. */
    @Test fun trayFullOfBigTiles() {
        for ((n, tiles) in listOf("m1" to 24, "m2" to 34, "m3" to 12)) { val s = Frames.read(n); assertEquals(n, tiles, s.tiles.size); assertEquals(n, 4, s.tray!!.slots.size); assertTrue(n, s.playing) }
        val s = Frames.read("m3"); val faces = Faces()
        assertEquals(listOf(true, false, false, true), s.tray!!.slots.map { it != null })
        fun type(x: Int, y: Int) = faces.type(s.tiles.first { abs(it.x - x) < 6 && abs(it.y - y) < 6 }.face)
        val dragon = type(37, 337); val bamboo = type(361, 593)
        assertEquals(listOf(dragon, bamboo), faces.tray(s.tray!!.full, setOf(dragon, bamboo, type(253, 209), type(359, 846))))
        assertEquals("the level is won: Continue leads to the next one", true, BotEngine.dialogButton(Frames.read("mwin").buttons)?.green)
        assertEquals("the level is lost: Restart", true, BotEngine.dialogButton(Frames.read("mlost").buttons)?.green)
    }

    /** In a level with big tiles the tray lies on half of the first row. */
    @Test fun tilesUnderTheTray() {
        val s = Frames.read("m10"); val faces = Faces(); assertEquals(27, s.tiles.size)
        fun at(x: Int, y: Int) = s.tiles.single { abs(it.x - x) < 6 && abs(it.y - y) < 6 }
        val types = s.tiles.associateWith { faces.type(it.face) }
        assertTrue(at(209, 150).free); assertTrue(!at(311, 153).free); assertTrue(at(412, 150).free)
        assertEquals("plum", Faces.FLOWER, types[at(209, 150)]); assertEquals("circles", types[at(311, 270)], types[at(311, 153)]); assertEquals("panda", types[at(310, 632)], types[at(412, 150)])
        // stuck without the dragon below the tray, which matches the one in it
        val b = Frames.read("m10b"); val dragon = faces.type(b.tiles.single { abs(it.x - 414) < 6 && it.y < 160 }.face)
        assertEquals(dragon, faces.tray(b.tray!!.full, b.tiles.map { faces.type(it.face) }.toSet())[0])
        // the last tile of a level
        assertEquals(1, ScreenReader.read(Frames.image("m8end"), ScreenReader.Size(86, 104)).tiles.count { it.free })
    }

    @Test fun seasonsAndShuffles() {
        val s = Frames.read("m9"); val faces = Faces()
        assertEquals("fall and winter", 2, s.tiles.count { faces.type(it.face) == Faces.SEASON })
        assertNotNull("three left", Shuffle.find(Frames.image("m8end")))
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
        assertNotNull("one left", Shuffle.find(Frames.image("h0090")))
    }
}
