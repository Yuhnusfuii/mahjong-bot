package com.mahjongbot.core.vision

import kotlin.math.abs

/** The third of the dark red buttons below the board, and the number of shuffles that are left. */
object Shuffle {

    /** Center of the button in picture pixels if it shows "3", "2" or "1". Zero was never seen, it may play an ad. */
    fun find(img: PixelImage): Pair<Float, Float>? {
        val b = buttons(img).takeIf { it.size == 3 }?.get(2) ?: return null
        val n = badge(img, b)
        return if (listOf(ONE, TWO, THREE).minOf { n.distance(it) } < 0.15f) b.cx to b.cy else null
    }

    fun buttons(img: PixelImage): List<Part> {
        val m = Mask(img, 0, (img.height * 0.8f).toInt(), img.width, (img.height * 0.96f).toInt()) { r, g, b -> r in 60..125 && g < 45 && b < 50 }
        val p = m.parts(img.width / 12).filter { it.w in img.width / 11..img.width / 6 && abs(it.w - it.h) < it.w * 0.2f }.sortedBy { it.x }
        return p.filter { q -> p.count { abs(it.y - q.y) < 8 && abs(it.w - q.w) < 12 } == 3 }
    }

    /** The number at the lower left corner. */
    fun badge(img: PixelImage, b: Part) = Face.read(img, b.x - b.w * 0.17f, b.y + b.h * 0.7f, b.w * 0.36f, b.w * 0.42f)

    private val ONE: Face by lazy { Face.decode(Flowers.ONE) }
    private val THREE: Face by lazy { Face.decode(Flowers.THREE) }
    private val TWO: Face by lazy { Face.decode(Flowers.TWO) }
}
