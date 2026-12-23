package me.kall.minimal.util

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.util.Log

object WallpaperLoader {
    private const val TAG = "WallpaperLoader"

    fun loadBitmap(context: Context): Bitmap? {
        val manager = try {
            WallpaperManager.getInstance(context)
        } catch (e: Throwable) {
            Log.w(TAG, "WallpaperManager unavailable", e)
            return null
        }

        val drawableBitmap = tryDrawable(manager)
        if (drawableBitmap != null) {
            Log.i(TAG, "wallpaper from drawable: " + drawableBitmap.width + "x" + drawableBitmap.height)
            return drawableBitmap
        }

        val bitmap = try {
            val systemDrawable: Drawable? = manager.getDrawable(WallpaperManager.FLAG_SYSTEM)
            when {
                systemDrawable == null -> null
                systemDrawable is BitmapDrawable -> systemDrawable.bitmap
                else -> toBitmap(systemDrawable)
            }
        } catch (e: Throwable) {
            Log.w(TAG, "getDrawable(FLAG_SYSTEM) failed", e)
            null
        }
        if (bitmap != null) {
            Log.i(TAG, "wallpaper from FLAG_SYSTEM: " + bitmap.width + "x" + bitmap.height)
            return bitmap
        }

        Log.i(TAG, "no static wallpaper bitmap, wallpaperInfo=" + manager.wallpaperInfo)
        return null
    }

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

    private fun tryDrawable(manager: WallpaperManager): Bitmap? {
        return try {
            val drawable: Drawable? = manager.drawable
            when {
                drawable == null -> null
                drawable is BitmapDrawable -> drawable.bitmap
                else -> toBitmap(drawable)
            }
        } catch (e: Throwable) {
            Log.w(TAG, "getDrawable failed", e)
            null
        }
    }

    private fun toBitmap(drawable: Drawable): Bitmap {
        val width = if (drawable.intrinsicWidth > 0) drawable.intrinsicWidth else 1080
        val height = if (drawable.intrinsicHeight > 0) drawable.intrinsicHeight else 2400
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap
    }
}
