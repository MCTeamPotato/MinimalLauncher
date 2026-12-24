package me.kall.minimal.data

import android.content.Context
import android.net.Uri
import android.util.Log
import me.kall.minimal.core.CropFrame
import me.kall.minimal.core.UsageStat
import org.json.JSONArray
import org.json.JSONObject

object BackupStore {
    private const val TAG = "BackupStore"
    private const val VERSION = 1
    private const val APP_ID = "minimal-launcher"

    fun export(context: Context, uri: Uri): Boolean {
        return try {
            val root = JSONObject()
            root.put("app", APP_ID)
            root.put("version", VERSION)
            root.put("exportedAt", System.currentTimeMillis())

            root.put("pinned", JSONArray(UsageStore.loadPinned(context)))

            val usage = JSONArray()
            for (stat in UsageStore.loadStats(context)) {
                val item = JSONObject()
                item.put("k", stat.key)
                item.put("c", stat.count)
                item.put("t", stat.lastUsed)
                usage.put(item)
            }
            root.put("usage", usage)

            val meta = WallpaperStore.loadMeta(context)
            if (meta != null) {
                val wallpaper = JSONObject()
                wallpaper.put("cropZoom", meta.cropZoom.toDouble())
                wallpaper.put("cropX", meta.cropX.toDouble())
                wallpaper.put("cropY", meta.cropY.toDouble())
                wallpaper.put("blurBoost", meta.blurBoost.toDouble())
                wallpaper.put("scrimOverride", meta.scrimOverride.toDouble())
                wallpaper.put("syncSystem", meta.syncSystem)
                root.put("wallpaper", wallpaper)
            }

            val pack = IconPackStore.selected(context)
            if (pack != null) root.put("iconPack", pack)

            val stream = context.contentResolver.openOutputStream(uri) ?: return false
            stream.use { it.write(root.toString(2).toByteArray(Charsets.UTF_8)) }
            true
        } catch (e: Throwable) {
            Log.w(TAG, "export failed", e)
            false
        }
    }

    fun import(context: Context, uri: Uri): Boolean {
        return try {
            val raw = context.contentResolver.openInputStream(uri)?.use {
                it.readBytes().toString(Charsets.UTF_8)
            } ?: return false
            if (raw.isBlank()) return false
            val root = JSONObject(raw)
            if (root.optString("app") != APP_ID) return false
            if (root.optInt("version", 0) > VERSION) return false

            root.optJSONArray("pinned")?.let { array ->
                val keys = ArrayList<String>(array.length())
                for (i in 0 until array.length()) {
                    val key = array.optString(i)
                    if (key.isNotEmpty()) keys.add(key)
                }
                UsageStore.replacePinned(context, keys)
            }

            root.optJSONArray("usage")?.let { array ->
                val stats = ArrayList<UsageStat>(array.length())
                for (i in 0 until array.length()) {
                    val item = array.optJSONObject(i) ?: continue
                    val key = item.optString("k")
                    if (key.isEmpty()) continue
                    stats.add(UsageStat(key, item.optInt("c", 1), item.optLong("t", 0L)))
                }
                UsageStore.replaceStats(context, stats)
            }

            root.optJSONObject("wallpaper")?.let { wallpaper ->
                WallpaperStore.updateCrop(
                    context,
                    CropFrame(
                        zoom = wallpaper.optDouble("cropZoom", 1.0).toFloat(),
                        centerX = wallpaper.optDouble("cropX", 0.5).toFloat(),
                        centerY = wallpaper.optDouble("cropY", 0.5).toFloat(),
                    ),
                )
                WallpaperStore.updateBlur(
                    context,
                    wallpaper.optDouble("blurBoost", WallpaperMeta.DEFAULT_BLUR_BOOST.toDouble()).toFloat(),
                )
                WallpaperStore.updateScrim(
                    context,
                    wallpaper.optDouble("scrimOverride", WallpaperMeta.AUTO_SCRIM.toDouble()).toFloat(),
                )
                WallpaperStore.updateSync(context, wallpaper.optBoolean("syncSystem", true))
            }

            if (root.has("iconPack")) {
                IconPackStore.setSelected(context, root.optString("iconPack", ""))
            }
            true
        } catch (e: Throwable) {
            Log.w(TAG, "import failed", e)
            false
        }
    }
}
