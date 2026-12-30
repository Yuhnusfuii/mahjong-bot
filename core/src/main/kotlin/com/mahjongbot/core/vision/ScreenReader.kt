package com.mahjongbot.core.vision

import kotlin.math.abs
import kotlin.math.roundToInt

/** Finds tiles, tray and dialog buttons in a screenshot that is [WORK_WIDTH] pixels wide. */
object ScreenReader {
    const val WORK_WIDTH = 720

    class Size(val w: Int, val h: Int)

    /**
     * [hint]: size of the tiles in this level, if already known (few tiles don't tell it reliably).
     * [box]: where the tray was before; tiles in it or flying into it hide its border.
     */
    fun read(picture: PixelImage, hint: Size? = null, box: Tray? = null): Screen {
        val img = picture.scaledToWidth(WORK_WIDTH)
        val tray = findTray(img, box, hint)
        val buttons = findButtons(img)
        val top = tray?.let { it.y + it.h } ?: 0
        val bottom = (img.height * BOARD_END).toInt()
        val bright = Mask(img, 0, top, img.width, bottom) { r, g, b -> minOf(r, g, b) >= 206 }
        val dim = Mask(img, 0, top, img.width, bottom) { r, g, b ->
            val hi = maxOf(r, g, b); val lo = minOf(r, g, b); lo >= 108 && hi <= 162 && hi - lo <= 30
        }
        val parts = bright.parts(MIN_PART) + dim.parts(MIN_PART)
        val size = hint ?: tileSize(parts) ?: return Screen(img, emptyList(), emptyList(), tray, buttons)
        // what is bright lies on top of what is dark; of a dark tile below it a good part of the edges may still be visible
        val found = whole(bright, size, true).sortedByDescending { it.score } + whole(dim, size, false).sortedByDescending { it.score }
        val kept = ArrayList<Hit>()
        for (h in found) if (kept.none { overlap(it, h, size) > 0.12f }) kept += h
        kept += beside(dim, size, kept)
        // tiles that are partly under the tray
        val edge = tray?.let { it.y + (it.h * 1.15f).roundToInt() } ?: 0
        if (tray != null) kept += under(img, tray, edge, size, kept)
        val tiles = kept.map { SeenTile(it.x, it.y, size.w, size.h, it.free, Face.read(img, it.x.toFloat(), it.y.toFloat(), size.w.toFloat(), size.h.toFloat(), if (it.free) 1f else Face.DIM, if (it.y >= edge) 0 else ((edge + 2 - it.y) * Face.H / size.h).coerceIn(0, Face.H))) }
            .filter { it.face.ink > MIN_INK }
            .sortedWith(compareBy({ it.y / (size.h / 3) }, { it.x }))
        return Screen(img, tiles, fragments(img, dim, size, tiles), if (hint == null) findTray(img, box, size) else tray, buttons)
    }

    // ------------------------------------------------------------------ tiles

    private class Hit(val x: Int, val y: Int, val free: Boolean, val score: Float)

    private fun overlap(a: Hit, b: Hit, s: Size): Float {
        val w = s.w - abs(a.x - b.x); val h = s.h - abs(a.y - b.y)
        return if (w <= 0 || h <= 0) 0f else w * h / (s.w * s.h).toFloat()
    }

    /** All tiles of a level are equally big: the size that most of the parts have. */
    fun tileSize(parts: List<Part>): Size? {
        val like = parts.filter { it.h.toFloat() / it.w in 1.12f..1.42f && it.w >= WORK_WIDTH * 0.05f }
        val best = like.maxByOrNull { p -> like.sumOf { q -> if (close(p, q)) q.w.toDouble() * q.h else 0.0 } } ?: return null
        val same = like.filter { close(best, it) }
        return Size(same.map { it.w }.sorted()[same.size / 2], same.map { it.h }.sorted()[same.size / 2])
    }

    private fun close(p: Part, q: Part) = abs(p.w - q.w) <= p.w * 0.08f && abs(p.h - q.h) <= p.h * 0.08f

    /**
     * Places where a whole face fits: the frame just inside of it is empty tile (what is printed keeps away from it),
     * and to the right and below comes the rim, which has another color.
     */
    private fun whole(m: Mask, s: Size, free: Boolean): List<Hit> {
        val t = maxOf(2, s.w / 24)          // thickness of the frame
        val c = s.w / 7                     // the corners are round
        val gap = maxOf(3, s.w / 14)        // the rim starts after a soft edge
        fun at(x: Int, y: Int): Hit? {
            val left = m.share(x + 3, y + c, t, s.h - 2 * c)
            if (left < FRAME_MIN) return null
            val right = m.share(x + s.w - 3 - t, y + c, t, s.h - 2 * c)
            if (right < FRAME_MIN) return null
            val upper = m.share(x + c, y + 3, s.w - 2 * c, t)
            if (upper < FRAME_MIN) return null
            val lower = m.share(x + c, y + s.h - 3 - t, s.w - 2 * c, t)
            if (lower < FRAME_MIN || left + right + upper + lower < FRAME_SUM) return null
            val rimRight = 1 - m.share(x + s.w + gap, y + c, t, s.h - 2 * c)
            val rimBelow = 1 - m.share(x + c, y + s.h + gap, s.w - 2 * c, t)
            if (rimRight < 0.85f || rimBelow < 0.85f) return null
            return Hit(x, y, free, left + upper + right + lower + rimRight + rimBelow)
        }
        // every other pixel is enough to find them
        val rough = ArrayList<Hit>()
        for (y in m.top until m.bottom - s.h - gap - t step 2) for (x in 0 until m.right - s.w - gap - t step 2) at(x, y)?.let { rough += it }
        val near = HashSet<Int>()
        for (h in rough) for (y in h.y - 1..h.y + 1) for (x in h.x - 1..h.x + 1) near += y * m.right + x
        val hits = near.mapNotNull { at(it % m.right, it / m.right) }
        // of overlapping places only the best one
        val out = ArrayList<Hit>()
        for (h in hits.sortedByDescending { it.score }) if (out.none { overlap(it, h, s) > 0.12f }) out += h
        // several places are equally good: take their middle
        return out.map { b ->
            val same = hits.filter { abs(it.x - b.x) <= 6 && abs(it.y - b.y) <= 6 && it.score > b.score - 0.05f }
            Hit(same.map { it.x }.average().roundToInt(), same.map { it.y }.average().roundToInt(), free, b.score)
        }
    }

    /**
     * In levels with big tiles the tray lies on the upper part of the first row; it ends at [edge]. The sides and the lower
     * end of such tiles can be seen, and they are in line with the others.
     */
    private fun under(img: PixelImage, tray: Tray, edge: Int, s: Size, found: List<Hit>): List<Hit> {
        val t = maxOf(2, s.w / 24); val c = s.w / 7; val gap = maxOf(3, s.w / 14)
        val end = edge + s.h + gap + t + 2; val top = edge + 2
        val masks = listOf(
            Mask(img, 0, edge, img.width, end) { r, g, b -> minOf(r, g, b) >= 206 } to true,
            Mask(img, 0, edge, img.width, end) { r, g, b -> val hi = maxOf(r, g, b); val lo = minOf(r, g, b); lo >= 108 && hi <= 162 && hi - lo <= 30 } to false,
        )
        fun inLine(d: Float, pitch: Float) = abs(d / pitch * 2 - (d / pitch * 2).roundToInt()) * pitch / 2 < s.w * 0.09f
        val hits = ArrayList<Hit>()
        for ((m, free) in masks) for (y in edge - (s.h * 0.48f).toInt() until edge) for (x in maxOf(0, tray.x - s.w) until minOf(img.width - s.w - gap - t, tray.x + tray.w)) {
            val high = y + s.h - c - top
            val right = m.share(x + s.w - 3 - t, top, t, high); if (right < FRAME_MIN) continue
            val left = m.share(x + 3, top, t, high); if (left < FRAME_MIN) continue
            val lower = m.share(x + c, y + s.h - 3 - t, s.w - 2 * c, t); if (lower < FRAME_MIN || left + right + lower < (if (found.isEmpty()) 2.6f else 2.2f)) continue
            val rimRight = 1 - m.share(x + s.w + gap, top, t, high); val rimBelow = 1 - m.share(x + c, y + s.h + gap, s.w - 2 * c, t)
            if (rimRight < 0.85f || rimBelow < 0.85f) continue
            if (found.isNotEmpty() && found.none { inLine((it.x - x).toFloat(), s.w * PITCH_X) && inLine((it.y - y).toFloat(), s.h * PITCH_Y) }) continue
            hits += Hit(x, y, free, left + right + lower + rimRight + rimBelow)
        }
        val out = ArrayList<Hit>()
        for (h in hits.sortedByDescending { it.score }) if ((found + out).none { overlap(it, h, s) > 0.12f }) {
            val same = hits.filter { it.free == h.free && abs(it.x - h.x) <= 6 && abs(it.y - h.y) <= 6 && it.score > h.score - 0.05f }
            out += Hit(same.map { it.x }.average().roundToInt(), same.map { it.y }.average().roundToInt(), h.free, h.score)
        }
        return out
    }

    /**
     * Dark tiles next to a higher one: its rim covers their left or upper edge. They are looked for where the grid has a
     * place: next to tiles that were found.
     */
    private fun beside(m: Mask, s: Size, found: List<Hit>): List<Hit> {
        val t = maxOf(2, s.w / 24); val c = s.w / 7; val gap = maxOf(3, s.w / 14)
        val px = s.w * PITCH_X; val py = s.h * PITCH_Y
        fun at(x: Int, y: Int): Hit? {
            val right = m.share(x + s.w - 3 - t, y + c, t, s.h - 2 * c)
            val lower = m.share(x + c, y + s.h - 3 - t, s.w - 2 * c, t)
            if (right < FRAME_MIN || lower < FRAME_MIN) return null
            val left = (3..s.w / 8).maxOf { m.share(x + it, y + c, t, s.h - 2 * c) }
            val upper = (3..s.w / 8).maxOf { m.share(x + c, y + it, s.w - 2 * c, t) }
            if (left < FRAME_MIN || upper < FRAME_MIN || left + right + upper + lower < FRAME_SUM) return null
            // an edge that can't be seen needs a tile that covers it
            if (m.share(x + 3, y + c, t, s.h - 2 * c) < FRAME_MIN && found.none { abs(it.x + px - x) < s.w * 0.15f && abs(it.y - y) < s.h * 0.85f }) return null
            if (m.share(x + c, y + 3, s.w - 2 * c, t) < FRAME_MIN && found.none { abs(it.y + py - y) < s.h * 0.15f && abs(it.x - x) < s.w * 0.85f }) return null
            val rimRight = 1 - m.share(x + s.w + gap, y + c, t, s.h - 2 * c)
            val rimBelow = 1 - m.share(x + c, y + s.h + gap, s.w - 2 * c, t)
            if (rimRight < 0.85f || rimBelow < 0.85f) return null
            // the visible edges tell the place
            return Hit(x, y, false, left + upper + 2 * (right + lower) + rimRight + rimBelow)
        }
        val out = ArrayList<Hit>(); val tried = HashSet<Pair<Int, Int>>()
        val todo = ArrayDeque(found)
        while (todo.isNotEmpty()) {
            val f = todo.removeFirst()
            for ((kx, ky) in NEIGHBOURS) {
                val x = (f.x + kx * px).roundToInt(); val y = (f.y + ky * py).roundToInt()
                if (!tried.add(x / 6 to y / 6) || (found + out).any { overlap(it, Hit(x, y, false, 0f), s) > 0.12f }) continue
                val near = (y - 6..y + 6).flatMap { v -> (x - 6..x + 6).mapNotNull { u -> at(u, v) } }
                val best = near.maxByOrNull { it.score } ?: continue
                // the covered edges don't tell the place exactly, but the grid does
                val h = near.filter { it.score > best.score - 0.05f }.minByOrNull { abs(it.x - x) + abs(it.y - y) }!!
                if ((found + out).none { overlap(it, h, s) > 0.12f }) { out += h; todo += h }
            }
        }
        return out
    }

    /** What is left of the dim tiles: they are covered in part. Their place is the one that explains best what is visible. */
    private fun fragments(img: PixelImage, dim: Mask, s: Size, tiles: List<SeenTile>): List<Fragment> {
        val out = ArrayList<Fragment>()
        val rim = s.w / 7
        for (p in dim.parts(s.w / 6)) {
            if (p.w > s.w * 1.15f || p.h > s.h * 1.15f || tint(img, p) > 12) continue
            if (tiles.any { p.cx > it.x - 3 && p.cx < it.x + it.w + rim && p.cy > it.y - 3 && p.cy < it.y + it.h + rim }) continue
            var best: Fragment? = null; var bestScore = 0f
            for (x in setOf(p.x, p.x + p.w - s.w)) for (y in setOf(p.y, p.y + p.h - s.h)) {
                // visible at this place = everything that is not below a whole tile
                var seen = 0; var both = 0; var n = 0
                for (yy in y until y + s.h step 3) for (xx in x until x + s.w step 3) {
                    n++
                    if (tiles.any { xx >= it.x - 2 && xx < it.x + it.w + rim && yy >= it.y - 2 && yy < it.y + it.h + rim }) continue
                    seen++
                    if (xx >= p.x && xx < p.x + p.w && yy >= p.y && yy < p.y + p.h) both++
                }
                val inPart = p.w * p.h / 9f
                val score = both / (seen + inPart - both).coerceAtLeast(1f)
                if (score > bestScore) { bestScore = score; best = Fragment(x, y, s.w, s.h, seen / n.toFloat()) }
            }
            val b = best ?: continue
            // the background has gray places too: a covered tile must touch the tiles that cover it
            val touches = tiles.any { abs(it.x - b.x) < s.w && abs(it.y - b.y) < s.h }
            if (bestScore < 0.6f || !touches) continue
            if (out.any { abs(it.x - b.x) < s.w * 0.3f && abs(it.y - b.y) < s.h * 0.3f }) continue
            out += b
        }
        return out
    }

    /** How far the middle color of a part is from gray: shadows on the ground are brown. */
    private fun tint(img: PixelImage, p: Part): Int {
        val d = ArrayList<Int>()
        for (y in p.y until p.y + p.h step 2) for (x in p.x until p.x + p.w step 2) {
            val c = img.pixels[y * img.width + x]; val r = c shr 16 and 255; val g = c shr 8 and 255; val b = c and 255
            if (minOf(r, g, b) >= 108 && maxOf(r, g, b) <= 162) d += maxOf(r, g, b) - minOf(r, g, b)
        }
        return d.sorted().getOrElse(d.size / 2) { 99 }
    }

    // ------------------------------------------------------------------ tray

    /**
     * The dark box at the top with its [SLOTS] places. On some screens the tiles in it are as high as the box and hide most of
     * its inside, so it is found by its rim. [tile]: size of the faces on the board; the ones in the tray are smaller.
     */
    fun findTray(img: PixelImage, known: Tray? = null, tile: Size? = null): Tray? {
        val m = Mask(img, 0, 0, img.width, img.height / 4) { r, g, b -> r in 28..100 && g < 22 && b < 24 }
        val box = if (known != null) {
            // still there? the pieces between the tiles are dark
            if (m.share(known.x, known.y, known.w, known.h) < 0.12f) return null
            Part(known.x, known.y, known.w, known.h, 0)
        } else trayBox(img, m) ?: return null
        val pitch = box.w * SLOT; val cy = box.y + box.h * 0.505f
        fun cx(i: Int) = box.x + box.w / 2f + pitch * (i - (SLOTS - 1) / 2f)
        val w = tile?.let { it.w * TRAY_SCALE } ?: (box.h * 0.476f); val h = tile?.let { it.h * TRAY_SCALE } ?: (box.h * 0.612f)
        val white = Mask(img, 0, 0, img.width, img.height / 4) { r, g, b -> minOf(r, g, b) >= 225 }
        // an empty slot is dark. Not "a tile is white": the round button that phones let float over everything may lie on it
        val dark = Mask(img, 0, 0, img.width, img.height / 4) { r, g, b -> r < 110 && g < 30 && b < 30 }
        // only the middle of the slot: tiles may be wider than their slot
        val taken = (0 until SLOTS).filter { i -> dark.share((cx(i) - pitch * 0.25f).toInt(), (cy - box.h * 0.3f).toInt(), (pitch * 0.5f).toInt(), (box.h * 0.6f).toInt()) <= 0.5f }
        // the rim is on the right and below, so the face is a bit left of and above the middle
        fun x(i: Int) = cx(i) - w * 0.59f
        val y = cy - h * 0.585f
        // where exactly: the white part around the middle of the slot
        val exact = taken.associateWith { i ->
            white.box((x(i) - w * 0.16f).toInt(), (y - h * 0.12f).toInt(), (w * 1.32f).toInt(), (h * 1.24f).toInt())
                ?.takeIf { abs(it.w - w) <= w * 0.08f && abs(it.h - h) <= h * 0.06f }
        }
        val good = exact.values.filterNotNull()
        val slots = (0 until SLOTS).map { i ->
            val p = exact[i]
            if (i !in taken) null
            else if (p != null) Face.read(img, p.x.toFloat(), p.y.toFloat(), p.w.toFloat(), p.h.toFloat(), 1f)
            else Face.read(img, x(i), good.map { it.y }.minOrNull()?.toFloat() ?: y, w, good.map { it.h }.maxOrNull()?.toFloat() ?: h, 1f)
        }
        return Tray(box.x, box.y, box.w, box.h, slots)
    }

    /** The inside of the tray. Its shape is always the same and it is in the middle of the screen. */
    private fun trayBox(img: PixelImage, dark: Mask): Part? {
        fun fits(p: Part, ratio: Float) = p.w in (img.width * 0.25f).toInt()..(img.width * 0.6f).toInt() && abs(p.w / p.h.toFloat() - ratio) < ratio * 0.05f && abs(p.cx - img.width / 2f) < img.width * 0.015f
        dark.parts(img.width / 12).filter { fits(it, 2.83f) }.maxByOrNull { it.w }?.let { return it }
        val rim = Mask(img, 0, 0, img.width, img.height / 4) { r, g, b -> r in 28..148 && g < 44 && b < 41 }
        val parts = rim.parts(img.width / 12)
        val whole = parts.filter { fits(it, 2.44f) }.maxByOrNull { it.w }
        // wide tiles may cut through the rim; its height is enough then
        val p = whole ?: parts.filter { it.h in img.width / 10..img.width / 5 && it.w > it.h * 1.1f && it.w < it.h * 2.55f && abs(it.cx - img.width / 2f) < it.h * 2.55f / 2 - it.w / 2f + 1 }.maxByOrNull { it.area } ?: return null
        val w = p.h * 2.45f * 0.935f; val h = p.h * 0.808f
        if (whole == null) return Part(((img.width - w) / 2).roundToInt(), (p.y + p.h * 0.068f).roundToInt(), w.roundToInt(), h.roundToInt(), 0)
        return Part((p.cx - w / 2).roundToInt(), (p.y + p.h * 0.068f).roundToInt(), w.roundToInt(), h.roundToInt(), 0)
    }

    // ------------------------------------------------------------------ dialogs

    /** Wide green and red buttons in the middle of the screen, from top to bottom. */
    fun findButtons(img: PixelImage): List<Button> {
        val from = img.height / 4; val to = (img.height * 0.92f).toInt()
        val green = Mask(img, 0, from, img.width, to) { r, g, b -> g in 130..245 && r < 75 && b in 80..200 && g > b + 8 }
        val red = Mask(img, 0, from, img.width, to) { r, g, b -> r >= 222 && g in 25..115 && b in 25..115 && abs(g - b) < 40 }
        return (green.parts(img.width / 25).map { it to true } + red.parts(img.width / 25).map { it to false })
            .filter { (p, _) ->
                p.w in (img.width * 0.35f).toInt()..(img.width * 0.75f).toInt() && p.w / p.h.toFloat() in 2.4f..7f &&
                    abs(p.cx - img.width / 2f) < img.width * 0.08f && p.fill > 0.45f
            }
            .map { (p, g) -> Button(p.x, p.y, p.w, p.h, g) }.sortedBy { it.y }
    }

    private const val BOARD_END = 0.845f
    private const val MIN_PART = 24
    private const val MIN_INK = 0.03f
    /** What is printed may touch the frame on one side (the kite, the lowest canes of the nine). */
    private const val FRAME_MIN = 0.28f
    private const val FRAME_SUM = 3f
    private const val SLOTS = 4
    /** From one slot of the tray to the next, in widths of the box. */
    private const val SLOT = 0.2306f
    /** Faces in the tray against faces on the board. */
    private const val TRAY_SCALE = 0.66f
    /** From one tile to the next, in sizes of the face. */
    const val PITCH_X = 1.178f
    const val PITCH_Y = 1.142f
    private val NEIGHBOURS = listOf(1f to 0f, -1f to 0f, 0f to 1f, 0f to -1f, 1f to 0.5f, 1f to -0.5f, -1f to 0.5f, -1f to -0.5f, 0.5f to 1f, 0.5f to -1f, -0.5f to 1f, -0.5f to -1f)
}

/** Connected area of a [Mask]. */
class Part(val x: Int, val y: Int, val w: Int, val h: Int, val area: Int) {
    val cx get() = x + w / 2f
    val cy get() = y + h / 2f
    val fill get() = area / (w * h).toFloat()
}

/** Which pixels of a part of the picture have a certain color. */
class Mask(private val img: PixelImage, val left: Int, val top: Int, val right: Int, val bottom: Int, test: Color) {
    /** Not a function type: that would make an object of every color value. */
    fun interface Color { fun fits(r: Int, g: Int, b: Int): Boolean }

    private val w = right - left
    private val h = maxOf(0, bottom - top)
    private val on = BooleanArray(w * h)
    private val sum = IntArray((w + 1) * (h + 1))

    init {
        for (y in 0 until h) {
            var row = 0
            for (x in 0 until w) {
                val p = img.pixels[(y + top) * img.width + x + left]
                if (test.fits(p shr 16 and 255, p shr 8 and 255, p and 255)) { on[y * w + x] = true; row++ }
                sum[(y + 1) * (w + 1) + x + 1] = sum[y * (w + 1) + x + 1] + row
            }
        }
    }

    fun count(x: Int, y: Int, cw: Int, ch: Int): Int {
        val x0 = (x - left).coerceIn(0, w); val x1 = (x + cw - left).coerceIn(0, w)
        val y0 = (y - top).coerceIn(0, h); val y1 = (y + ch - top).coerceIn(0, h)
        return sum[y1 * (w + 1) + x1] - sum[y0 * (w + 1) + x1] - sum[y1 * (w + 1) + x0] + sum[y0 * (w + 1) + x0]
    }

    /** Which share of the box has the color. */
    fun share(x: Int, y: Int, cw: Int, ch: Int) = count(x, y, cw, ch) / (cw * ch).toFloat()

    /** Smallest box around everything that has the color, inside of the given box. */
    fun box(x: Int, y: Int, cw: Int, ch: Int): Part? {
        val x0 = maxOf(x, left); val y0 = maxOf(y, top); val x1 = minOf(x + cw, right); val y1 = minOf(y + ch, bottom)
        val cols = (x0 until x1).filter { count(it, y0, 1, y1 - y0) > ch / 4 }
        val rows = (y0 until y1).filter { count(x0, it, x1 - x0, 1) > cw / 4 }
        if (cols.isEmpty() || rows.isEmpty()) return null
        return Part(cols.first(), rows.first(), cols.last() - cols.first() + 1, rows.last() - rows.first() + 1, 0)
    }

    /** Connected areas that are at least [min] pixels wide and high. */
    fun parts(min: Int): List<Part> {
        val seen = BooleanArray(on.size); val stack = IntArray(on.size); val out = ArrayList<Part>()
        for (s in on.indices) {
            if (!on[s] || seen[s]) continue
            var n = 0; stack[n++] = s; seen[s] = true
            var x0 = w; var x1 = 0; var y0 = h; var y1 = 0; var area = 0
            while (n > 0) {
                val i = stack[--n]; val x = i % w; val y = i / w
                area++
                if (x < x0) x0 = x; if (x > x1) x1 = x; if (y < y0) y0 = y; if (y > y1) y1 = y
                if (x > 0 && on[i - 1] && !seen[i - 1]) { seen[i - 1] = true; stack[n++] = i - 1 }
                if (x < w - 1 && on[i + 1] && !seen[i + 1]) { seen[i + 1] = true; stack[n++] = i + 1 }
                if (y > 0 && on[i - w] && !seen[i - w]) { seen[i - w] = true; stack[n++] = i - w }
                if (y < h - 1 && on[i + w] && !seen[i + w]) { seen[i + w] = true; stack[n++] = i + w }
            }
            if (x1 - x0 + 1 >= min && y1 - y0 + 1 >= min) out += Part(x0 + left, y0 + top, x1 - x0 + 1, y1 - y0 + 1, area)
        }
        return out
    }
}
