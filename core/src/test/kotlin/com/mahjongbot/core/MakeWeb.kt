package com.mahjongbot.core

import java.awt.image.BufferedImage
import java.io.ByteArrayOutputStream
import java.io.File
import java.util.Base64
import javax.imageio.ImageIO

/** Writes the pictures for tools/fake-game.html: gradlew :core:look -Pmain=com.mahjongbot.core.MakeWebKt */
fun main() {
    fun url(b: BufferedImage, type: String) = ByteArrayOutputStream().let { ImageIO.write(b, type, it); "data:image/$type;base64," + Base64.getEncoder().encodeToString(it.toByteArray()) }
    val out = StringBuilder("const PIC = {\n  empty: '${url(Sprites.empty, "jpg")}',\n")
    for (n in listOf("f1248" to "lost", "f1404" to "ohno")) out.append("  ${n.second}: '${url(ImageIO.read(File("core/src/test/resources/frames/${n.first}.jpg")), "jpg")}',\n")
    out.append("  tiles: {\n"); Sprites.names.forEach { out.append("    '$it': ['${url(Sprites.bright.getValue(it), "png")}', '${url(Sprites.dim.getValue(it), "png")}'],\n") }
    out.append("  }\n};\n")
    fun cells(l: Level, names: List<String>) = l.cells.joinToString(",") { "[${it.hx},${it.hy},${it.z},'${names[it.type]}']" }
    val plain = Sprites.names.filter { it !in SimGame.FLOWERS }
    val two = Frames.read("f0000").tiles.joinToString(",") { t -> "[${Math.round((t.x - 45) / 45.1f)},${Math.round((t.y - 505) / 53f)},0,'${Frames.type(t)}']" }
    out.append("const LEVELS = [[$two],[${cells(Level.random(301, 3, 13), plain)}],[${cells(Level.random(205, 1, 13), plain)}],[${cells(Level.piles(503, 3, 13), plain)}]];\n")
    File("tools").mkdirs(); File("tools/pictures.js").writeText(out.toString()); println("${out.length / 1024} KB")
}
