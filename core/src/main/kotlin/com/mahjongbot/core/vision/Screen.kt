package com.mahjongbot.core.vision

/** A tile that is completely visible. ([x], [y], [w], [h]) is its face in picture pixels, without the rim. */
class SeenTile(val x: Int, val y: Int, val w: Int, val h: Int, val free: Boolean, val face: Face) {
    val cx get() = x + w / 2f
    val cy get() = y + h / 2f
}

/** Part of a tile below others: ([x], [y]) is where the whole face should be, [seen] how much of it is visible. */
class Fragment(val x: Int, val y: Int, val w: Int, val h: Int, val seen: Float)

/** The tray at the top: which slots are taken, from left to right. */
class Tray(val x: Int, val y: Int, val w: Int, val h: Int, val slots: List<Face?>) {
    val full get() = slots.filterNotNull()
}

class Button(val x: Int, val y: Int, val w: Int, val h: Int, val green: Boolean) {
    val cx get() = x + w / 2f
    val cy get() = y + h / 2f
}

/** Everything the bot knows from one screenshot. */
class Screen(
    val image: PixelImage,
    val tiles: List<SeenTile>,
    val fragments: List<Fragment>,
    val tray: Tray?,
    /** Big buttons of a dialog. The buttons below the board and the ad are not among them. */
    val buttons: List<Button>,
) {
    /** Screen pixels per picture pixel. */
    val scale get() = image.screenWidth.toFloat() / image.width

    /** A dialog darkens the game: then nothing on the board is bright. */
    val playing get() = tray != null && buttons.isEmpty() && tiles.any { it.free }
}
