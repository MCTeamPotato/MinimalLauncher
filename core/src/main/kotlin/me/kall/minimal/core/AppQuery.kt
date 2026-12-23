package me.kall.minimal.core

import java.text.Collator
import java.util.Locale

interface AppLike {
    val label: String
    val packageName: String
    val initial: String
        get() = AppQuery.initialOf(label)
    val pinyinFull: String
        get() = ""
    val pinyinInitials: String
        get() = ""
    val key: String
        get() = packageName
}

data class UsageStat(val key: String, val count: Int, val lastUsed: Long)

sealed interface AppListRow<out T : AppLike> {
    data class Header(val letter: String) : AppListRow<Nothing>

    data class Item<T : AppLike>(val app: T) : AppListRow<T>
}

object AppQuery {

    private val collator: Collator = Collator.getInstance(Locale.CHINA).apply {
        strength = Collator.PRIMARY
    }

    private val BOUNDARIES: List<Pair<String, String>> = listOf(
        "A" to "阿",
        "B" to "八",
        "C" to "擦",
        "D" to "搭",
        "E" to "蛾",
        "F" to "发",
        "G" to "噶",
        "H" to "哈",
        "J" to "击",
        "K" to "喀",
        "L" to "拉",
        "M" to "妈",
        "N" to "拿",
        "O" to "哦",
        "P" to "啪",
        "Q" to "期",
        "R" to "然",
        "S" to "撒",
        "T" to "塌",
        "W" to "挖",
        "X" to "昔",
        "Y" to "压",
        "Z" to "匝",
    )

    fun compareLabels(left: String, right: String): Int = collator.compare(left, right)

    fun <T : AppLike> sortByLabel(apps: List<T>): List<T> =
        apps.sortedWith { left, right ->
            val byInitial = left.initial.compareTo(right.initial)
            if (byInitial != 0) byInitial else compareLabels(left.label, right.label)
        }

    fun initialOf(label: String): String {
        val trimmed = label.trim()
        if (trimmed.isEmpty()) return "#"
        val first = trimmed.substring(0, 1)
        val code = first[0].code
        if (code < 128) {
            return first.uppercase()
        }
        var matched = "#"
        for (boundary in BOUNDARIES) {
            if (collator.compare(first, boundary.second) >= 0) {
                matched = boundary.first
            } else {
                break
            }
        }
        return matched
    }

    fun <T : AppLike> filter(apps: List<T>, query: String): List<T> {
        val keyword = query.trim()
        if (keyword.isEmpty()) return apps
        val lowered = keyword.lowercase(Locale.ROOT).replace(" ", "")
        return apps.filter { app ->
            app.label.contains(keyword, ignoreCase = true) ||
                app.packageName.contains(keyword, ignoreCase = true) ||
                matchesPinyin(app.pinyinFull, lowered) ||
                matchesPinyin(app.pinyinInitials, lowered)
        }
    }

    private fun matchesPinyin(index: String, lowered: String): Boolean =
        index.isNotEmpty() && index.contains(lowered)

    fun <T : AppLike> alphabetRows(apps: List<T>): List<AppListRow<T>> {
        val rows = ArrayList<AppListRow<T>>(apps.size + 26)
        var currentLetter: String? = null
        for (app in apps) {
            if (app.initial != currentLetter) {
                currentLetter = app.initial
                rows.add(AppListRow.Header(app.initial))
            }
            rows.add(AppListRow.Item(app))
        }
        return rows
    }

    fun <T : AppLike> pickDock(apps: List<T>, preferredPackages: List<String>, max: Int = 4): List<T> {
        val picked = ArrayList<T>(max)
        for (packageName in preferredPackages) {
            if (picked.size >= max) break
            val hit = apps.firstOrNull { it.packageName == packageName } ?: continue
            picked.add(hit)
        }
        return picked
    }

    fun <T : AppLike> recentlyUsed(apps: List<T>, stats: List<UsageStat>, max: Int = 5): List<T> {
        if (max <= 0) return emptyList()
        val byKey = apps.associateBy { it.key }
        return stats
            .sortedWith(
                compareByDescending<UsageStat> { it.lastUsed }.thenByDescending { it.count },
            )
            .mapNotNull { byKey[it.key] }
            .distinctBy { it.key }
            .take(max)
    }

    fun <T : AppLike> pinned(apps: List<T>, pinnedKeys: List<String>): List<T> {
        val byKey = apps.associateBy { it.key }
        return pinnedKeys.mapNotNull { byKey[it] }.distinctBy { it.key }
    }
}
