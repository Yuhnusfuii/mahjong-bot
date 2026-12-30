package com.mahjongbot.core

import com.mahjongbot.core.vision.PixelImage
import com.mahjongbot.core.vision.Screen
import com.mahjongbot.core.vision.ScreenReader
import com.mahjongbot.core.vision.Face
import com.mahjongbot.core.vision.SeenTile
import kotlin.math.abs
import kotlin.math.roundToInt
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

/** Frames of the videos (720 x 1600): f* = level 2, h* = level 13 with piles of tiles, on a phone with a floating button,
 * m* = levels 1 to 3 and dialogs on an emulator with 900 x 1600 pixels. */
object Frames {
    fun image(name: String): PixelImage = toPixels(ImageIO.read(Frames::class.java.getResource("/frames/$name.jpg")))
    fun read(name: String): Screen = ScreenReader.read(image(name))

    private val rows = listOf(
        listOf("", "9b", "1b", "2o", "bunny", "east", ""),
        listOf("5b", "6o", "east", "4o", "cat", "6o", "1b"),
        listOf("3o", "8b", "cat", "8b", "5b", "mum", "8o"),
        listOf("east", "2o", "cat", "4o", "9b", "panda", "3o"),
        listOf("", "6o", "bunny", "6o", "bamboo", "east", ""),
        listOf("", "", "panda", "cat", "8o", "", ""),
    )

    /** What is really on this tile of level 2. */
    fun type(t: SeenTile) = rows[((t.y - 505) / 106f).roundToInt()][((t.x - 45) / 90.2f).roundToInt()]
    val all get() = rows.flatten().filter { it.isNotEmpty() }

    /** What is there in level 13: x, y, type; * = bright. The tray of h0090 holds wolf, 6b, 9b. */
    val level13 = mapOf(
        "h0364" to "317,426,4b* 137,533,5b* 227,532,2o* 407,531,summer* 497,531,dragon* 47,638,5o* 136,638,deer 227,638,cat 317,636,fox 407,637,6b 498,637,plum 588,638,dragon* " +
            "47,744,cat* 134,745,panda 225,746,spring* 317,746,5b 409,745,dragon* 498,744,2o 588,746,9b* 137,850,orchid* 228,850,9b 318,852,4b* 407,851,wolf 497,850,wolf* " +
            "227,956,deer* 318,956,bamboo 407,956,6b* 317,1063,mum*",
        "h0090" to "227,531,panda* 407,531,dragon* 498,531,2o* 47,637,plum* 137,640,9b 227,637,deer 318,637,6b 407,638,deer 497,639,5o* 47,744,2o* 135,744,summer 225,744,cat* " +
            "318,744,dragon 407,744,orchid 497,744,cat* 137,850,wolf* 227,851,fox 317,851,fox 407,851,5o* 227,956,panda*",
    ).mapValues { (_, l) -> l.split(" ").map { it.split(",") }.map { (x, y, t) -> Truth(x.toInt(), y.toInt(), t.removeSuffix("*"), t.endsWith("*")) } }

    class Truth(val x: Int, val y: Int, val type: String, val bright: Boolean)

    fun toPixels(b: BufferedImage) = PixelImage(b.width, b.height, b.getRGB(0, 0, b.width, b.height, null, 0, b.width))
}

/** Prints what is seen in every frame: gradlew :core:look */
fun main() {
    for (n in java.io.File("core/src/test/resources/frames").list()!!.sorted()) {
        val t = System.nanoTime()
        val s = Frames.read(n.removeSuffix(".jpg"))
        println("== $n ${(System.nanoTime() - t) / 1_000_000} ms  size ${s.tiles.firstOrNull()?.let { "${it.w}x${it.h}" }}  free ${s.tiles.count { it.free }} dim ${s.tiles.count { !it.free }} fragments ${s.fragments.size} tray ${s.tray?.run { "$x,$y ${w}x$h " + slots.map { if (it == null) 0 else 1 } }} buttons ${s.buttons.map { "${it.cx},${it.cy} ${it.w}x${it.h} ${if (it.green) "green" else "red"}" }}")
        if (n in setOf("f0000.jpg", "f0336.jpg")) println(s.tiles.joinToString("  ") { "${it.x},${it.y}${if (it.free) "*" else ""}" })
    }
    // same picture / different picture, over all frames
    val seen = ArrayList<Triple<String, String, Face>>()
    for (n in listOf("f0000", "f0336", "f0948")) for (t in Frames.read(n).tiles) seen += Triple(n + "@${t.x},${t.y}", Frames.type(t), t.face)
    for ((n, l) in Frames.level13) { val s = Frames.read(n); for (t in l) s.tiles.firstOrNull { abs(it.x - t.x) < 7 && abs(it.y - t.y) < 7 }?.let { seen += Triple(n + "@${t.x},${t.y}", t.type, it.face) } ?: println("missed $n ${t.x},${t.y} ${t.type}") }
    val far = ArrayList<Pair<Float, String>>(); val near = ArrayList<Pair<Float, String>>()
    for (a in seen) { val d = seen.filter { it !== a }.map { it.third.distance(a.third) to it }
        fun best(same: Boolean) = d.filter { (it.second.second == a.second) == same }.minByOrNull { it.first }?.let { it.first to "${a.second}:${a.first}/${it.second.second}:${it.second.first}" }
        best(true)?.let { near += it }; best(false)?.let { far += it } }
    println("nearest equal one, worst: " + near.sortedBy { -it.first }.take(6)); println("nearest different one: " + far.sortedBy { it.first }.take(6))
    val trays = mapOf("f0084" to "6o", "f0240" to "6o east", "f0336" to "6o bunny cat", "f0828" to "bunny cat", "f1200" to "9b bunny cat", "h0090" to "wolf 6b 9b")
    for ((n, names) in trays) Frames.read(n).tray!!.full.zip(names.split(" ")).forEach { (f, name) ->
        fun show(d: (Face) -> Float) = seen.groupBy { it.second }.mapValues { (_, l) -> l.minOf { d(it.third) } }.let { v -> "same ${v[name]} other ${v.filter { it.key != name }.minByOrNull { it.value }}" }
        println("tray $n $name ${show { f.distance(it) }}, covered: ${show { f.distanceCovered(it) }}")
    }
}
