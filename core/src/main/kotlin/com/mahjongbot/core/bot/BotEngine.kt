package com.mahjongbot.core.bot

import com.mahjongbot.core.game.Board
import com.mahjongbot.core.game.Heights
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

    /** [raw]: types of the tiles of the board and of the tray as the pictures show them, before leftover ones are paired. */
    private class Position(val screen: Screen, val board: Board, val tray: IntArray, val capacity: Int, val hidden: Int, val raw: List<Int>, val rawTray: List<Int>)
    private class Tap(val x: Int, val y: Int, val type: Int)

    private val faces = Faces()
    private val deal = Deal({ size?.w ?: 76 }, { size?.h ?: 93 })
    private var size: ScreenReader.Size? = null
    private var box: Tray? = null
    /** Tiles that should be in the tray once everything has landed; -1 = unknown. */
    private var expected = -1
    private var lastTap = 0L
    private var losses = 0
    private var shuffles = 0
    private var missed = 0
    /** The dialog after a lost game was there; else "Home" and a green button mean that the level is won. */
    private var lost = false
    /** When the tiles of pairs that are vanishing will be gone. Until then they need their places in the tray. */
    private val vanishing = ArrayList<Long>()
    /** What the bot has put into the tray; null = unknown. More reliable than the small pictures. */
    private var memory: List<Int>? = null
    /** Nobody has checked yet if these taps have worked. */
    private var unchecked = emptyList<Tap>()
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

    private fun begin() { expected = -1; memory = null; unchecked = emptyList(); fresh = true; size = null; box = null; missed = 0; losses = 0; lost = false; vanishing.clear() }

    private fun need() = device() ?: throw IllegalStateException("Dịch vụ trợ năng chưa bật / Accessibility service is off")

    // ------------------------------------------------------------------ looking

    private suspend fun look(): Screen? {
        ui.beforeCapture()
        val img = try { need().screenshot() } finally { ui.afterCapture() }
        if (img == null) { need().pause(300); return null }
        val s = ScreenReader.read(img, size, box)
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
        val w = s.tiles[0].w; val h = s.tiles[0].h
        var types = s.tiles.map { faces.type(it.face) }
        // taps the game has ignored: the same tile is still there
        for (t in unchecked) {
            val i = s.tiles.indexOfFirst { it.free && Heights.near(it.x, it.y, t.x, t.y) }
            if (i < 0 || types[i] != t.type) continue
            memory = null
            if (deal.type(t.x, t.y) != t.type) deal.untake(t.x, t.y)
        }
        unchecked = emptyList()
        var held = memory?.takeIf { it.size == tray.full.size && !fresh } ?: faces.tray(tray.full, types.toSet())
        // equal tiles would have vanished
        for (i in held.indices) for (j in 0 until i) if (held[i] == held[j]) {
            ui.trace("two of type ${held[i]} stay in the tray: they are different")
            faces.notEqual(tray.full[i], tray.full[j]); deal.clear(); fresh = true
            types = s.tiles.map { faces.type(it.face) }; held = tray.full.map { faces.type(it) }
        }
        val seen = s.tiles.mapIndexed { i, t -> Deal.Seen(t.x, t.y, types[i], t.free) }
        val maybe = fresh; fresh = false
        when (deal.compare(seen, maybe)) {
            Deal.Change.NONE -> Unit
            Deal.Change.RESTARTED -> { deal.restart(); newGame("same deal, ${deal.size} tiles known") }
            Deal.Change.OTHER_LEVEL -> { deal.clear(); newGame("${s.tiles.size} tiles, ${s.fragments.size} covered") }
        }
        deal.learn(seen)
        types = s.tiles.mapIndexed { i, t -> deal.type(t.x, t.y) ?: types[i] }
        // covered tiles: some can be seen in part, others are only remembered
        val below = deal.below(seen)
        val parts = s.fragments.filter { f -> below.none { Heights.near(it.x, it.y, f.x, f.y) } }
        val whole = s.tiles.mapIndexed { i, t -> Heights.Whole(t.x, t.y, types[i], t.free, deal.complete(t.x, t.y)) }
        val all = Heights.tiles(whole, below, parts.map { it.x to it.y }, w, h)
        val covered = below.map { it.type }
        val hidden = all.count { it.type == Tile.UNKNOWN }
        // only if nothing can be below; or if nothing else is left to do
        val flat = !deal.deep && all.all { it.z == 1 }
        val sure = hidden == 0 && (flat || s.tiles.all { deal.complete(it.x, it.y) } || s.tiles.size <= 8 && below.isEmpty())
        val groups = if (sure) faces.groups(types + covered + held, if (flat) 4 else 2) else emptyMap()
        // two of a group in the tray that are still there don't match
        for (i in held.indices) for (j in 0 until i) if ((groups[held[i]] ?: held[i]) == (groups[held[j]] ?: held[j])) { faces.notEqual(held[i], held[j]); return position(s) }
        fun g(t: Int) = groups[t] ?: t
        val tiles = all.map { if (g(it.type) == it.type) it else Tile(it.x, it.y, g(it.type), it.covered, it.bright, it.z, it.rank) }
        if (groups.isNotEmpty()) ui.trace("left over, so they match: $groups")
        ui.trace("tiles ${s.tiles.mapIndexed { i, t -> "${t.x},${t.y}${if (t.free) "*" else ""}${if (all[i].z > 1) "^${all[i].z}" else ""}" }.joinToString(" ")} types $types covered $covered hidden $hidden tray $held${if (memory != null) " remembered" else ""}")
        expected = held.size; memory = held
        return Position(s, Board(tiles, w, h), held.map(::g).toIntArray(), tray.slots.size, hidden, all.map { it.type }, held)
    }

    private fun newGame(what: String) {
        shuffles = 0; missed = 0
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
        val tray = ArrayList(p.tray.toList()); val raw = ArrayList(p.rawTray)
        val gone = HashSet<Int>()
        var at = 0; var sure = true
        while (at < taps.size) {
            // the game refuses tiles while the tray is full, even if a pair in it is about to vanish
            while (true) {
                vanishing.removeAll { it <= dev.now() }
                if (tray.size + 2 * vanishing.size < p.capacity || vanishing.isEmpty()) break
                dev.pause((vanishing.minOrNull()!! - dev.now()).coerceAtLeast(20))
            }
            val batch = taps.subList(at, at + batch(p, taps, at, tray, if (sure) 0 else 1))
            ui.show(p.screen, taps.subList(at, minOf(taps.size, at + 4)).map { p.board.tiles[it].run { x + w / 2f to y + h / 2f } })
            ui.beforeTaps()
            try {
                dev.taps(FloatArray(batch.size * 2) { val t = p.board.tiles[batch[it / 2]]; (if (it % 2 == 0) t.x + w / 2f else t.y + h / 2f) * scale }, tuning.tapGapMs)
            } finally { ui.afterTaps() }
            lastTap = dev.now()
            for (i in batch) {
                gone += i
                p.board.tiles[i].run { deal.take(x, y) }
                val t = p.board.tiles[i].type; val k = tray.indexOf(t)
                if (k >= 0) { tray.removeAt(k); raw.removeAt(k); vanishing += lastTap + GONE_MS } else { tray += t; raw += p.raw[i] }
            }
            expected = tray.size; memory = ArrayList(raw)
            unchecked = batch.map { Tap(p.board.tiles[it].x, p.board.tiles[it].y, p.raw[it]) }
            at += batch.size
            if (at == taps.size) break
            dev.pause(LIFT_MS)
            sure = when (worked(p, batch, gone, tray.size)) { Result.FAILED -> return; Result.SURE -> true; Result.LIKELY -> false }
            unchecked = emptyList()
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

    /**
     * How many taps can be made without looking: the tray must not get full even if some of them are lost. [doubt]: earlier taps that
     * may be lost too.
     */
    private fun batch(p: Position, taps: List<Int>, from: Int, tray: List<Int>, doubt: Int): Int {
        var k = 1
        // all the tiles are in the tray for a while, also the pairs
        while (k < MAX_BATCH && from + k < taps.size && tray.size + 2 * vanishing.size + k < p.capacity) {
            for (made in 0 until (1 shl (k + 1))) {
                val t = ArrayList(tray)
                for (i in 0..k) if (made shr i and 1 == 1) {
                    val type = p.board.tiles[taps[from + i]].type
                    if (!t.remove(type)) t += type
                    if (t.size + doubt >= p.capacity) return k
                }
            }
            k++
        }
        return k
    }

    private enum class Result { SURE, LIKELY, FAILED }

    /**
     * Are the tiles really gone, and is everything else as it should be? If not, plan again. The more is in the tray, the more
     * depends on it: then wait until everything has landed and count.
     */
    private suspend fun worked(p: Position, batch: List<Int>, gone: Set<Int>, inTray: Int): Result {
        val dev = need(); val w = p.board.w; val h = p.board.h
        var newBefore = emptyList<SeenTile>()
        var attempt = -1; val count = inTray >= 2
        while (++attempt < 3 || count && attempt < 9 && dev.now() - lastTap < GONE_MS + 700) {
            val s = look() ?: return Result.FAILED
            if (s.buttons.isNotEmpty()) return Result.FAILED
            // still the same tile? what lay below it is at the same place now
            fun there(i: Int): Boolean {
                val t = p.board.tiles[i]; val now = s.tiles.firstOrNull { it.free && Heights.near(it.x, it.y, t.x, t.y) } ?: return false
                val twin = p.board.tiles.indices.any { j -> j !in gone && p.raw[j] == p.raw[i] && p.board.tiles[j].covered && Heights.near(p.board.tiles[j].x, p.board.tiles[j].y, t.x, t.y) }
                if (twin) return false
                val type = faces.peek(now.face)
                return type == p.raw[i] || type == null && i < p.screen.tiles.size && p.screen.tiles[i].face.distance(now.face) < Faces.LIMIT * 1.4f
            }
            val still = batch.filter(::there)
            val tray = s.tray
            val exact = tray != null && tray.full.size == inTray
            if (count && !exact) { dev.pause(60); continue }
            if (still.isEmpty() && tray != null) {
                // more in the tray than there should be: something didn't vanish
                val flying = maxOf(if (dev.now() - lastTap < LAND_MS + VANISH_MS) batch.size + 1 else 0, 2 * vanishing.count { it + 200 > dev.now() })
                if (tray.full.size > inTray + flying) {
                    // pairs vanish later on a slow phone
                    if (attempt < 2) { dev.pause(130); continue }
                     ui.trace("tray has ${tray.full.size} instead of $inTray"); return Result.FAILED }
                // tiles that fly by hide some, but not many
                val lost = p.board.tiles.indices.count { i -> i !in gone && !p.board.tiles[i].covered && s.tiles.none { t -> Heights.near(t.x, t.y, p.board.tiles[i].x, p.board.tiles[i].y) } }
                // tiles nobody knew of: at a new place, or below one that was taken
                val new = s.tiles.filter { t ->
                    val pile = p.board.tiles.indices.filter { Heights.near(t.x, t.y, p.board.tiles[it].x, p.board.tiles[it].y) }
                    if (pile.isEmpty()) p.board.tiles.any { abs(t.x - it.x) < w / 2 && abs(t.y - it.y) < h / 2 } else pile.all { it in gone || p.board.tiles[it].type == Tile.UNKNOWN }
                }
                // a tile that flies by looks new too, but it doesn't stay where it is
                if (new.any { t -> newBefore.any { abs(it.x - t.x) <= 3 && abs(it.y - t.y) <= 3 } }) { ui.trace("${new.size} tiles came to light"); return Result.FAILED }
                if (new.isNotEmpty() && attempt < 2) { newBefore = new; dev.pause(60); continue }
                if (lost <= MAX_LOST || attempt >= 2) { missed = 0; return if (lost > MAX_LOST) Result.FAILED else if (exact) Result.SURE else Result.LIKELY }
            }
            if (attempt == 2) ui.trace("taps without effect: $still")
            if (attempt >= 2 && !count) break
            dev.pause(130)
        }
        missed++; expected = -1; memory = null
        if (missed >= 4) ui.status("⚠ Game không nhận chạm / The game ignores the taps")
        if (missed >= 4) dev.pause(1500)
        return Result.FAILED
    }

    // ------------------------------------------------------------------ when it goes wrong

    /** Shuffles if the button shows a number that is known not to be zero: then it would play an ad. The tray stays as it is. */
    private suspend fun shuffle(p: Position): Boolean {
        if (!tuning.useShuffle || shuffles >= MAX_SHUFFLES) return false
        val at = Shuffle.find(p.screen.image) ?: run { ui.trace("no shuffle left"); return false }
        ui.status("🔀 Bí nước, xáo bài / Stuck, shuffling")
        shuffles++; deal.mixed = true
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
        // maybe something was misread: the free tile that looks most like one in the tray is the last chance
        val t = p.screen.tiles.filter { it.free }.minByOrNull { t -> p.screen.tray!!.full.minOfOrNull { it.distanceCovered(t.face) } ?: 9f } ?: return
        ui.status("😵 Bí nước, thua để chơi lại / Stuck, starting over")
        tap(t.cx * p.screen.scale, t.cy * p.screen.scale); expected = -1; memory = null
        deal.take(t.x, t.y)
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

    /** The two dialogs after a lost game, and the one after a won level. Never touches the "Continue" that plays an ad. */
    private suspend fun handleDialog(s: Screen): Boolean {
        val b = dialogButton(s.buttons) ?: return false
        if (!tuning.autoRestart || losses >= MAX_LOSSES) return false
        // it pops up with a bounce: wait until it stands still
        need().pause(400)
        val again = look() ?: return false
        val c = dialogButton(again.buttons) ?: return true
        if (c.green != b.green || abs(c.cx - b.cx) > 6 || abs(c.cy - b.cy) > 6) return true
        if (!c.green) { lost = true; ui.status("💀 Thua / Lost") }
        else if (lost) { lost = false; losses++; ui.status("🔁 Chơi lại (lần ${losses + 1}) / Trying again") }
        else { losses = 0; size = null; ui.status("➡️ Sang màn sau / Next level") }
        vanishing.clear()
        expected = -1; fresh = true; memory = null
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
        private const val MAX_SHUFFLES = 3
        /** Measured in the video: a tile lifts at once, flies for ~0.5 s, and a pair is gone ~0.5 s later. */
        private const val LIFT_MS = 170L
        private const val LAND_MS = 650L
        private const val VANISH_MS = 650L
        /** From the second tap of a pair until its places in the tray are free. */
        private const val GONE_MS = 1050L
        private const val SETTLE_MS = 4000L

        /**
         * "Continue" (green, ad) above "No, thanks" (red): the red one. "Home" (red) above "Restart" (lost) or "Continue" (won), both
         * green: the green one.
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
