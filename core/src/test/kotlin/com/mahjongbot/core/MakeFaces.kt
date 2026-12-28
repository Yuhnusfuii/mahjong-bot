package com.mahjongbot.core

import com.mahjongbot.core.vision.Shuffle
import com.mahjongbot.core.vision.Face
import java.io.File

/** Writes Flowers.kt: gradlew :core:look -Pmain=com.mahjongbot.core.MakeFacesKt */
fun main() {
    val s = Frames.read("f0948")
    val b = Shuffle.buttons(s.image); println(b.map { "${it.x},${it.y} ${it.w}x${it.h}" })
    println((0..2).map { i -> (0..2).map { Shuffle.badge(s.image, b[i]).distance(Shuffle.badge(s.image, b[it])) } })
    val f0 = Frames.image("f0000"); println("other frame: " + Shuffle.badge(f0, Shuffle.buttons(f0)[2]).distance(Shuffle.badge(s.image, b[2])))
    fun text(f: Face) = f.encode().chunked(Face.W * 3).joinToString(" +\n") { "        \"$it\"" }
    val mum = s.tiles.first { Frames.type(it) == "mum" }.face; val bamboo = s.tiles.first { Frames.type(it) == "bamboo" }.face
    println("decode error ${mum.distance(Face.decode(mum.encode()))}")
    File("core/src/main/kotlin/com/mahjongbot/core/vision/Flowers.kt").writeText("""package com.mahjongbot.core.vision

/** Made by MakeFaces.kt (tests) from the video: faces that can't be learned while playing. */
object Flowers {
    /** Flowers match each other although they look different. The other two were never seen. */
    val all: List<Face> by lazy { listOf(Face.decode(MUM), Face.decode(BAMBOO)) }

    private const val MUM =
${text(mum)}

    private const val BAMBOO =
${text(bamboo)}

    /** The "2" on the shuffle button. */
    const val TWO =
${text(Shuffle.badge(s.image, b[2]))}
}
""")
}
