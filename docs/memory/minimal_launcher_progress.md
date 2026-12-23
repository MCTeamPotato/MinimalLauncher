---
name: "minimal-launcher-progress"
description: "MinimalLauncher 进度（M1/M2 完成，M3/M4 部分）：底部硬裁切线、多任务键收回菜单已做"
type: project
created: 1798032436063
updated: 1798035534878
---

## MinimalLauncher 开发进度（截至 2026-12-23）

首页形态：**纯壁纸 + 半屏隐形热区**，无 Dock、无时钟、无日期（看时间靠状态栏）。
隐藏入口：82% 宽 × 50% 屏高，`clickable(indication=null)`，bottom = navigationBarsPadding + 24dp。

开始菜单（`ui/StartSheet.kt`）当前构成：
- 预模糊 backdrop（`util/BlurredWallpaper.kt`，480px + 3 轮 box blur）+ 黑 35% 遮罩，无图时退化为黑 55%。
- `AnimatedVisibility` 展开/收回：进 fadeIn(320)+scaleIn(0.94, spring 0.85/380)，出 fadeOut(240)+scaleOut(0.98, tween 240)。
- 搜索框（不自动聚焦）→ 空查询时顶部「已固定」FlowRow(5 列，图标+名) 在上 +「最近使用」横排图标在下；
  下方 A–Z LazyColumn（长按行 = 固定/取消固定，Toast 提示）；右侧字母索引条按下/拖动定位；
  列表末尾 `item("bottom-space")` 留 25% 屏高透明空白。
- **底部硬裁切线**：菜单 Column 加 `navigationBarsPadding()` + 额外 12dp 底部 padding，列表在导航条（三 口 <）上沿截止裁剪，导航条区域不渲染任何内容，须上滑才看到下面项；索引条底部 padding 同步 12dp。
- 退出触发：返回键 `BackHandler`；**多任务键（口）** 靠 `HomeScreen` 的 `LifecycleEventObserver` 监听 `ON_PAUSE` → `sheetOpen = false`（同时覆盖 Home 键/切应用），回来即纯净桌面。
- 拼音搜索：`data/PinyinIndex.kt`（icu Transliterator），`AppQuery.filter` 匹配 名称/包名/全拼/首字母。
- 频次与固定持久化：`data/UsageStore.kt`（SharedPreferences + JSON），启动前 record。

状态栏图标强制深色（onCreate/onResume/onWindowFocusChanged 反复下发），否则 HyperOS 给白色图标看不见。

已知限制：HyperOS 4 读不到壁纸位图 → 预模糊与亮度自适应本机看不到。

**里程碑状态**：M1 完成、M2 完成（浮层/预模糊/动画/A–Z/拼音/字母索引）、M3 部分（状态栏深色已做，对比度与入场动画待做）、M4 部分（已固定+最近使用完成；编辑面板/备份/深色模式待做）。

测试/构建：`:core` 现 **24** 个 JUnit5 用例全通过；`.\gradlew.bat :core:test --offline --rerun-tasks`、
`.\gradlew.bat :app:assembleDebug --offline`，装包用 adb install -r，截图验证走 adb screencap+pull。
