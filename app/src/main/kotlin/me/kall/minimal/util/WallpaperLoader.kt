package me.kall.minimal.util

import android.graphics.Bitmap

object WallpaperLoader {

    fun topAreaBrightness(bitmap: Bitmap): Float {
        val source = if (bitmap.config == Bitmap.Config.HARDWARE) {
            bitmap.copy(Bitmap.Config.ARGB_8888, false) ?: return 0.5f
        } else {
            bitmap
        }
        val width = source.width
        val height = source.height
        if (width <= 0 || height <= 0) return 0.5f
        val limitY = height * 40 / 100
        val stepX = (width / 32).coerceAtLeast(1)
        val stepY = (height / 32).coerceAtLeast(1)
        var sum = 0.0
        var count = 0
        var y = 0
        while (y < limitY) {
            var x = 0
            while (x < width) {
                val pixel = source.getPixel(x, y)
                val r = (pixel shr 16) and 0xFF
                val g = (pixel shr 8) and 0xFF
                val b = pixel and 0xFF
                sum += (0.299 * r + 0.587 * g + 0.114 * b) / 255.0
                count++
                x += stepX
            }
            y += stepY
        }
        return if (count == 0) 0.5f else (sum / count).toFloat()
    }
}
