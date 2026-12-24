package me.kall.minimal.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Matrix
import android.media.ExifInterface
import android.net.Uri
import android.graphics.Paint
import android.graphics.Rect
import me.kall.minimal.core.CropFrame
import android.util.Log
import me.kall.minimal.core.WallpaperCrop
import me.kall.minimal.core.WallpaperMath
import me.kall.minimal.util.BlurredWallpaper
import me.kall.minimal.util.WallpaperLoader
import org.json.JSONObject
import java.io.File
import android.view.WindowManager
import java.io.FileOutputStream
import kotlin.math.min

object WallpaperStore {
    private const val TAG = "WallpaperStore"
    private const val DIR = "wallpapers"
    private const val META = "current.json"

    data class Snapshot(val meta: WallpaperMeta, val display: Bitmap, val blur: Bitmap?)

    fun load(context: Context): Snapshot? {
        val meta = loadMeta(context) ?: return null
        val display = decode(context, meta.fileName) ?: return null
        val blur = decode(context, meta.blurFileName)
        return Snapshot(meta, display, blur)
    }

    fun loadMeta(context: Context): WallpaperMeta? {
        val file = metaFile(context)
        if (!file.exists()) return null
        val raw = try {
            file.readText()
        } catch (e: Throwable) {
            Log.w(TAG, "read meta failed", e)
            return null
        }
        return try {
            val json = JSONObject(raw)
            val meta = WallpaperMeta(
                id = json.getString("id"),
                source = json.optString("source", WallpaperMeta.SOURCE_PICKER),
                width = json.optInt("width"),
                height = json.optInt("height"),
                brightness = json.optDouble("brightness", 0.5).toFloat(),
                topBrightness = json.optDouble("topBrightness", 0.5).toFloat(),
                importedAt = json.optLong("importedAt"),
                syncSystem = json.optBoolean("syncSystem", true),
                blurBoost = json.optDouble("blurBoost", 1.0).toFloat(),
                cropZoom = json.optDouble("cropZoom", 1.0).toFloat(),
                cropX = json.optDouble("cropX", 0.5).toFloat(),
                cropY = json.optDouble("cropY", 0.5).toFloat(),
                scrimOverride = json.optDouble("scrimOverride", WallpaperMeta.AUTO_SCRIM.toDouble()).toFloat(),
            )
            if (!File(dir(context), meta.fileName).exists()) null else meta
        } catch (e: Throwable) {
            Log.w(TAG, "parse meta failed", e)
            null
        }
    }

    fun importFromUri(context: Context, uri: Uri, blurBoost: Float, sync: Boolean, frame: CropFrame = CropFrame()): WallpaperMeta? {
        val bitmap = try {
            decodeUri(context, uri)
        } catch (e: Throwable) {
            Log.w(TAG, "decode uri failed", e)
            null
        } ?: return null
        return commit(context, bitmap, WallpaperMeta.SOURCE_PICKER, blurBoost, sync, frame)
    }

    fun updateBlur(context: Context, blurBoost: Float): WallpaperMeta? {
        val meta = loadMeta(context) ?: return null
        val original = decode(context, meta.fileName) ?: return null
        return try {
            val blur = BlurredWallpaper.prepare(original, blurBoost)
            writeBitmap(context, blur, meta.blurFileName, Bitmap.CompressFormat.PNG)
            blur.recycle()
            val updated = meta.copy(blurBoost = blurBoost)
            writeMeta(context, updated)
            updated
        } catch (e: Throwable) {
            Log.w(TAG, "update blur failed", e)
            null
        }
    }

    fun updateCrop(context: Context, frame: CropFrame): WallpaperMeta? {
        val meta = loadMeta(context) ?: return null
        val updated = meta.copy(cropZoom = frame.zoom, cropX = frame.centerX, cropY = frame.centerY)
        writeMeta(context, updated)
        return updated
    }

    fun updateScrim(context: Context, override: Float): WallpaperMeta? {
        val meta = loadMeta(context) ?: return null
        val updated = meta.copy(scrimOverride = override)
        writeMeta(context, updated)
        return updated
    }

    fun updateSync(context: Context, sync: Boolean): WallpaperMeta? {
        val meta = loadMeta(context) ?: return null
        val updated = meta.copy(syncSystem = sync)
        writeMeta(context, updated)
        return updated
    }

    fun syncToSystem(context: Context): Boolean {
        val name = loadMeta(context)?.fileName ?: return false
        return pushToSystem(context, decode(context, name))
    }

    private fun renderForSystem(context: Context, source: Bitmap, frame: CropFrame): Bitmap {
        val (viewWidth, viewHeight) = screenSize(context)
        val placement = WallpaperCrop.placement(
            frame,
            source.width,
            source.height,
            viewWidth.toFloat(),
            viewHeight.toFloat(),
        )
        val scale = placement.width / source.width
        val left = (-placement.x / scale).coerceIn(0f, source.width.toFloat())
        val top = (-placement.y / scale).coerceIn(0f, source.height.toFloat())
        val right = (left + viewWidth / scale).coerceIn(0f, source.width.toFloat())
        val bottom = (top + viewHeight / scale).coerceIn(0f, source.height.toFloat())
        val srcWidth = (right - left).coerceAtLeast(1f)
        val srcHeight = (bottom - top).coerceAtLeast(1f)
        val shrink = min(1f, WallpaperMath.MAX_EDGE / maxOf(srcWidth, srcHeight))
        val outWidth = (srcWidth * shrink).toInt().coerceAtLeast(1)
        val outHeight = (srcHeight * shrink).toInt().coerceAtLeast(1)
        val output = Bitmap.createBitmap(outWidth, outHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(output)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG)
        canvas.drawBitmap(
            source,
            Rect(left.toInt(), top.toInt(), right.toInt().coerceAtLeast(left.toInt() + 1), bottom.toInt().coerceAtLeast(top.toInt() + 1)),
            Rect(0, 0, outWidth, outHeight),
            paint,
        )
        return output
    }

    private fun screenSize(context: Context): Pair<Int, Int> {
        val manager = context.getSystemService(WindowManager::class.java)
        val bounds = manager?.currentWindowMetrics?.bounds
        if (bounds != null && bounds.width() > 0 && bounds.height() > 0) {
            return bounds.width() to bounds.height()
        }
        val metrics = context.resources.displayMetrics
        return metrics.widthPixels to metrics.heightPixels
    }

    private fun pushToSystem(context: Context, bitmap: Bitmap?): Boolean {
        if (bitmap == null) return false
        return try {
            val manager = android.app.WallpaperManager.getInstance(context)
            manager.setBitmap(
                bitmap,
                null,
                true,
                android.app.WallpaperManager.FLAG_SYSTEM or android.app.WallpaperManager.FLAG_LOCK,
            )
            true
        } catch (e: Throwable) {
            Log.w(TAG, "setBitmap failed", e)
            false
        } finally {
            bitmap.recycle()
        }
    }

    private fun commit(
        context: Context,
        sourceBitmap: Bitmap,
        source: String,
        blurBoost: Float,
        sync: Boolean,
        frame: CropFrame,
    ): WallpaperMeta? {
        return try {
            val id = System.currentTimeMillis().toString()
            val meta = WallpaperMeta(
                id = id,
                source = source,
                width = sourceBitmap.width,
                height = sourceBitmap.height,
                brightness = BlurredWallpaper.averageBrightness(sourceBitmap),
                topBrightness = WallpaperLoader.topAreaBrightness(sourceBitmap),
                importedAt = System.currentTimeMillis(),
                syncSystem = sync,
                blurBoost = blurBoost,
                cropZoom = frame.zoom,
                cropX = frame.centerX,
                cropY = frame.centerY,
            )
            writeBitmap(context, sourceBitmap, meta.fileName, Bitmap.CompressFormat.JPEG)
            val blur = BlurredWallpaper.prepare(sourceBitmap, blurBoost)
            writeBitmap(context, blur, meta.blurFileName, Bitmap.CompressFormat.PNG)
            blur.recycle()
            writeMeta(context, meta)
            cleanup(context, meta)
            if (sync) {
                val systemBitmap = renderForSystem(context, sourceBitmap, frame)
                pushToSystem(context, systemBitmap)
            }
            meta
        } catch (e: Throwable) {
            Log.w(TAG, "commit wallpaper failed", e)
            null
        } finally {
            sourceBitmap.recycle()
        }
    }

    private fun writeBitmap(context: Context, bitmap: Bitmap, name: String, format: Bitmap.CompressFormat) {
        val target = File(dir(context), name)
        FileOutputStream(target).use { out ->
            bitmap.compress(format, if (format == Bitmap.CompressFormat.JPEG) 95 else 100, out)
        }
    }

    private fun writeMeta(context: Context, meta: WallpaperMeta) {
        val json = JSONObject()
            .put("id", meta.id)
            .put("source", meta.source)
            .put("width", meta.width)
            .put("height", meta.height)
            .put("brightness", meta.brightness.toDouble())
            .put("topBrightness", meta.topBrightness.toDouble())
            .put("importedAt", meta.importedAt)
            .put("syncSystem", meta.syncSystem)
            .put("blurBoost", meta.blurBoost.toDouble())
            .put("cropZoom", meta.cropZoom.toDouble())
            .put("cropX", meta.cropX.toDouble())
            .put("cropY", meta.cropY.toDouble())
            .put("scrimOverride", meta.scrimOverride.toDouble())
        val temp = File(dir(context), "$META.tmp")
        temp.writeText(json.toString())
        if (temp.renameTo(metaFile(context))) return
        temp.delete()
        metaFile(context).writeText(json.toString())
    }

    private fun cleanup(context: Context, meta: WallpaperMeta) {
        val keep = setOf(meta.fileName, meta.blurFileName)
        dir(context).listFiles()?.forEach { file ->
            if (file.name != META && file.name != "$META.tmp" && file.name !in keep) file.delete()
        }
    }

    private fun decode(context: Context, name: String): Bitmap? {
        val file = File(dir(context), name)
        if (!file.exists()) return null
        return try {
            BitmapFactory.decodeFile(file.absolutePath)
        } catch (e: Throwable) {
            Log.w(TAG, "decode failed: $name", e)
            null
        }
    }

    fun previewFromUri(context: Context, uri: Uri, maxEdge: Int = 1920): Bitmap? = decodeUri(context, uri, maxEdge)

    private fun decodeUri(context: Context, uri: Uri, maxEdge: Int = WallpaperMath.MAX_EDGE): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        val sample = WallpaperMath.sampleSizeFor(bounds.outWidth, bounds.outHeight, maxEdge)
        val options = BitmapFactory.Options().apply {
            inSampleSize = sample
            inPreferredConfig = Bitmap.Config.ARGB_8888
        }
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, options)
        } ?: return null
        val rotation = try {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                when (ExifInterface(stream).getAttributeInt(ExifInterface.TAG_ORIENTATION, 0)) {
                    ExifInterface.ORIENTATION_ROTATE_90 -> 90
                    ExifInterface.ORIENTATION_ROTATE_180 -> 180
                    ExifInterface.ORIENTATION_ROTATE_270 -> 270
                    else -> 0
                }
            } ?: 0
        } catch (e: Throwable) {
            Log.w(TAG, "read exif failed", e)
            0
        }
        if (rotation == 0) return decoded
        val matrix = Matrix().apply { postRotate(rotation.toFloat()) }
        val rotated = Bitmap.createBitmap(decoded, 0, 0, decoded.width, decoded.height, matrix, true)
        if (rotated != decoded) decoded.recycle()
        return rotated
    }

    private fun dir(context: Context): File = File(context.filesDir, DIR).apply { mkdirs() }

    private fun metaFile(context: Context): File = File(dir(context), META)
}



