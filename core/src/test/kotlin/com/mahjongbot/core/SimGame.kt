package com.mahjongbot.core

import com.mahjongbot.core.bot.BotEngine
import com.mahjongbot.core.vision.PixelImage
import com.mahjongbot.core.vision.Screen
import kotlinx.coroutines.runBlocking
import java.awt.Color
import java.awt.GradientPaint
import java.awt.RenderingHints
import java.awt.geom.RoundRectangle2D
import java.awt.image.BufferedImage
import java.util.Random
import javax.imageio.ImageIO
import kotlin.math.roundToInt

/** The tiles of the video, cut out of its first frame. */
object Sprites {
    const val W = 86; const val H = 105
    val frame: BufferedImage = ImageIO.read(Sprites::class.java.getResource("/frames/f0000.jpg"))
    val names = Frames.all.distinct()
    private const val DIM = 0.525f

    private fun cut(x: Int, y: Int): BufferedImage {
        val b = BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB)
        val g = b.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
        g.fill(RoundRectangle2D.Float(0f, 0f, W.toFloat(), H.toFloat(), 26f, 26f))
        g.composite = java.awt.AlphaComposite.SrcIn
        g.drawImage(frame, -(x - 1), -(y - 1), null); g.dispose()
        return b
    }

    private fun times(b: BufferedImage, f: Float) = BufferedImage(W, H, BufferedImage.TYPE_INT_ARGB).also { o ->
        for (y in 0 until H) for (x in 0 until W) {
            val p = b.getRGB(x, y)
            fun c(s: Int) = ((p shr s and 255) * f).roundToInt().coerceIn(0, 255) shl s
            o.setRGB(x, y, (p and (255 shl 24)) or c(16) or c(8) or c(0))
        }
    }

    val bright: Map<String, BufferedImage>
    val dim: Map<String, BufferedImage>

    init {
        val tiles = Frames.read("f0000").tiles
        fun x(t: com.mahjongbot.core.vision.SeenTile) = 45 + ((t.x - 45) / 90.2f).roundToInt() * 90.2f
        fun y(t: com.mahjongbot.core.vision.SeenTile) = 505 + ((t.y - 505) / 106f).roundToInt() * 106.2f
        bright = names.associateWith { n ->
            val t = tiles.filter { Frames.type(it) == n }.let { l -> l.firstOrNull { it.free } ?: l.first() }
            cut(x(t).roundToInt() + 1, y(t).roundToInt() + 1).let { if (t.free) it else times(it, 1 / DIM) }
        }
        dim = bright.mapValues { times(it.value, DIM) }
    }

    /** The scene without the tiles. */
    val empty: BufferedImage by lazy {
        val b = BufferedImage(frame.width, frame.height, BufferedImage.TYPE_INT_RGB)
        val g = b.createGraphics(); g.drawImage(frame, 0, 0, null)
        g.paint = GradientPaint(0f, 490f, Color(60, 130, 165), 0f, 800f, Color(120, 180, 90)); g.fillRect(30, 490, 660, 330)
        g.paint = GradientPaint(0f, 820f, Color(236, 208, 170), 0f, 1160f, Color(180, 110, 70)); g.fillRect(30, 820, 660, 340)
        g.color = Color(176, 40, 58); g.fillRect(120, 490, 70, 420); g.fillRect(540, 490, 70, 420)
        g.color = Color(214, 236, 246); g.fillRect(30, 700, 60, 130)
        g.dispose(); b
    }
}

/** The game with pictures and a virtual clock: tiles fly, pairs vanish, a full tray opens the dialogs. */
class SimGame(
    private val level: Level, private val names: List<String>, seed: Long = 1, private val lose: Double = 0.0,
    private val width: Int = 720, private val offX: Int = 47, private val offY: Int = 507,
    /** The round button that some phones let float over everything, here over the second slot of the tray. */
    private val floating: Boolean = false,
) : BotEngine.Device {
    private class Fly(val c: Level.Cell, val from: Long, val slot: Int, var goneAt: Long = Long.MAX_VALUE)

    private val r = Random(seed)
    private var time = 0L
    private var rest = level.cells
    private val flying = ArrayList<Fly>()
    private var lostAt = -1L; private var ohNo = false
    var games = 1; private set
    var shots = 0; private set
    var ignored = 0; private set
    /** Taps while the tray was full of vanishing tiles: the game lifts the tile and puts it back. */
    var refused = 0; private set
    private var lifted: Level.Cell? = null; private var liftedAt = 0L
    var taps = 0; private set
    var adsTouched = 0; private set
    /** How often the shuffle button was used in this game. */
    var shuffled = 0; private set
    val left get() = rest.size
    val won get() = rest.isEmpty() && lostAt < 0

    private fun match(a: Int, b: Int) = names[a] == names[b] || names[a] in FLOWERS && names[b] in FLOWERS

    override fun now() = time
    override suspend fun pause(ms: Long) { time += ms }

    override suspend fun taps(points: FloatArray, gapMs: Long): Boolean {
        for (i in points.indices step 2) { if (i > 0) time += gapMs; tap(points[i] * 720 / width, points[i + 1] * 720 / width); time += 40 }
        return true
    }

    private fun px(c: Level.Cell) = offX + level.x(c)
    private fun py(c: Level.Cell) = offY + level.y(c)

    private fun tap(x: Float, y: Float) {
        taps++
        if (lostAt >= 0 && time > lostAt) {
            if (!ohNo) { if (x in 165f..555f && y in 1205f..1300f) ohNo = true; if (x in 120f..600f && y in 1020f..1150f) adsTouched++ }
            else if (x in 160f..560f && y in 915f..1045f) { rest = level.cells; flying.clear(); lostAt = -1; ohNo = false; games++; shuffled = 0 }
            return
        }
        if (y > 1340) {
            // three in every game, but the picture always shows 2, so a fourth use would be a mistake of the bot
            if (x in 445f..560f && y < 1475 && shuffled < 3) { shuffled++; val t = rest.map { it.type }.shuffled(r); rest = rest.mapIndexed { i, c -> Level.Cell(c.hx, c.hy, c.z, t[i]) } }
            else adsTouched++
            return
        }
        if (r.nextDouble() < lose) return
        val c = rest.filter { x >= px(it) && x < px(it) + Sprites.W && y >= py(it) && y < py(it) + Sprites.H }.maxByOrNull { it.z } ?: return
        if (!level.free(c, rest)) { ignored++; return }
        flying.removeAll { it.goneAt < time }
        if (flying.size >= 4) { refused++; lifted = c; liftedAt = time; return }
        rest = rest.filter { it !== c }
        val waiting = flying.filter { it.goneAt == Long.MAX_VALUE }
        val slot = (0..3).first { s -> flying.none { it.slot == s } || s == 3 }
        val f = Fly(c, time, slot); flying += f
        val partner = waiting.firstOrNull { match(it.c.type, c.type) }
        if (partner != null) { f.goneAt = time + 950; partner.goneAt = time + 950 }
        else if (waiting.size == 3) lostAt = time + 600
    }

    override suspend fun screenshot(): PixelImage {
        shots++; time += 340
        return Frames.toPixels(draw())
    }

    /** What a perfect reader would see. */
    fun truth() = rest.map { c -> com.mahjongbot.core.game.Tile(px(c).roundToInt(), py(c).roundToInt(), c.type, rest.any { level.covers(it, c) }, level.free(c, rest), c.z) }

    fun draw(): BufferedImage {
        val b = BufferedImage(720, 1600, BufferedImage.TYPE_INT_RGB); val g = b.createGraphics()
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR)
        if (lostAt in 0 until time) {
            g.drawImage(ImageIO.read(javaClass.getResource(if (ohNo) "/frames/f1404.jpg" else "/frames/f1248.jpg")), 0, 0, null)
        } else {
            g.drawImage(Sprites.empty, 0, 0, null)
            for (c in rest.sortedWith(compareBy({ it.z }, { it.hy }, { it.hx }))) {
                val s = (if (level.free(c, rest)) Sprites.bright else Sprites.dim).getValue(names[c.type])
                if (c === lifted && time - liftedAt < 450) g.drawImage(s, px(c).roundToInt() - 4, py(c).roundToInt() - 5, 95, 115, null)
                else g.drawImage(s, px(c).roundToInt(), py(c).roundToInt(), null)
            }
            for (f in flying) if (time < f.goneAt) {
                val k = ((time - f.from) / 480f).coerceIn(0f, 1f); val tx = 227 + 68.5f * f.slot; val ty = 132f
                val x = px(f.c) + (tx - px(f.c)) * k; val y = py(f.c) + (ty - py(f.c)) * k; val z = if (k >= 1) 0.72f else 1.2f
                g.drawImage(Sprites.bright.getValue(names[f.c.type]), x.roundToInt(), y.roundToInt(), (Sprites.W * z).roundToInt(), (Sprites.H * z).roundToInt(), null)
            }
        }
        if (floating) { g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON)
            g.color = Color(70, 60, 60, 150); g.fillOval(296, 76, 82, 82)
            g.stroke = java.awt.BasicStroke(4f); g.color = Color(255, 255, 255, 150); for (x in listOf(311, 341)) for (y in listOf(91, 121)) g.drawRoundRect(x, y, 20, 20, 10, 10) }
        g.dispose()
        if (width == 720) return b
        return BufferedImage(width, 1600 * width / 720, BufferedImage.TYPE_INT_RGB).also { o -> o.createGraphics().run {
            setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC); drawImage(b, 0, 0, o.width, o.height, null); dispose() } }
    }

    companion object {
        val FLOWERS = setOf("mum", "bamboo")
        /** A random level with the faces of the video. */
        fun random(seed: Long, layers: Int, lose: Double = 0.0, width: Int = 720): SimGame {
            val names = Sprites.names.filter { it !in FLOWERS }
            return SimGame(Level.random(seed, layers, names.size), names, seed, lose, width)
        }
        /** Tiles in piles, like in level 13, on a phone with a floating button. */
        fun piles(seed: Long, layers: Int, lose: Double = 0.0): SimGame {
            val names = Sprites.names.filter { it !in FLOWERS }
            return SimGame(Level.piles(seed, layers, names.size), names, seed, lose, floating = true)
        }
        /** Level 2 as in the video. */
        fun two(seed: Long = 1, lose: Double = 0.0, width: Int = 720): SimGame {
            val cells = Frames.read("f0000").tiles.map { t -> Level.Cell(((t.x - 45) / 45.1f).roundToInt(), ((t.y - 505) / 53f).roundToInt(), 0, Sprites.names.indexOf(Frames.type(t))) }
            return SimGame(Level(cells), Sprites.names, seed, lose, width)
        }
    }
}

/** Lets the bot play until the game is won, [maxGames] are over or the time is up. */
class Player(val game: SimGame, private val limitMs: Long = 400_000, private val maxGames: Int = 1, override val useShuffle: Boolean = false) : BotEngine.Ui, BotEngine.Tuning {
    class Over : RuntimeException()
    override val tapGapMs = BotEngine.DEFAULT_TAP_GAP_MS
    override val autoRestart = maxGames > 1
    val log = ArrayList<String>()
    override fun status(text: String) { log += "${game.now()} $text"; if (text.startsWith("🎉") || text.startsWith("😵") && !autoRestart) throw Over() }
    override fun trace(text: String) { log += "${game.now()}    $text" }
    override fun show(screen: Screen?, next: List<Pair<Float, Float>>) = Unit
    override suspend fun beforeCapture() { if (game.now() > limitMs || game.games > maxGames || idle > 8) throw Over(); if (game.won) idle++ }
    private var idle = 0
    override suspend fun afterCapture() = Unit
    override suspend fun beforeTaps() = Unit
    override suspend fun afterTaps() = Unit
    fun play(): Player { runBlocking { try { BotEngine(this@Player, this@Player) { game }.auto() } catch (_: Over) { } }; return this }
    override fun toString() = "left ${game.left}, games ${game.games}, taps ${game.taps}, ignored ${game.ignored}, refused ${game.refused}, shots ${game.shots}, ${game.now()} ms"
}
