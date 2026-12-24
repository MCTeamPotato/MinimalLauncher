package me.kall.minimal.data

import android.content.Context
import android.util.Log
import me.kall.minimal.core.UsageStat
import org.json.JSONArray
import org.json.JSONObject

object UsageStore {
    private const val TAG = "UsageStore"
    private const val PREFS = "minimal_launcher_usage"
    private const val KEY_USAGE = "usage"
    private const val KEY_PINNED = "pinned"
    private const val MAX_STAT_ENTRIES = 40

    fun loadStats(context: Context): List<UsageStat> {
        val raw = prefs(context).getString(KEY_USAGE, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val stats = ArrayList<UsageStat>(array.length())
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val key = item.optString("k")
                if (key.isEmpty()) continue
                stats.add(UsageStat(key, item.optInt("c", 1), item.optLong("t", 0L)))
            }
            stats
        } catch (e: Throwable) {
            Log.w(TAG, "loadStats failed", e)
            emptyList()
        }
    }

    fun record(context: Context, key: String) {
        val stats = loadStats(context).toMutableList()
        val index = stats.indexOfFirst { it.key == key }
        val now = System.currentTimeMillis()
        if (index >= 0) {
            val old = stats[index]
            stats[index] = UsageStat(key, old.count + 1, now)
        } else {
            stats.add(UsageStat(key, 1, now))
        }
        val trimmed = stats.sortedByDescending { it.lastUsed }.take(MAX_STAT_ENTRIES)
        saveStats(context, trimmed)
    }

    fun loadPinned(context: Context): List<String> {
        val raw = prefs(context).getString(KEY_PINNED, null) ?: return emptyList()
        return try {
            val array = JSONArray(raw)
            val keys = ArrayList<String>(array.length())
            for (i in 0 until array.length()) {
                val key = array.optString(i)
                if (key.isNotEmpty()) keys.add(key)
            }
            keys
        } catch (e: Throwable) {
            Log.w(TAG, "loadPinned failed", e)
            emptyList()
        }
    }

    fun togglePinned(context: Context, key: String): Boolean {
        val pinned = loadPinned(context).toMutableList()
        val pinnedNow: Boolean
        if (pinned.contains(key)) {
            pinned.remove(key)
            pinnedNow = false
        } else {
            pinned.add(key)
            pinnedNow = true
        }
        prefs(context).edit().putString(KEY_PINNED, JSONArray(pinned).toString()).apply()
        return pinnedNow
    }

    fun replacePinned(context: Context, keys: List<String>) {
        val filtered = keys.filter { it.isNotEmpty() }.distinct()
        prefs(context).edit().putString(KEY_PINNED, JSONArray(filtered).toString()).apply()
    }

    fun replaceStats(context: Context, stats: List<UsageStat>) {
        val trimmed = stats.sortedByDescending { it.lastUsed }.take(MAX_STAT_ENTRIES)
        saveStats(context, trimmed)
    }

    private fun saveStats(context: Context, stats: List<UsageStat>) {
        val array = JSONArray()
        for (stat in stats) {
            val item = JSONObject()
            item.put("k", stat.key)
            item.put("c", stat.count)
            item.put("t", stat.lastUsed)
            array.put(item)
        }
        prefs(context).edit().putString(KEY_USAGE, array.toString()).apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
