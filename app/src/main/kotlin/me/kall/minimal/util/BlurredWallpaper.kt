package me.kall.minimal.util

import android.graphics.Bitmap

object BlurredWallpaper {
    private const val MAX_EDGE = 480
    private const val PASSES = 3

    fun prepare(source: Bitmap, boost: Float = 1f): Bitmap {
        val width = source.width
        val height = source.height
        if (width <= 0 || height <= 0) return source
        val longest = maxOf(width, height)
        val scale = if (longest > MAX_EDGE) MAX_EDGE.toFloat() / longest else 1f
        val targetWidth = (width * scale).toInt().coerceAtLeast(1)
        val targetHeight = (height * scale).toInt().coerceAtLeast(1)
        val small = if (targetWidth == width && targetHeight == height) {
            source.copy(Bitmap.Config.ARGB_8888, false) ?: return source
        } else {
            Bitmap.createScaledBitmap(source, targetWidth, targetHeight, true)
        }
        val base = (maxOf(targetWidth, targetHeight) / 96).coerceIn(2, 12)
        if (boost <= 0f) return small
        val radius = (base * boost).toInt().coerceIn(1, 24)
        return boxBlur(small, radius)
    }

    fun averageBrightness(bitmap: Bitmap): Float {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return 0.5f
        val stepX = (width / 24).coerceAtLeast(1)
        val stepY = (height / 24).coerceAtLeast(1)
        var sum = 0.0
        var count = 0
        var y = 0
        while (y < height) {
            var x = 0
            while (x < width) {
                val pixel = bitmap.getPixel(x, y)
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

    private fun boxBlur(bitmap: Bitmap, radius: Int): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        val buffer = IntArray(width * height)
        var current = pixels
        var next = buffer
        repeat(PASSES) {
            blurHorizontal(current, next, width, height, radius)
            blurVertical(next, current, width, height, radius)
        }
        val result = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        result.setPixels(current, 0, width, 0, 0, width, height)
        return result
    }

    private fun blurHorizontal(src: IntArray, dst: IntArray, width: Int, height: Int, radius: Int) {
        val span = radius * 2 + 1
        for (y in 0 until height) {
            val rowStart = y * width
            var sumR = 0
            var sumG = 0
            var sumB = 0
            for (i in -radius..radius) {
                val x = i.coerceIn(0, width - 1)
                val pixel = src[rowStart + x]
                sumR += (pixel shr 16) and 0xFF
                sumG += (pixel shr 8) and 0xFF
                sumB += pixel and 0xFF
            }
            for (x in 0 until width) {
                dst[rowStart + x] = (0xFF shl 24) or ((sumR / span) shl 16) or ((sumG / span) shl 8) or (sumB / span)
                val outX = (x - radius).coerceIn(0, width - 1)
                val inX = (x + radius + 1).coerceIn(0, width - 1)
                val outPixel = src[rowStart + outX]
                val inPixel = src[rowStart + inX]
                sumR += ((inPixel shr 16) and 0xFF) - ((outPixel shr 16) and 0xFF)
                sumG += ((inPixel shr 8) and 0xFF) - ((outPixel shr 8) and 0xFF)
                sumB += (inPixel and 0xFF) - (outPixel and 0xFF)
            }
        }
    }

    private fun blurVertical(src: IntArray, dst: IntArray, width: Int, height: Int, radius: Int) {
        val span = radius * 2 + 1
        for (x in 0 until width) {
            var sumR = 0
            var sumG = 0
            var sumB = 0
            for (i in -radius..radius) {
                val y = i.coerceIn(0, height - 1)
                val pixel = src[y * width + x]
                sumR += (pixel shr 16) and 0xFF
                sumG += (pixel shr 8) and 0xFF
                sumB += pixel and 0xFF
            }
            for (y in 0 until height) {
                dst[y * width + x] = (0xFF shl 24) or ((sumR / span) shl 16) or ((sumG / span) shl 8) or (sumB / span)
                val outY = (y - radius).coerceIn(0, height - 1)
                val inY = (y + radius + 1).coerceIn(0, height - 1)
                val outPixel = src[outY * width + x]
                val inPixel = src[inY * width + x]
                sumR += ((inPixel shr 16) and 0xFF) - ((outPixel shr 16) and 0xFF)
                sumG += ((inPixel shr 8) and 0xFF) - ((outPixel shr 8) and 0xFF)
                sumB += (inPixel and 0xFF) - (outPixel and 0xFF)
            }
        }
    }
}
