package me.kall.minimal.core

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

private data class FakeApp(
    override val label: String,
    override val packageName: String,
    override val pinyinFull: String = "",
    override val pinyinInitials: String = "",
    override val key: String = packageName,
) : AppLike

class AppQueryTest {

    private val apps = listOf(
        FakeApp("爱奇艺", "com.qiyi.video"),
        FakeApp("Authy", "com.authy.authy"),
        FakeApp("bilibili", "tv.danmaku.bili"),
        FakeApp("相机", "com.android.camera"),
        FakeApp("电话", "com.android.contacts"),
        FakeApp("微信", "com.tencent.mm"),
        FakeApp("闲鱼", "com.taobao.idlefish"),
        FakeApp("顺丰速运", "com.sf.android"),
        FakeApp("Chrome", "com.android.chrome"),
    )

    @Test
    fun latinInitialIsUppercasedFirstChar() {
        assertEquals("A", AppQuery.initialOf("authy"))
        assertEquals("C", AppQuery.initialOf("  Chrome "))
        assertEquals("8", AppQuery.initialOf("8番出口"))
    }

    @Test
    fun chineseInitialUsesPinyin() {
        assertEquals("A", AppQuery.initialOf("爱奇艺"))
        assertEquals("D", AppQuery.initialOf("电话"))
        assertEquals("S", AppQuery.initialOf("顺丰速运"))
        assertEquals("W", AppQuery.initialOf("微信"))
        assertEquals("X", AppQuery.initialOf("闲鱼"))
        assertEquals("X", AppQuery.initialOf("相机"))
    }

    @Test
    fun blankInitialFallsBackToHash() {
        assertEquals("#", AppQuery.initialOf("   "))
    }

    @Test
    fun sortPutsLatinBeforeChineseAndChineseByPinyin() {
        val sorted = AppQuery.sortByLabel(apps)
        assertEquals(
            listOf("A", "A", "B", "C", "D", "S", "W", "X", "X"),
            sorted.map { it.initial },
        )
        assertEquals("Authy", sorted[0].label)
        assertEquals("爱奇艺", sorted[1].label)
    }

    @Test
    fun emptyQueryKeepsEveryApp() {
        assertEquals(apps, AppQuery.filter(apps, ""))
        assertEquals(apps, AppQuery.filter(apps, "   "))
    }

    @Test
    fun queryMatchesLabelIgnoringCase() {
        val result = AppQuery.filter(apps, "AUTH")
        assertEquals(1, result.size)
        assertEquals("Authy", result[0].label)
    }

    @Test
    fun queryMatchesPackageName() {
        val result = AppQuery.filter(apps, "com.tencent")
        assertEquals(1, result.size)
        assertEquals("微信", result[0].label)
    }

    @Test
    fun queryWithoutMatchReturnsEmpty() {
        assertTrue(AppQuery.filter(apps, "不存在的应用").isEmpty())
    }

    @Test
    fun queryMatchesPinyinInitials() {
        val indexed = listOf(
            FakeApp("微信", "com.tencent.mm", "weixin", "wx"),
            FakeApp("爱奇艺", "com.qiyi.video", "aiqiyi", "aqy"),
            FakeApp("闲鱼", "com.taobao.idlefish", "xianyu", "xy"),
        )
        assertEquals(listOf("微信"), AppQuery.filter(indexed, "wx").map { it.label })
        assertEquals(listOf("爱奇艺"), AppQuery.filter(indexed, "aqy").map { it.label })
        assertEquals(listOf("闲鱼"), AppQuery.filter(indexed, "XY").map { it.label })
    }

    @Test
    fun queryMatchesFullPinyin() {
        val indexed = listOf(
            FakeApp("微信", "com.tencent.mm", "weixin", "wx"),
            FakeApp("爱奇艺", "com.qiyi.video", "aiqiyi", "aqy"),
        )
        assertEquals(listOf("微信"), AppQuery.filter(indexed, "weixin").map { it.label })
        assertEquals(listOf("微信"), AppQuery.filter(indexed, "wei").map { it.label })
        assertEquals(listOf("爱奇艺"), AppQuery.filter(indexed, "qiyi").map { it.label })
    }

    @Test
    fun pinyinMatchToleratesSpacesAndCase() {
        val indexed = listOf(FakeApp("微信", "com.tencent.mm", "weixin", "wx"))
        assertEquals(1, AppQuery.filter(indexed, " W X ").size)
        assertEquals(1, AppQuery.filter(indexed, " Wei Xin ").size)
    }

    @Test
    fun appWithoutPinyinStillMatchesByLabel() {
        val plain = listOf(FakeApp("Chrome", "com.android.chrome"))
        assertEquals(1, AppQuery.filter(plain, "chrome").size)
        assertTrue(AppQuery.filter(plain, "wx").isEmpty())
    }

    @Test
    fun alphabetRowsInsertsOneHeaderPerLetter() {
        val rows = AppQuery.alphabetRows(AppQuery.sortByLabel(apps))
        val headers = rows.filterIsInstance<AppListRow.Header>().map { it.letter }
        assertEquals(listOf("A", "B", "C", "D", "S", "W", "X"), headers)
        assertEquals(apps.size + headers.size, rows.size)
    }

    @Test
    fun alphabetRowsGroupsSameLetterTogether() {
        val duplicated = listOf(
            FakeApp("闲鱼", "com.taobao.idlefish"),
            FakeApp("相机", "com.android.camera"),
            FakeApp("微信", "com.tencent.mm"),
        )
        val rows = AppQuery.alphabetRows(AppQuery.sortByLabel(duplicated))
        val headers = rows.filterIsInstance<AppListRow.Header>()
        assertEquals(listOf("W", "X"), headers.map { it.letter })
        assertEquals(5, rows.size)
    }

    @Test
    fun alphabetRowsIsEmptyForEmptyInput() {
        assertTrue(AppQuery.alphabetRows(emptyList<FakeApp>()).isEmpty())
    }

    @Test
    fun dockFollowsPreferenceOrder() {
        val preferred = listOf("com.android.contacts", "com.tencent.mm", "com.android.camera")
        val dock = AppQuery.pickDock(apps, preferred)
        assertEquals(listOf("电话", "微信", "相机"), dock.map { it.label })
    }

    @Test
    fun dockSkipsMissingPackagesWithoutHoles() {
        val preferred = listOf("not.installed", "com.android.chrome", "another.missing", "com.tencent.mm")
        val dock = AppQuery.pickDock(apps, preferred)
        assertEquals(listOf("Chrome", "微信"), dock.map { it.label })
    }

    @Test
    fun dockNeverExceedsFourIcons() {
        val many = List(10) { FakeApp("App$it", "pkg.$it") }
        val preferred = many.map { it.packageName }
        assertEquals(4, AppQuery.pickDock(many, preferred).size)
        assertEquals(2, AppQuery.pickDock(many, preferred, max = 2).size)
    }

    @Test
    fun recentlyUsedSortsByLastUsedDesc() {
        val stats = listOf(
            UsageStat("com.tencent.mm", 9, 100L),
            UsageStat("com.android.camera", 1, 300L),
            UsageStat("com.android.contacts", 5, 200L),
        )
        val recent = AppQuery.recentlyUsed(apps, stats, max = 5)
        assertEquals(listOf("相机", "电话", "微信"), recent.map { it.label })
    }

    @Test
    fun recentlyUsedBreaksTiesByCount() {
        val stats = listOf(
            UsageStat("com.tencent.mm", 2, 500L),
            UsageStat("com.android.camera", 8, 500L),
        )
        val recent = AppQuery.recentlyUsed(apps, stats, max = 5)
        assertEquals(listOf("相机", "微信"), recent.map { it.label })
    }

    @Test
    fun recentlyUsedSkipsUninstalledKeysAndCapsSize() {
        val stats = listOf(
            UsageStat("gone.app", 3, 900L),
            UsageStat("com.tencent.mm", 2, 400L),
            UsageStat("com.android.camera", 2, 300L),
            UsageStat("com.android.chrome", 1, 200L),
        )
        val recent = AppQuery.recentlyUsed(apps, stats, max = 2)
        assertEquals(listOf("微信", "相机"), recent.map { it.label })
        assertTrue(AppQuery.recentlyUsed(apps, stats, max = 0).isEmpty())
    }

    @Test
    fun pinnedKeepsPinnedOrder() {
        val keys = listOf("com.android.chrome", "com.tencent.mm")
        assertEquals(listOf("Chrome", "微信"), AppQuery.pinned(apps, keys).map { it.label })
    }

    @Test
    fun pinnedSkipsMissingKeys() {
        val keys = listOf("gone.app", "com.android.camera", "com.tencent.mm")
        assertEquals(listOf("相机", "微信"), AppQuery.pinned(apps, keys).map { it.label })
        assertTrue(AppQuery.pinned(apps, emptyList()).isEmpty())
    }
}
