package me.kall.minimal.data

import android.content.Context

object DockPrefs {
    private const val PREFS = "minimal_launcher_dock"
    private const val KEY_ENABLED = "enabled"
    private const val KEY_COUNT = "count"

    const val MIN_COUNT = 3
    const val MAX_COUNT = 6
    const val DEFAULT_COUNT = 5

    fun enabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, true)

    fun setEnabled(context: Context, value: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, value).apply()
    }

    fun count(context: Context): Int {
        val raw = prefs(context).getInt(KEY_COUNT, DEFAULT_COUNT)
        return raw.coerceIn(MIN_COUNT, MAX_COUNT)
    }

    fun setCount(context: Context, value: Int) {
        prefs(context).edit().putInt(KEY_COUNT, value.coerceIn(MIN_COUNT, MAX_COUNT)).apply()
    }

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
