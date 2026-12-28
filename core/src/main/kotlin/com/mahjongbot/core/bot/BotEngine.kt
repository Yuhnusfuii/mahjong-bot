package com.mahjongbot.core.bot

import com.mahjongbot.core.game.Board
import com.mahjongbot.core.game.Plan
import com.mahjongbot.core.game.Solver
import com.mahjongbot.core.game.Tile
import com.mahjongbot.core.vision.Button
import com.mahjongbot.core.vision.PixelImage
import com.mahjongbot.core.vision.Screen
import com.mahjongbot.core.vision.ScreenReader
import com.mahjongbot.core.vision.SeenTile
import com.mahjongbot.core.vision.Shuffle
import com.mahjongbot.core.vision.Tray
import java.util.Random
import kotlin.math.abs
import kotlin.math.roundToInt

/** Looks at the screen, plans, taps, and checks that every tap has worked. */
class BotEngine(private val tuning: Tuning, private val ui: Ui, private val device: () -> Device?) {

    interface Device {
        suspend fun screenshot(): PixelImage?
        fun now(): Long
        suspend fun pause(ms: Long)
        /** Taps one after another, [gapMs] apart. In screen pixels: x, y, x, y... */
        suspend fun taps(points: FloatArray, gapMs: Long): Boolean
    }

    interface Ui {
        fun status(text: String)
        fun trace(text: String)
        /** What is on the screen, and which tiles will be taken next (centers in picture pixels). */
        fun show(screen: Screen?, next: List<Pair<Float, Float>>)
        suspend fun beforeCapture()
        suspend fun afterCapture()
        suspend fun beforeTaps()
        suspend fun afterTaps()
    }

    interface Tuning {
        val tapGapMs: Long
        /** Start again after a lost game. */
        val autoRestart: Boolean
        /** Use the shuffle button when nothing else helps. */
        val useShuffle: Boolean
    }

    private class Spot(val x: Int, val y: Int, val type: Int, val free: Boolean)
    private class Position(val screen: Screen, val board: Board, val tray: IntArray, val capacity: Int, val hidden: Int)

    private val faces = Faces()
    private val deal = Deal()
    private var size: ScreenReader.Size? = null
    private var box: Tray? = null
    /** Tiles that should be in the tray once everything has landed; -1 = unknown. */
    private var expected = -1
    private var lastTap = 0L
    private var losses = 0
    private var shuffled = false
    private var missed = 0
    private val random = Random(1)
    /** Something else than the game was on the screen, so this may be another one. */
    private var fresh = true

    // ------------------------------------------------------------------ commands

    suspend fun auto() {
        begin()
        var idle = 0; var seenPlaying = false
        while (true) {
            val s = look() ?: continue
            if (!s.playing) {
                if (++idle >= 4) { fresh = true; expected = -1 }
                ui.show(null, emptyList())
                if (handleDialog(s)) { idle = 0; continue }
                if (seenPlaying && idle == 3) ui.status("⏳ Chờ màn chơi / Waiting for a level")
                if (!seenPlaying && idle == 3) ui.status("⏳ Không thấy bàn chơi / No board on the screen")
                need().pause(if (idle < 20) 350 else 1200)
                continue
            }
            idle = 0; seenPlaying = true
            val p = settle() ?: continue
            play(p, Int.MAX_VALUE)
        }
    }

    suspend fun step() {
        begin()
        val p = settle() ?: run { ui.status("❌ Không thấy bàn chơi / No board on the screen"); return }
        play(p, 1)
    }

    private fun begin() { expected = -1; fresh = true; size = null; box = null; missed = 0; losses = 0 }

    private fun need() = device() ?: throw IllegalStateException("Dịch vụ trợ năng chưa bật / Accessibility service is off")

    // ------------------------------------------------------------------ looking

    private suspend fun look(known: Boolean = false): Screen? {
        ui.beforeCapture()
        val img = try { need().screenshot() } finally { ui.afterCapture() }
        if (img == null) { need().pause(300); return null }
        // the place of the tray only helps while tiles are flying
        val s = ScreenReader.read(img, size, if (known) box else null)
        if (s.tray != null) box = s.tray
        return s
    }

    /** Waits until nothing moves any more, then tells what is where. Null if there is no board. */
    private suspend fun settle(): Position? {
        val dev = need(); val start = dev.now()
        var last: Screen? = null; var lost = 0; var same = 0
        while (true) {
            val s = look()
            if (s == null || !s.playing) {
                // a flying tile hides the border of the tray for a moment
                if (++lost > 4) return null
                dev.pause(120); last = null; continue
            }
            val before = last; last = s
            val late = dev.now() - start > SETTLE_MS
            if (before == null) continue
            same = if (still(before, s)) same + 1 else 0
            if (late || same > 0 && (expected < 0 || s.tray!!.full.size == expected && dev.now() - lastTap > LAND_MS) || same > 2) return position(s)
            dev.pause(60)
        }
    }

    private fun still(a: Screen, b: Screen): Boolean {
        if (a.tiles.size != b.tiles.size || a.tray!!.slots.map { it == null } != b.tray!!.slots.map { it == null }) return false
        return b.tiles.all { t -> a.tiles.any { abs(it.x - t.x) <= 3 && abs(it.y - t.y) <= 3 && it.free == t.free } }
    }

    private fun position(s: Screen): Position {
        val tray = s.tray!!
        if (s.tiles.size >= 4) size = ScreenReader.Size(s.tiles[0].w, s.tiles[0].h)
        var types = s.tiles.map { faces.type(it.face) }
        var held = tray.full.map { faces.trayType(it) }
        // equal tiles would have vanished
        for (i in held.indices) for (j in 0 until i) if (held[i] == held[j]) {
            ui.trace("two of type ${held[i]} stay in the tray: they are different")
            faces.notEqual(tray.full[i], tray.full[j]); deal.clear(); fresh = true
            types = s.tiles.map { faces.type(it.face) }; held = tray.full.map { faces.type(it) }
        }
        val seen = s.tiles.mapIndexed { i, t -> Triple(t.x, t.y, types[i]) }
        val maybe = fresh; fresh = false
        when (deal.compare(seen, maybe)) {
            Deal.Change.NONE -> Unit
            Deal.Change.RESTARTED -> { deal.restart(); newGame("same deal, ${deal.size} tiles known") }
            Deal.Change.OTHER_LEVEL -> { deal.clear(); newGame("${s.tiles.size} tiles, ${s.fragments.size} covered") }
        }
        deal.learn(seen)
        types = s.tiles.mapIndexed { i, t -> deal.type(t.x, t.y) ?: types[i] }
        val w = s.tiles[0].w; val h = s.tiles[0].h
        // covered tiles: some can be seen in part, others are only remembered
        val below = ArrayList(deal.below(seen))
        for (g in below.toList()) if (s.tiles.none { abs(it.x - g.x) < w && abs(it.y - g.y) < h }) { deal.forget(g); below -= g }
        val parts = s.fragments.filter { f -> below.none { abs(it.x - f.x) <= 7 && abs(it.y - f.y) <= 7 } }
        val covered = below.map { it.type } + parts.map { Tile.UNKNOWN }
        val hidden = covered.count { it == Tile.UNKNOWN }
        // only if nothing can be below; or if nothing else is left to do
        val whole = hidden == 0 && (!deal.deep && flat(s) || s.tiles.size <= 8 && below.isEmpty())
        val groups = if (whole) faces.groups(types + covered + held) else emptyMap()
        // two of a group in the tray that are still there don't match
        for (i in held.indices) for (j in 0 until i) if ((groups[held[i]] ?: held[i]) == (groups[held[j]] ?: held[j])) { faces.notEqual(held[i], held[j]); return position(s) }
        fun g(t: Int) = groups[t] ?: t
        val tiles = s.tiles.mapIndexed { i, t -> Tile(t.x, t.y, g(types[i]), false, t.free) } +
            below.map { Tile(it.x, it.y, g(it.type), true, false, rank = it.rank) } +
            parts.map { Tile(it.x, it.y, Tile.UNKNOWN, true, false) }
        if (groups.isNotEmpty()) ui.trace("left over, so they match: $groups")
        ui.trace("tiles ${s.tiles.joinToString(" ") { "${it.x},${it.y}${if (it.free) "*" else ""}" }} types $types covered $covered tray $held")
        expected = held.size
        return Position(s, Board(tiles, w, h), held.map(::g).toIntArray(), tray.slots.size, hidden)
    }

    /** Tiles of higher layers are shifted a little, so they don't fit into one grid. */
    private fun flat(s: Screen): Boolean {
        val w = s.tiles[0].w; val h = s.tiles[0].h
        fun fits(v: List<Int>, step: Float) = v.distinct().all { a -> v.all { b -> val k = abs(a - b) / step; abs(k - k.roundToInt()) * step <= 4.5f + 0.01f * abs(a - b) } }
        return s.fragments.isEmpty() && fits(s.tiles.map { it.x }, w * 1.172f / 2) && fits(s.tiles.map { it.y }, h * 1.142f / 2)
    }

    private fun newGame(what: String) {
        shuffled = false; missed = 0
        ui.trace("new game: $what")
    }

    // ------------------------------------------------------------------ playing

    private suspend fun play(p: Position, most: Int) {
        // in another try, go where nobody has looked yet
        val worth = FloatArray(p.board.n) { i -> p.board.tiles[i].run { if (deal.opened(x, y)) 0.25f else 1.2f * Solver.PROGRESS } * (1 + minOf(losses, 4) * 0.3f * random.nextFloat()) }
        val solver = Solver(p.board, p.tray, p.capacity, worth)
        val plan = solver.solve(PLAN_MS)
        val n = p.board.n
        ui.trace("plan ${plan.taps} complete ${plan.complete} reveals ${plan.reveals} ${plan.ms} ms")
        ui.status(when {
            plan.complete -> "🧠 $n quân, ${plan.taps.size} nước là xong / $n tiles, solved"
            plan.reveals -> "🔍 $n quân, mở quân bị che (${p.hidden}) / revealing covered tiles"
            else -> "🔍 $n quân, dò quân khuất / looking for hidden tiles"
        })
        // Not solved doesn't mean lost: tiles may be hidden. So shuffle only when nothing can be taken any more.
        if (plan.taps.isEmpty() && most > 1) { if (!shuffle(p)) giveUp(p); return }
        if (plan.taps.isEmpty()) return
        follow(p, plan, most)
    }

    private suspend fun follow(p: Position, plan: Plan, most: Int) {
        val dev = need(); val scale = p.screen.scale
        val w = p.board.w; val h = p.board.h
        val taps = plan.taps.take(most)
        val tray = ArrayList(p.tray.toList())
        val gone = HashSet<Int>()
        var at = 0
        while (at < taps.size) {
            val batch = taps.subList(at, at + batch(p, taps, at, tray))
            ui.show(p.screen, taps.subList(at, minOf(taps.size, at + 4)).map { p.board.tiles[it].run { x + w / 2f to y + h / 2f } })
            ui.beforeTaps()
            try {
                dev.taps(FloatArray(batch.size * 2) { val t = p.board.tiles[batch[it / 2]]; (if (it % 2 == 0) t.x + w / 2f else t.y + h / 2f) * scale }, tuning.tapGapMs)
            } finally { ui.afterTaps() }
            lastTap = dev.now()
            for (i in batch) {
                gone += i
                p.board.tiles[i].run { deal.take(x, y) }
                val t = p.board.tiles[i].type
                if (!tray.remove(t)) tray += t
            }
            expected = tray.size
            at += batch.size
            if (at == taps.size) break
            dev.pause(LIFT_MS)
            if (!worked(p, batch, gone, tray.size)) return
        }
        if (plan.complete && most == Int.MAX_VALUE) {
            dev.pause(LAND_MS)
            val s = look()
            if (s != null && !s.playing && s.buttons.isEmpty()) {
                ui.status("🎉 Xong màn, chờ màn sau / Level done, waiting for the next one")
                losses = 0; expected = -1; size = null; fresh = true
            }
        }
    }

    /** How many taps can be made without looking: the tray must not get full even if some of them are lost. */
    private fun batch(p: Position, taps: List<Int>, from: Int, tray: List<Int>): Int {
        var k = 1
        while (k < MAX_BATCH && from + k < taps.size) {
            for (made in 0 until (1 shl (k + 1))) {
                val t = ArrayList(tray)
                for (i in 0..k) if (made shr i and 1 == 1) {
                    val type = p.board.tiles[taps[from + i]].type
                    if (!t.remove(type)) t += type
                    if (t.size >= p.capacity) return k
                }
            }
            k++
        }
        return k
    }

    /** Are the tiles really gone, and is everything else as it should be? If not, plan again. */
    private suspend fun worked(p: Position, batch: List<Int>, gone: Set<Int>, inTray: Int): Boolean {
        val dev = need(); val w = p.board.w; val h = p.board.h
        var newBefore = emptyList<SeenTile>()
        repeat(3) { attempt ->
            val s = look(known = true) ?: return false
            if (s.buttons.isNotEmpty()) return false
            fun there(i: Int): Boolean { val t = p.board.tiles[i]; return s.tiles.any { it.free && abs(it.x - t.x) <= 5 && abs(it.y - t.y) <= 5 } }
            val still = batch.filter(::there)
            val tray = s.tray
            if (still.isEmpty() && tray != null) {
                // more in the tray than there should be: something didn't vanish
                val flying = if (dev.now() - lastTap < LAND_MS + VANISH_MS) batch.size + 1 else 0
                if (tray.full.size > inTray + flying) {
                    // pairs vanish later on a slow phone
                    if (attempt < 2) { dev.pause(130); return@repeat }
                     ui.trace("tray has ${tray.full.size} instead of $inTray"); return false }
                // tiles that fly by hide some, but not many
                val lost = p.board.tiles.indices.count { i -> i !in gone && !p.board.tiles[i].covered && s.tiles.none { t -> abs(t.x - p.board.tiles[i].x) <= 6 && abs(t.y - p.board.tiles[i].y) <= 6 } }
                val new = s.tiles.filter { t -> p.board.tiles.indices.none { i -> abs(t.x - p.board.tiles[i].x) <= 6 && abs(t.y - p.board.tiles[i].y) <= 6 } && p.board.tiles.any { abs(t.x - it.x) < w / 2 && abs(t.y - it.y) < h / 2 } }
                // a tile that flies by looks new too, but it doesn't stay where it is
                if (new.any { t -> newBefore.any { abs(it.x - t.x) <= 3 && abs(it.y - t.y) <= 3 } }) { deal.deep = true; ui.trace("${new.size} tiles came to light"); return false }
                if (new.isNotEmpty() && attempt < 2) { newBefore = new; dev.pause(60); return@repeat }
                if (lost <= MAX_LOST || attempt == 2) { missed = 0; return lost <= MAX_LOST }
            }
            if (attempt == 2) ui.trace("taps without effect: $still")
            dev.pause(130)
        }
        missed++; expected = -1
        if (missed >= 4) ui.status("⚠ Game không nhận chạm / The game ignores the taps")
        if (missed >= 4) dev.pause(1500)
        return false
    }

    // ------------------------------------------------------------------ when it goes wrong

    /** Shuffles if the button shows a number that is known to be more than one: at zero it would play an ad. */
    private suspend fun shuffle(p: Position): Boolean {
        if (!tuning.useShuffle || shuffled) return false
        val at = Shuffle.find(p.screen.image) ?: run { ui.trace("no shuffle left"); return false }
        ui.status("🔀 Bí nước, xáo bài / Stuck, shuffling")
        shuffled = true; deal.mixed = true
        tap(at.first * p.screen.scale, at.second * p.screen.scale)
        need().pause(1800)
        expected = p.tray.size
        return true
    }

    /** Nothing can be won any more. The game only ends when the tray is full. */
    private suspend fun giveUp(p: Position) {
        if (!tuning.autoRestart || losses >= MAX_LOSSES) {
            ui.status("😵 Bí nước, hãy chơi lại màn / Stuck, please restart the level")
            waitForChange(p); return
        }
        val t = p.screen.tiles.firstOrNull { it.free } ?: return
        ui.status("😵 Bí nước, thua để chơi lại / Stuck, starting over")
        tap(t.cx * p.screen.scale, t.cy * p.screen.scale); expected = -1
        need().pause(500)
    }

    private suspend fun waitForChange(p: Position) {
        while (true) {
            need().pause(1500)
            val s = look() ?: continue
            if (!s.playing || !still(p.screen, s)) return
        }
    }

    private suspend fun tap(x: Float, y: Float) {
        ui.beforeTaps()
        try { need().taps(floatArrayOf(x, y), 0) } finally { ui.afterTaps() }
        lastTap = need().now()
    }

    /** The two dialogs after a lost game. Never touches "Continue": it plays an ad. */
    private suspend fun handleDialog(s: Screen): Boolean {
        val b = dialogButton(s.buttons) ?: return false
        if (!tuning.autoRestart || losses >= MAX_LOSSES) return false
        // it pops up with a bounce: wait until it stands still
        need().pause(400)
        val again = look() ?: return false
        val c = dialogButton(again.buttons) ?: return true
        if (c.green != b.green || abs(c.cx - b.cx) > 6 || abs(c.cy - b.cy) > 6) return true
        if (c.green) { losses++; ui.status("🔁 Chơi lại (lần ${losses + 1}) / Trying again") } else ui.status("💀 Thua / Lost")
        expected = -1; fresh = true
        tap(c.cx * again.scale, c.cy * again.scale)
        need().pause(1200)
        return true
    }

    companion object {
        const val DEFAULT_TAP_GAP_MS = 260L
        private const val PLAN_MS = 2500L
        private const val MAX_BATCH = 3
        private const val MAX_LOST = 3
        private const val MAX_LOSSES = 15
        /** Measured in the video: a tile lifts at once, flies for ~0.5 s, and a pair is gone ~0.5 s later. */
        private const val LIFT_MS = 170L
        private const val LAND_MS = 650L
        private const val VANISH_MS = 650L
        private const val SETTLE_MS = 4000L

        /**
         * "Continue" (green, ad) above "No, thanks" (red): the red one. "Home" (red) above "Restart" (green): the green one.
         * Sizes and distances are checked, so that an ad with colored buttons isn't taken for one of them.
         */
        fun dialogButton(all: List<Button>): Button? {
            if (all.size != 2) return null
            val (a, b) = all
            if (a.green == b.green || abs(a.cx - b.cx) > a.w * 0.05f) return null
            val gap = (b.cy - a.cy) / a.w; val ratio = b.w / a.w.toFloat()
            return if (a.green) b.takeIf { gap in 0.32f..0.46f && ratio in 0.7f..0.92f } else b.takeIf { gap in 0.36f..0.52f && ratio in 0.9f..1.1f }
        }
    }
}
