package com.mahjongbot.core

import com.mahjongbot.core.vision.PixelImage
import com.mahjongbot.core.vision.Screen
import com.mahjongbot.core.vision.ScreenReader
import com.mahjongbot.core.vision.Face
import com.mahjongbot.core.vision.SeenTile
import kotlin.math.roundToInt
import java.awt.image.BufferedImage
import javax.imageio.ImageIO

/** Frames of the video of level 2 (720 x 1600). */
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
    val trayTypes = mapOf("f0084" to "6o", "f0240" to "6o east", "f0336" to "6o bunny cat", "f0828" to "bunny cat", "f1200" to "9b bunny cat")
    val seen = ArrayList<Triple<String, String, Face>>()
    for (n in listOf("f0000", "f0336", "f0948", "f1224")) for (t in Frames.read(n).tiles) if (t.x != 570) seen += Triple(n + "@${t.x},${t.y}", Frames.type(t), t.face)
    val miss = seen.filter { it.second == "?" }; println("unlabelled $miss")
    val far = ArrayList<Pair<Float, String>>(); val near = ArrayList<Pair<Float, String>>()
    for (i in seen.indices) for (j in 0 until i) {
        val d = seen[i].third.distance(seen[j].third); val text = seen[i].second + ":" + seen[i].first + "/" + seen[j].second + ":" + seen[j].first
        if (seen[i].second == seen[j].second) near += d to text else far += d to text
    }
    println("same max: " + near.sortedBy { -it.first }.take(6)); println("other min: " + far.sortedBy { it.first }.take(6))
    for ((n, names) in trayTypes) Frames.read(n).tray!!.full.zip(names.split(" ")).forEach { (f, name) ->
        val d = seen.map { it.third.distance(f) to it.second }
        println("tray $n $name same ${d.filter { it.second == name }.minOf { it.first }}..${d.filter { it.second == name }.maxOf { it.first }} other ${d.filter { it.second != name }.minByOrNull { it.first }}")
    }
}
