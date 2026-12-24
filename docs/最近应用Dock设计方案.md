# 最近应用 Dock 设计方案

> 状态：**已实现（2026-12-24，M5）**
> 关联：`docs/极简桌面设计方案.md`（三层结构 / 底栏一节）

---

## 一、要解决的问题

HyperOS 4 的「三」最近任务在**默认桌面为第三方应用**时会降级转场：点卡片后旧卡片（stub view）
会压在新应用前面约 0.85–1.1s（日志已确认为 `com.miui.home` 的 `third-party default home, use basic ActivityOptions` 分支，应用侧无法修复）。

**对策：让用户不再需要使用「三」。** 桌面底部常驻一条 Dock，一键切回正在使用的应用。

## 二、取舍（已与用户确认）

- 接受：底部一小条壁纸被 Dock 挡住。
- 坚持：无标签、图标 ≤6 个、无花哨动画、极淡玻璃底。
- 与旧方案的区别：被否掉的是「固定 4 个常驻应用」，现在是随使用变化的动态列表。

## 三、数据来源：零权限的自维护「打开列表」

先说结论：**第三方应用无法可靠得知别的应用是否还在运行**。

| 方案 | 结果 |
|---|---|
| `getRunningAppProcesses()` / `getRecentTasks()` | 对第三方只返回自己的，❌ |
| Shizuku / root（`dumpsys activity recents`、`IActivityManager.getTasks`） | 能拿真实任务栈，但要装 Shizuku 且重启后要重新拉起服务（曾实现，2026-12-24 按用户要求 deprecate） |
| `PACKAGE_USAGE_STATS`（使用情况访问） | 只有「最近使用」，分不清存活（曾实现，同批删除） |
| **自维护 `OpenAppsStore`** | ✅ 最终方案：零权限 |

**自维护模型**

- `OpenAppsStore` 存 `List<{packageName, openedAt}>`（SharedPreferences，最多 20 条）。
- 从开始菜单或 Dock 启动应用 → `markOpen`（写入/刷新时间戳）。
- 上滑 Dock 图标（无需长按）→ markClosed（从列表删除）。
- **重启手机 → 整个清空**：用 `Settings.Global.BOOT_COUNT` 判断，这是唯一可靠的「任务都没了」信号。
- Dock 显示：按 `openedAt` 倒序，过滤掉没有桌面启动入口的包，取前 N。

**已知缺口**（用户已接受）：应用自己按返回键退出、或被系统内存回收时，我们收不到通知，它会留在 Dock 上，
点一下是冷启动。用户的使用习惯是所有应用都从桌面打开、用 Dock 切回，所以这个缺口几乎不触发。

## 四、显示规则

- 位置：底部居中，`navigationBarsPadding() + 14dp`；整条高 64dp（图标垂直居中）。
- 数量：**可配置 3–6，默认 5**；有 1 个及以上就显示（只剩 0 个时隐藏）。
- 图标：48dp，间距 16dp，无标签。
- 背景：极淡玻璃底（黑色 18%，圆角 32dp）。
- 刷新：`ON_RESUME`、启动后（乐观置顶）、删除后、图标包/应用列表变化。
- 开始菜单打开时 Dock 不绘制（`!sheetOpen`）。

## 五、交互

- 点击图标 → `LauncherApps.launch()`（`NEW_TASK | RESET_TASK_IF_NEEDED`），并置顶。
- **直接上滑 >48dp**（不需要先长按）→ 从 Dock 移除（markClosed），图标随手淡出；轻点仍然只是启动。
- 与隐形热区的冲突：Dock 画在热区之后（更高 z），点击优先命中 Dock。
- 编辑面板：「最近应用 Dock」开关（默认开）+ 数量 3–6。

## 六、为什么绕开了「三」

从 Dock 启动 = 普通 `startActivity`，走系统标准应用启动转场，不经过 `com.miui.home` 的 `RecentsActivity`，
因此不会触发 stub view 残留。三键仍在，只是不再需要按。

## 七、技术落点

| 文件 | 说明 |
|---|---|
| `app/…/data/OpenAppsStore.kt` | 开启列表（含 `BOOT_COUNT` 清空） |
| `app/…/data/RecentAppsProvider.kt` | 包名 → `AppEntry` 映射，倒序取前 N |
| `app/…/data/DockPrefs.kt` | 开关、数量 |
| pp/…/ui/HomeDock.kt | 玻璃 pill + 点击 / 直接上滑移除手势 |
| `app/…/ui/HomeScreen.kt` | `ON_RESUME` 刷新、启动/删除回调、渲染 |
| `app/…/ui/EditPanel.kt` | Dock 开关与数量档 |
