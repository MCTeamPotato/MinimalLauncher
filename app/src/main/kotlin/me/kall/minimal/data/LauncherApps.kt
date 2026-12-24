package me.kall.minimal.data

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.ResolveInfo
import android.util.Log
import me.kall.minimal.core.AppQuery

object LauncherApps {
    private const val TAG = "LauncherApps"

    fun load(context: Context, iconPack: String? = null): List<AppEntry> {
        val pm = context.packageManager
        val query = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val resolved: List<ResolveInfo> = pm.queryIntentActivities(query, 0)
        val self = context.packageName
        val entries = resolved
            .filter { it.activityInfo != null && it.activityInfo.packageName != self }
            .map { info ->
                val label = info.loadLabel(pm).toString()
                val pinyin = PinyinIndex.build(label)
                AppEntry(
                    label = label,
                    packageName = info.activityInfo.packageName,
                    activityName = info.activityInfo.name,
                    icon = info.loadIcon(pm),
                    isSystemApp = (info.activityInfo.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM) != 0,
                    pinyinFull = pinyin.full,
                    pinyinInitials = pinyin.initials,
                )
            }
            .distinctBy { it.key }
            .let { AppQuery.sortByLabel(it) }
        if (iconPack.isNullOrEmpty()) return entries
        val overrides = try {
            IconPackStore.overridesFor(
                context,
                iconPack,
                entries.map { IconPackStore.componentOf(it.packageName, it.activityName) }.toSet(),
            )
        } catch (e: Throwable) {
            Log.w(TAG, "icon pack apply failed: " + iconPack, e)
            emptyMap()
        }
        if (overrides.isEmpty()) return entries
        return entries.map { entry ->
            val key = IconPackStore.componentOf(entry.packageName, entry.activityName)
            val icon = overrides[key]
            if (icon == null) entry else entry.copy(icon = icon)
        }
    }

    fun launch(context: Context, entry: AppEntry) {
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setClassName(entry.packageName, entry.activityName)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        try {
            context.startActivity(intent)
        } catch (e: Exception) {
            Log.w(TAG, "launch failed: " + entry.key, e)
        }
    }
}
