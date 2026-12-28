package com.mahjongbot.app

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Environment
import android.provider.MediaStore
import com.mahjongbot.core.vision.PixelImage
import com.mahjongbot.core.vision.Screen
import com.mahjongbot.core.vision.ScreenReader

object Images {
    /** Scaled to the size the reader works with: full screenshots are 10 MB each. */
    fun toPixels(bmp: Bitmap): PixelImage {
        val w = ScreenReader.WORK_WIDTH
        val h = (bmp.height.toLong() * w / bmp.width).toInt()
        val small = Bitmap.createScaledBitmap(bmp, w, h, true)
        val px = IntArray(w * h)
        small.getPixels(px, 0, w, 0, 0, w, h)
        if (small !== bmp) small.recycle()
        return PixelImage(w, h, px, bmp.width)
    }

    /** Draws tiles (green = can be taken, gray = blocked, orange = covered) and the [next] taps in screen coordinates, shifted by ([dx], [dy]). */
    fun draw(canvas: Canvas, s: Screen, next: List<Pair<Float, Float>>, dx: Float = 0f, dy: Float = 0f) {
        val k = s.scale
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 3f * k }
        fun box(x: Int, y: Int, w: Int, h: Int, color: Int) {
            line.color = color
            canvas.drawRoundRect(x * k - dx, y * k - dy, (x + w) * k - dx, (y + h) * k - dy, 10 * k, 10 * k, line)
        }
        for (f in s.fragments) box(f.x, f.y, f.w, f.h, 0xFFFF9800.toInt())
        for (t in s.tiles) box(t.x, t.y, t.w, t.h, if (t.free) 0xFF00C853.toInt() else 0xFF9E9E9E.toInt())
        s.tray?.let { box(it.x, it.y, it.w, it.h, 0xFF00E5FF.toInt()) }
        val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = 0xCCD500F9.toInt() }
        val text = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE; textSize = 22f * k; textAlign = Paint.Align.CENTER }
        next.forEachIndexed { i, (x, y) ->
            canvas.drawCircle(x * k - dx, y * k - dy, 16f * k, fill)
            canvas.drawText("${i + 1}", x * k - dx, (y + 8f) * k - dy, text)
        }
    }

    /** Saves a screenshot to Pictures/MahjongBot and the bot's log to Download/MahjongBot (for bug reports). */
    fun saveReport(context: Context, bmp: Bitmap?, log: String): Boolean {
        val name = "mahjongbot_" + android.text.format.DateFormat.format("yyyyMMdd_HHmmss", System.currentTimeMillis())
        val resolver = context.contentResolver
        if (bmp != null) {
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.png")
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/MahjongBot")
            }) ?: return false
            resolver.openOutputStream(uri)?.use { bmp.compress(Bitmap.CompressFormat.PNG, 100, it) } ?: return false
        }
        val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, ContentValues().apply {
            put(MediaStore.MediaColumns.DISPLAY_NAME, "$name.txt")
            put(MediaStore.MediaColumns.MIME_TYPE, "text/plain")
            put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/MahjongBot")
        }) ?: return false
        resolver.openOutputStream(uri)?.use { it.write(log.toByteArray()) } ?: return false
        return true
    }
}
