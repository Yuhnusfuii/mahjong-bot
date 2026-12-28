package com.mahjongbot.core

import com.mahjongbot.core.vision.Shuffle
import com.mahjongbot.core.vision.Face
import java.io.File
import kotlin.math.abs

/** Writes Flowers.kt: gradlew :core:look -Pmain=com.mahjongbot.core.MakeFacesKt */
fun main() {
    val s = Frames.read("f0948")
    val b = Shuffle.buttons(s.image); println(b.map { "${it.x},${it.y} ${it.w}x${it.h}" })
    println((0..2).map { i -> (0..2).map { Shuffle.badge(s.image, b[i]).distance(Shuffle.badge(s.image, b[it])) } })
    val f0 = Frames.image("f0000"); println("other frame: " + Shuffle.badge(f0, Shuffle.buttons(f0)[2]).distance(Shuffle.badge(s.image, b[2])))
    fun text(f: Face) = f.encode().chunked(Face.W * 3).joinToString(" +\n") { "        \"$it\"" }
    val one = Frames.image("h0090").let { Shuffle.badge(it, Shuffle.buttons(it)[2]) }; val two = Shuffle.badge(s.image, b[2])
    println("one/two ${one.distance(two)}, other one ${Frames.image("h0118").let { Shuffle.badge(it, Shuffle.buttons(it)[2]) }.distance(one)}")
    fun face(frame: String, x: Int, y: Int) = Frames.read(frame).tiles.first { abs(it.x - x) < 7 && abs(it.y - y) < 7 }.face
    val faces = listOf(
        "MUM" to s.tiles.first { Frames.type(it) == "mum" }.face, "MUM_BRIGHT" to face("h0364", 317, 1063), "BAMBOO" to s.tiles.first { Frames.type(it) == "bamboo" }.face,
        "ORCHID" to face("h0364", 137, 850), "PLUM" to face("h0090", 47, 637), "SPRING" to face("h0364", 225, 746), "SUMMER" to face("h0364", 407, 531), "ONE" to one, "TWO" to two,
    )
    println("decode error " + faces.maxOf { (_, f) -> f.distance(Face.decode(f.encode())) })
    File("core/src/main/kotlin/com/mahjongbot/core/vision/Flowers.kt").writeText("""package com.mahjongbot.core.vision

/** Made by MakeFaces.kt (tests) from the videos: faces that can't be learned while playing. */
object Flowers {
    /** Flowers match each other although they look different. */
    val all: List<Face> by lazy { listOf(MUM, MUM_BRIGHT, BAMBOO, ORCHID, PLUM).map(Face::decode) }

    /** So do the seasons. Autumn and winter were never seen. */
    val seasons: List<Face> by lazy { listOf(SPRING, SUMMER).map(Face::decode) }

    // ONE and TWO are the numbers on the shuffle button
""" + faces.joinToString("") { (n, f) -> "\n    ${if (n == "ONE" || n == "TWO") "" else "private "}const val $n =\n${text(f)}\n" } + "}\n")
}
