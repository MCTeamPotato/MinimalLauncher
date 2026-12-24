package me.kall.minimal.data

import android.content.Context
import android.provider.Settings
import android.util.Log
import org.json.JSONArray
import org.json.JSONObject

class OpenedApp(val packageName: String, val openedAt: Long)

object OpenAppsStore {
    private const val TAG = "OpenAppsStore"
    private const val PREFS = "minimal_launcher_open_apps"
    private const val KEY_OPEN = "open"
    private const val KEY_BOOT = "boot_count"
    private const val MAX_ENTRIES = 20

    fun list(context: Context): List<OpenedApp> {
        val prefs = prefs(context)
        val currentBoot = bootCount(context)
        val storedBoot = prefs.getInt(KEY_BOOT, -1)
        if (storedBoot != currentBoot) {
            prefs.edit().putInt(KEY_BOOT, currentBoot).putString(KEY_OPEN, null).apply()
            return emptyList()
        }
        val raw = prefs.getString(KEY_OPEN, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val result = ArrayList<OpenedApp>(array.length())
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val pkg = item.optString("p")
                if (pkg.isEmpty()) continue
                result.add(OpenedApp(pkg, item.optLong("t", 0L)))
            }
            result
        } catch (e: Throwable) {
            Log.w(TAG, "list failed", e)
            emptyList()
        }
    }

    fun markOpen(context: Context, packageName: String) {
        if (packageName.isEmpty()) return
        val entries = list(context).filter { it.packageName != packageName }.toMutableList()
        entries.add(0, OpenedApp(packageName, System.currentTimeMillis()))
        save(context, entries.take(MAX_ENTRIES))
    }

    fun markClosed(context: Context, packageName: String) {
        if (packageName.isEmpty()) return
        val entries = list(context)
        if (entries.none { it.packageName == packageName }) return
        save(context, entries.filter { it.packageName != packageName })
    }

    fun replaceAll(context: Context, entries: List<OpenedApp>) {
        save(context, entries.sortedByDescending { it.openedAt }.take(MAX_ENTRIES))
    }

    private fun save(context: Context, entries: List<OpenedApp>) {
        val array = JSONArray()
        for (entry in entries) {
            val item = JSONObject()
            item.put("p", entry.packageName)
            item.put("t", entry.openedAt)
            array.put(item)
        }
        prefs(context).edit()
            .putInt(KEY_BOOT, bootCount(context))
            .putString(KEY_OPEN, array.toString())
            .apply()
    }

    private fun bootCount(context: Context): Int {
        return try {
            Settings.Global.getInt(context.contentResolver, Settings.Global.BOOT_COUNT, -1)
        } catch (e: Throwable) {
            -1
        }
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
