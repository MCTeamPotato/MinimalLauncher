package me.kall.minimal.data

import android.content.Context

object RecentAppsProvider {

    fun load(context: Context, apps: List<AppEntry>, limit: Int): List<AppEntry> {
        if (apps.isEmpty() || limit <= 0) return emptyList()
        val byPackage = LinkedHashMap<String, AppEntry>()
        for (app in apps) {
            if (!byPackage.containsKey(app.packageName)) byPackage[app.packageName] = app
        }
        return OpenAppsStore.list(context)
            .sortedByDescending { it.openedAt }
            .mapNotNull { byPackage[it.packageName] }
            .distinctBy { it.key }
            .take(limit)
    }
}
