---
name: "launcher-index-bar-and-pinned"
description: "字母索引条与已固定/最近使用（已固定在上）实现要点"
type: project
created: 1798033644273
updated: 1798034249126
---

## MinimalLauncher：字母索引条 + 已固定/最近使用（已实现，实机跑通）

### 核心逻辑（放在 :core，可测）
- `AppLike` 新增 `val key: String get() = packageName`（默认实现），`AppEntry` 覆盖为 `"$packageName/$activityName"`。
- 新增 `data class UsageStat(key: String, count: Int, lastUsed: Long)`。
- `AppQuery.recentlyUsed(apps, stats, max = 5)`：按 lastUsed 降序、count 次键，未知 key 跳过，distinctBy(key)，take(max)。
- `AppQuery.pinned(apps, pinnedKeys)`：**保持固定顺序**，缺失 key 跳过。
- `AppQueryTest` 用例：排序、同时间按次数、跳过已卸载、max 上限、固定顺序/缺失 key（core 用例全绿）。

### 持久化（app 侧）
- `data/UsageStore.kt`：SharedPreferences（名 `minimal_launcher_usage`），
  `usage` 存 JSONArray `[{"k":key,"c":count,"t":lastUsedMillis}]`，最多保留 40 条按 lastUsed 裁剪；
  `pinned` 存 JSONArray 字符串数组。API：`loadStats / record(context,key) / loadPinned / togglePinned(context,key): Boolean`。
- 启动应用前 `record` 记一次使用并刷新状态。

### 交互与布局顺序（用户指定）
- **「已固定」在上，「最近使用」在下**（用户中途要求调换，已改并实测）。
- 长按列表行或「已固定」格子 → `togglePinned` + Toast（"已固定到开始菜单" / "已取消固定"）；已固定行尾显示"已固定"灰字。
- LazyColumn 顶部依次插入 `item(key="pinned")` / `item(key="recent")`，**仅搜索框为空时显示**。
- **列表末尾追加 25% 屏高空白 item**（`LocalConfiguration.current.screenHeightDp.dp * 0.25f`），滚到底不会贴死导航条（用户要求）。
- 字母索引条：`AlphabetIndex` 用 `pointerInput` + `awaitEachGesture` 自己实现按下+拖动（按下即跳转）；
  每个字母 `weight(1f)` 平均分布，按 `y/height*letters.size` 取字母；
  点击 → `headerIndex[letter] + extraRows`（extraRows = 上方 section 数量）后 `scrollToItem`。
- 滚动定位用 `headerIndex`（header letter → LazyColumn 内位置），搜索状态隐藏索引条。
- `AlphabetIndex` 位置：`Box(align = CenterEnd).fillMaxHeight().padding(top=4, bottom=40)`，列表右侧 `padding(end = 26.dp)` 避让。

### Compose 坑
- `FlowRow` 需 `@OptIn(ExperimentalLayoutApi::class)`，`combinedClickable` 需 `ExperimentalFoundationApi`，
  OptIn 要加在使用它的那个函数上（不是只加在 StartSheet 上）。
- 私有 `@Composable` 别命名为 `IconButton`（与 material3 同名易混），实际取名 `AppIcon(entry, size: Dp, onClick: (() -> Unit)?)`。
