# 最近应用 Dock 设计方案（策划稿）

> 状态：**策划中，未实现**
> 目标版本：M5
> 关联：`docs/极简桌面设计方案.md`（本文成立后需把「已废弃 Dock」一节改写）

---

## 一、要解决的问题

HyperOS 4 的「三」最近任务在**默认桌面为第三方应用**时会降级转场：点卡片后旧卡片（stub view）
会压在新应用前面约 0.85–1.1s，视觉上是「悬浮窗不消失」。日志已确认为 `com.miui.home` 内部的
`third-party default home, use basic ActivityOptions` 分支，应用侧无法修复。

**对策：让用户不再需要使用「三」。** 在桌面底部常驻一条 Dock，显示最近使用的应用，一键切回。

## 二、取舍（已与用户确认）

- 用户明确接受：**宁愿底部一小条壁纸被 Dock 挡住**，也不想再碰系统最近任务。
- 仍然坚持的底线：
  - 无文字标签、无小组件、无时钟（与整体极简一致）。
  - 图标数量少（最多 5 个），不做分页、不做滚动。
  - 不做入场动画、不做缩放动效。
- 与旧方案的区别：被否掉的是「固定 4 个常驻应用（电话/相机/微信/浏览器）」，
  现在是「**动态的最近使用**」，内容随使用变化，有实际功能。

## 三、数据来源：怎样才能知道「最近在跑的是哪些应用」

**先厘清语义**：「运行中」在 Android 上指**还活着的任务栈**（切回去能恢复现场），不是「进程还在」。
进程列表里大量后台服务没有界面，放进 Dock 没意义；我们要的是「有任务栈、能一键切回的应用」。

| 方案 | 可行性 | 结论 |
|---|---|---|
| `ActivityManager.getRunningAppProcesses()` | 第三方只能看到自己的进程 | ❌ 不可用 |
| `ActivityManager.getRunningTasks()` / `getRecentTasks()` | 需要 `REAL_GET_TASKS`（signature\|privileged），第三方只返回自己任务的子集 | ❌ 普通权限不可用；**经 Shizuku/shell UID 调用可用**（见下） |
| `UsageStatsManager.queryEvents()` | 需要 `PACKAGE_USAGE_STATS`（「使用情况访问」权限）；拿到的是「最近使用」而不是「是否还活着」 | ⚠️ 近似方案 |
| 自建启动记录 `UsageStore` | 零权限，已记录 `lastUsed` | ⚠️ 近似方案（兜底） |
| **Shizuku（shell UID 代理调用 `IActivityManager`）** | 免 root，可用 `getTasks()` 拿到真实任务栈列表（含是否可见、taskId、包名），这就是「三」用的同一份数据 | ✅ **最贴近需求**，但要装 Shizuku（每次重启需重新启动服务） |
| root | 直接读 `/proc`、`dumpsys activity` | 可行但代价大，不作首选 |

**三种可选路线**

- **路线 A（零依赖近似）**：只看「最近使用」（UsageStats 或自建记录）。
  优点：不用装任何东西。缺点：**已经死掉的应用也会出现**（点了是冷启动），且顺序不等于任务栈顺序。
- **路线 B（Shizuku 真任务栈，推荐目标态）**：通过 Shizuku 以 shell 身份调 `getTasks(maxNum, onlyVisible=false, …)`，
  按 `lastActiveTime` 倒序取前 N 个应用（不区分系统应用）。切回来的一定是还活着的那份现场。
  缺点：Shizuku 没启动时降级到路线 A。
- **路线 C（root）**：不推荐，只为这一个功能不值。

**无论哪条路线**：Dock 里点启动都写一条 `UsageStore.record`，保证降级数据在更新；
映射统一走「包名 → 我们已加载的 `AppEntry`」，找不到桌面图标的应用直接丢弃。

## 四、显示规则

- 位置：底部居中，`navigationBarsPadding() + 12dp`，整条高度 64dp。
- 数量：**可配置 3–6 个，默认 5**；实际可用数量少于 2 个时不显示 Dock（首次使用不出现孤立图标）。
- 图标：48dp，间距 16dp；无标签。
- 可读性：整条包一层「极淡玻璃底」——圆角 32dp、黑色 18% 底 + 可选的高斯模糊（复用开始菜单的模糊位图），
  保证亮壁纸上图标也能看清。强度先硬编码 18%。
- 排序：按任务 `lastActiveTime` 倒序（路线 B）；降级时按 `lastUsed` 倒序（路线 A）。
- **列表永远是从数据源重新计算的「过滤 tombstone 后取前 N」**，不是一份固定的图标数组。
  因此删掉一个图标后，原本因为数量上限没显示出来的下一个运行中应用会自动补位，
  Dock 保持满格（不足 N 个时才变短，少于 2 个时隐藏）。
- 排除：自身、无 launcher activity 的包（系统 UI、输入法这类没有桌面图标、也无从启动的进程）。
  **系统应用不特殊对待**：谁在运行就显示谁（相机、设置等该出现就出现）。
- 刷新时机：
  - `ON_RESUME`（从某个应用回到桌面时重排）。
  - Dock 内点击启动后立即把该应用提到队首（乐观更新）。
  - 图标包/应用列表变更（`appRevision`）时重新映射。

## 五、交互与冲突

- 点击图标 → `LauncherApps.launch()`（`NEW_TASK | RESET_TASK_IF_NEEDED`，会切回该应用已有任务）。
- **长按图标后上滑 → 从 Dock 移除，并杀掉该应用**（`am force-stop <包名>`，经 Shizuku 的 shell 身份执行）：
  - 上滑超过约 48dp 即判定为删除，松手生效；图标随手淡出（不做弹跳/缩放花哨效果）。
  - 删除要「粘住」：写一条 tombstone 记录（包名 + 删除时间），此后只要该应用的 `lastActiveTime`
    早于 tombstone 就不再出现在 Dock，**直到用户再次启动它**（否则 UsageStats 会立刻把它带回来）。
  - Shizuku 不可用时：只从 Dock 移除（仍写 tombstone），不杀进程。
- 长按不放（未上滑）：一期不做任何事（不弹菜单、不进编辑）。
- 与隐形热区的冲突：现有热区是「屏宽 82% × 屏高 50%，贴底部」的透明 `Box`。
  Dock 要画在热区**之后**（更高 z 层），让 Dock 的点击优先命中；Dock 之外的区域仍然是热区，行为不变。
- 与开始菜单：开始菜单打开时 Dock 一起被覆盖（z 序在下面），不需要单独处理。
- 上滑回桌面：不绑定，不受影响。
- 开关：编辑面板加一项「显示最近应用 Dock」，默认**开**；另有一项「Dock 应用数量」（3–6，默认 5）。

## 六、为什么这样就绕开了「三」的问题

从 Dock 启动应用 = 一条普通的 `startActivity`，走系统标准的应用启动转场，
**完全不经过 `com.miui.home` 的 `RecentsActivity`**，因此不会触发 stub view 残留。
三键仍然在，只是用户不再需要按。

## 七、技术落点

| 文件 | 改动 |
|---|---|
| `data/RecentAppsProvider.kt` | 新增。`load(context, apps: List<AppEntry>, limit: Int): List<AppEntry>`；优先 Shizuku 任务栈，不可用时回退 UsageStats / UsageStore |
| `data/TaskStackSource.kt` | 新增（路线 B 才需要）。Shizuku 绑定 + `ActivityManager.getTasks()` 代理调用 + `forceStopPackage()`；链接 `dev.rikka.shizuku:api` + `provider` |
| `data/DockPrefs.kt` | 新增。Dock 开关、数量、tombstone（删除过的应用 + 时间） |
| `data/UsageStore.kt` | 不改（已有 `lastUsed`）；`record` 调用点从 `StartSheet` 收进 `LauncherApps.launch()` 更合理（可选） |
| `ui/HomeDock.kt` | 新增 Composable：`entries`、`onLaunch`、玻璃底 |
| `ui/HomeScreen.kt` | 新增 `recentApps` 状态；`ON_RESUME` 刷新；Dock 插在 `SearchPill` 之后；开关状态读取 |
| `ui/EditPanel.kt` | 新增「显示最近应用 Dock」开关 + 「Dock 应用数量」（3–6）+ 「数据来源：任务栈 / 最近使用」状态行 |
| `AndroidManifest.xml` | 路线 A 需 `<uses-permission android:name="android.permission.PACKAGE_USAGE_STATS" />`（`tools:ignore="ProtectedPermissions"`）；路线 B 需 Shizuku 的 `<provider>` 声明 |

## 八、里程碑

- **M5-1 数据层（路线 B）**：`TaskStackSource`（Shizuku 绑定 + `getTasks()` 代理调用 + 授权检测），
  `RecentAppsProvider` 对外统一出口，Shizuku 不可用时降级 UsageStats / UsageStore；先不做 UI，用日志验证顺序正确。
- **M5-2 Dock UI**：显示、点击启动、`ON_RESUME` 刷新、空态隐藏。
- **M5-3 打磨**：玻璃底可读性、图标包适配、编辑面板开关与授权入口。

## 九、风险

1. **Shizuku 本身是外部依赖**：需要用户安装 Shizuku 并启动服务（重启手机后要重新拉起），
   还要在 Shizuku 里授权本应用；未满足时 Dock 降级成「最近使用」近似。
   依赖 `dev.rikka.shizuku:api` / `:provider` 需要联网拉取（当前校园网可用）。
2. **系统应用也会出现**：谁在运行就显示谁，相机、设置、文件管理该出现就出现（用户已确认）。
   只有「没有桌面图标、无法从桌面启动」的进程才会被丢弃。
3. **观感**：Dock 是常驻元素，和「界面会消失」的核心理念相冲突。用户已明确接受这个代价，但需要做得很轻
   （无底或极淡底、无标签、不闪烁）。
4. 某些应用点击后可能新建任务而不是切回原任务 —— 用现有 `RESET_TASK_IF_NEEDED` 已尽可能贴合系统行为，
   极端情况可接受（等于重新打开）。
5. **长按上滑杀进程的副作用**：`am force-stop` 会连带清掉后台任务/音频/下载等，
   用户在其它应用里正在进行的后台工作会中断；只能靠操作心智（“上滑=结束”）来约束，不做二次确认。
   另外若某包被杀后又出现在任务栈（被系统拉起），tombstone 仍会把它压住，直到用户主动启动。

## 十、已确认的决策

1. **系统应用不过滤**：只按「有没有 launcher activity」筛选，谁在运行谁就在 Dock 上。
2. **用极淡圆角玻璃底**（黑色 18% + 圆角 32dp），不做无底纯图标。
3. **数量可配置**：3–6 个，默认 5。
4. **数据来源走路线 B：Shizuku 真实任务栈**（`ActivityManager.getTasks()`），
   Shizuku 不可用时降级到「最近使用」近似（路线 A），保证 Dock 不会变成空白。
5. **长按图标上滑 = 从 Dock 删除 + 杀掉该应用进程**（Shizuku 执行 `force-stop`，无 Shizuku 时只删除）。
