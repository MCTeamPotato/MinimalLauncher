---
name: "minimal-launcher-letter-index-and-pin"
description: "MinimalLauncher 字母索引条+已固定/最近使用规格（已固定在上）"
type: project
created: 1798033657182
updated: 1798033954317
---

## minimal-launcher-letter-index-and-pin

## MinimalLauncher：字母索引条 + 已固定/最近使用（2026-12-23 实机验收通过）

### 持久化
- `app/.../data/UsageStore.kt`：SharedPreferences（文件名 `minimal_launcher_usage`），用 `org.json` 存两份数据：
  - `usage`：JSONArray of `{"k":key,"c":count,"t":lastUsedMillis}`，按 lastUsed 倒序裁剪到 40 条（`record()` 时 +1 并刷新时间戳）。
  - `pinned`：JSONArray of key 字符串，保持 pin 顺序；`togglePinned()` 返回新状态。
- 注意：`usage` 只在**真正启动应用**时记录（StartSheet 内 `recordAndLaunch`），不在开始菜单打开时记录。

### core 纯逻辑（可测）
- `AppLike` 新增 `val key: String get() = packageName`（AppEntry 覆盖为 `packageName/activityName`，以便同包多入口区分）。
- 新增 `data class UsageStat(key, count, lastUsed)`（core 包内，Android 无关）。
- `AppQuery.recentlyUsed(apps, stats, max = 5)`：按 lastUsed 倒序、次键 count 倒序，跳过已卸载 key，`distinctBy key`，取前 max。
- `AppQuery.pinned(apps, pinnedKeys)`：按 pinned 顺序映射、跳过缺失 key。
- `AppQueryTest` 24 用例全通过（含最近使用排序/并列按次数/跳过缺失与 max 上限/固定顺序/缺失 key）。

### UI（StartSheet）
- 顶部：搜索框 + 「取消」。`query.isBlank()` 时才显示额外两个 section。
- 列表用**单个 LazyColumn**：`item("pinned")` → `item("recent")` → A–Z rows → `item("bottom-space")`。
  - **顺序（用户 2026-12-23 要求）：「已固定」在上、「最近使用」在下**（最初是 recent 在前，已对调）。
  - `extraRows` 计数用于索引跳转偏移（`scrollToItem(target + extraRows)`）。
- **列表底部留白**：末尾 item 是 `Spacer(Modifier.height(LocalConfiguration.current.screenHeightDp.dp * 0.25f))`，即滑到最后一个应用后还有约 1/4 屏透明空白（用户要求，避免最后一行贴底）。
- 已固定：标题「已固定」+ `FlowRow(maxItemsInEachRow = 5)`，每项 58dp 宽，44dp 图标 + 11sp 名字，长按取消固定。
- 最近使用：标题「最近使用」+ Row 横排图标（46dp，最多 5 个，无文字）。
- 应用行：`combinedClickable`，**长按 = 固定/取消固定**，Toast 提示「已固定到开始菜单 / 已取消固定」；已固定的行尾部显示淡色「已固定」标签（alpha 0.4）。
- 右侧字母索引条 `AlphabetIndex`（私有 composable，26dp 宽，`align(CenterEnd).fillMaxHeight().padding(top=4,bottom=40)`）：
  - 用 `pointerInput` + `awaitEachGesture` 手动处理：`awaitFirstDown` 即跳转，随后循环 `awaitPointerEvent` 直到抬起，拖动实时跳转。
  - 字母 → 位置用比例映射：`ratio = y / heightPx`，`position = (ratio * letters.size).toInt()`；字母用 `Modifier.weight(1f)` 均分高度，与映射一致。
  - 只显示**实际存在的**首字母（`buildHeaderIndex(rows)` 取 LinkedHashMap 首现位置），非全 A–Z。
- 空结果时显示「没有找到应用」。

### 编译坑
- `FlowRow` 需 `@OptIn(ExperimentalLayoutApi::class)`，`combinedClickable` 需 `ExperimentalFoundationApi`；私有 helper 不要叫 `IconButton`（与 material3 易混，已改名 `AppIcon(entry, size: Dp, onClick: (() -> Unit)?)`，null 表示只显示不可点）。

### 清理
- `ui/OutlinedText.kt` 已删除（随时钟一起废弃，用户同意后删）。
