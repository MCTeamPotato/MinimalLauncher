---
name: "minimal-phone-launcher-design"
description: "极简桌面项目现状：结构、壁纸透出、拼音分组、无 Dock、隐身入口、状态栏问题"
type: project
created: 1798011653909
updated: 1798030991773
---

## 手机极简桌面 / Launcher 项目

用户设备：Redmi K90（HyperOS **4.0 / Android 17**，型号 2510DRK44C / annibale），换鸣人壁纸后觉得桌面图标挡壁纸。

- 参考模型：Windows 桌面——壁纸不放快捷方式，应用都从「开始」菜单打开。
- 目标形态：桌面只留壁纸（+ 时钟），全部应用收进「底部搜索栏展开页」（外观像 HyperOS 全局搜索页）。**点搜索区域展开，不用上滑**（见 hyperos-launcher-gesture-constraints）。
- HyperOS 全局搜索是系统应用不可改，必须自建 launcher（HOME role，不需要 Root）。

### 已交付

- 设计文档：**`D:\ModDev\MinimalLauncher\docs\极简桌面设计方案.md`**。
- 工程：**`D:\ModDev\MinimalLauncher`**（由 `D:\ModDev\UniformReader` 骨架改造，Kotlin + Compose，包名 `me.kall.minimal`）。
- 结构：`app/`（UI）、`core/`（纯逻辑 + JUnit5）、`docs/`、`build/`、`gradle/`。
- 构建：`.\gradlew.bat :app:assembleDebug [--offline]`，产物约 23MB；离线可用。
- 测试：`.\gradlew.bat :core:test --offline` → 14 用例全通过（含拼音分组）。
- **已设为默认桌面**：设置 App 那条路被小米白名单拦死，改用 `adb shell cmd package set-home-activity me.kall.minimal/.MainActivity` 成功（详见 hyperos4-default-launcher-workaround），Home 键直进极简桌面。

### 工程现状（2026-12-23 晚）

- `app/src/main/kotlin/me/kall/minimal/`：`MainActivity`、`data/AppEntry`（实现 core 的 `AppLike`）、`data/LauncherApps`（用 `AppQuery.sortByLabel` 排序）、`util/WallpaperLoader`、`ui/HomeScreen`、`ui/StartSheet`、`ui/IconPainter`、`ui/OutlinedText`。
- 纯逻辑 `core/.../AppQuery.kt`：`filter` / `alphabetRows` / `pickDock` / `initialOf` / `sortByLabel` / `compareLabels`；UI 统一调用，测试测真实代码。
- 配置：AGP 9.5.3 + Kotlin 内建（**不 apply kotlin.android**）+ compose 插件 2.2.10；compileSdk 35 / minSdk 31 / targetSdk 35；`android.useAndroidX=true`；依赖钉版本不用 BOM。
- Manifest：HOME/DEFAULT/LAUNCHER、`QUERY_ALL_PACKAGES`、`SET_WALLPAPER`、singleTask、portrait、stateNotNeeded。
- 主题 `res/values/themes.xml`：parent `android:Theme.Material.Light.NoActionBar`，`windowBackground=transparent`、`windowShowWallpaper=true`、statusBar/navigationBar 透明、`windowLightStatusBar=true`。

### 桌面形态（最新决定）

- **Dock 整体删除**：用户明确不要电话/相机/微信/浏览器四个快捷方式，`HomeScreen` 里 `DOCK_PACKAGES`、`Dock()`、`AppQuery.pickDock` 调用全部移除（`pickDock` 仍留在 core 及测试里，作为备用 API）。桌面 = 壁纸 + 左上时钟。
- **搜索入口完全隐身**：不渲染可见搜索框（无底色/占位文字），只保留底部 0.82 宽 × 52dp 透明点击热区（`Box` + `clickable(interactionSource, indication=null)`），点它唤出开始菜单（A–Z 全应用）。实测有效。
- 时钟块：`HH:mm` 72sp Thin + 日期 `M月d日 EEE`（OutlinedText 描边）。

### 已知问题：状态栏图标"消失"

设为默认桌面后状态栏时间/信号/Wi-Fi 全不见，只余隐私指示胶囊（"2台"）、电池。**原因：图标是白色**，压在浅色壁纸上看不见（不是被隐藏）。主题里已设 `windowLightStatusBar=true`（应走深色图标）但未生效，`enableEdgeToEdge()` 可能被 HyperOS 覆盖为浅色/白色图标。修法方向：`WindowInsetsControllerCompat.isAppearanceLightStatusBars = true`（按壁纸亮度切换），HyperOS 上还需注意 `DynamicIslandWindow` 的挖孔区域。

### 关键架构修正：壁纸不能再自绘

HyperOS 禁止第三方读壁纸，`getDrawable()` 抛 SecurityException，`getBitmap()` 在 compileSdk 35 编译不过（详见 hyperos-wallpaper-readblock）。改为：

- `windowShowWallpaper=true` + 透明 windowBackground，让系统壁纸透出；Compose 层不画壁纸，拿不到位图时**不要**画不透明背景。
- 代价：无法亮度自适应、无法开场模糊；`StartSheet` 暂用半透明黑蒙层（有壁纸位图时仍走 `Modifier.blur`）。浅色壁纸下白字对比度偏低（用户已注意到，尚未决定是否加深蒙层/加列表深色底）。
- 亮壁纸下白字看不清的解法：`ui/OutlinedText.kt`——同一字符串叠两个 `Text`，底层用 `TextStyle(drawStyle = Stroke(width))` 画深色描边，上层填白色。真机验证有效。

### 曾用 Dock 包名（已弃用，仅备查）

电话 `com.android.contacts`、相机 `com.android.camera`、微信 `com.tencent.mm`、浏览器 `com.android.browser`（未装 Chrome；`com.android.dialer` 不存在）。

### 讨论中：时间/日期/星期是否保留

用户主动质疑"时间、日期、星期存在的必要性"。助手建议：时间保留（高频扫视，且状态栏时间现在因图标白色看不见），日期+星期是低价值冗余可删；备选方案 = 全删只留壁纸。**用户尚未拍板**，下次继续确认后再改 `ClockBlock`。

### 当前待办

1. 修状态栏图标颜色（见上"已知问题"）；顺带决定时钟/日期取舍。
2. 开始菜单观感：浅壁纸下对比度（加深蒙层或列表深色底）、A–Z 字母头样式。
3. M2：预模糊位图、拼音搜索（现在只匹配名称/包名子串）、最近使用/已固定。
4. M3：亮度自适应（需解决读壁纸或用户选图）、图标包、编辑面板。
5. 布局像素级断言做不到（无 Robolectric），用 `uiautomator dump` 读 bounds 校验（见 adb-screenshot-and-layout-inspection）。

### 用户经验水平

- **无任何 Android 开发经验**，需新手节奏：Kotlin → Compose → Activity/权限，跳过 Java+XML。
- 对「Kotlin/Compose 要装什么」无概念，需澄清都是 Gradle 依赖。

### 本机环境

- Studio `D:\AndroidStudio`，JDK 用自带 `jbr` 25，按 Java 17 编译；SDK `D:\AndroidSDK`（platforms 35 与 37.0，无 36；build-tools 34/36）。
- `ANDROID_HOME` 空，adb 用完整路径 `D:\AndroidSDK\platform-tools\adb.exe`；GRADLE_USER_HOME=`D:\.gradle`。

### 装机排障

- HyperOS 必开：开发者选项、USB 调试、USB 安装、USB 调试（安全设置）。
- `adb devices` 为空但 PnP 能看到「REDMI K90」WPD 设备 → 只是 MTP，USB 调试没开/没授权。
- 首次 `adb install` 报 `INSTALL_FAILED_USER_RESTRICTED: Install canceled by user` 是 MIUI「USB 安装」未开/未点允许，开好后**直接重试即可成功**。
