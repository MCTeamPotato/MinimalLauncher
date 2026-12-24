# Minimal Launcher（极简桌面）

一个把「桌面 = 壁纸本身」贯彻到底的 Android 桌面替代应用。桌面上**不放任何常驻图标、Dock 或小组件**，所有应用入口收进一个点按即浮现、离开即消失的开始菜单（Start Sheet）。

设计原型参考 Windows 11 开始菜单：纯壁纸 + 隐形热区 + 按需浮出的应用列表。

---

## 特性

- **纯壁纸桌面**：无图标、无时钟/日期，主体画面不被遮挡（唯一常驻元素是底部的最近应用 Dock，可在设置中关闭）。
- **自持壁纸**：从相册（Photo Picker，免存储权限）选图，应用内自己绘制，不依赖系统壁纸；支持非破坏式裁剪（拖动平移、双指缩放 1–4x，随时可重调）。
- **壁纸调节**：模糊强度四档（无/低/中/高）、开始菜单遮罩手动覆盖（0–90%）或自动按亮度计算、可选同步回系统壁纸。
- **隐形热区**：屏幕中下部 82% 宽 × 50% 高完全透明区域（无背景、无水波纹），点按弹出开始菜单。
- **玻璃质感开始菜单**：壁纸预模糊位图 + 黑色遮罩，背景跟随壁纸裁剪参数；无自持壁纸时退化为纯黑半透明遮罩。
- **搜索优先 + 拼音匹配**：支持按应用名、包名、全拼、首字母过滤（如 微信 → `wx` / `weixin`）。
- **A–Z 分组列表**：按中文排序规则分组，右侧字母索引条可点按/拖动快速定位；搜索框右侧圆形按钮一键回到顶部。
- **已固定 + 最近使用**：列表行**长按松手**打开系统「应用信息」页，**长按后往下拖到落点区**固定；已固定块长按取消固定；使用频次与固定列表持久化。
- **最近应用 Dock**：底部一行显示「从本桌面打开且未手动关闭」的应用（零权限，自维护开启列表，重启手机自动清空），点击切回；上滑移除；数量 3–6 可配置，可整体关闭。
- **细节交互**：打开菜单不自动聚焦搜索框；返回键、多任务键、Home 键、左缘向右滑动均可收回菜单；列表底部留出空白余量并在导航条上沿硬裁切。

## 技术栈

| 项 | 版本 / 说明 |
|---|---|
| 语言 | Kotlin |
| 构建 | AGP 9.5.3 / Gradle 9.8.2 / JDK 17（编译目标） |
| 最低系统 | Android 12（minSdk 31），compileSdk 35 |
| UI | Jetpack Compose（版本钉死，不用 BOM） |
| 模块 | `:app`（Android 应用）+ `:core`（纯 JVM 逻辑，JUnit 5） |

## 项目结构

```
MinimalLauncher/
├── app/
│   └── src/main/
│       ├── AndroidManifest.xml          # HOME / LAUNCHER intent-filter、QUERY_ALL_PACKAGES、SET_WALLPAPER
│       ├── kotlin/me/kall/minimal/
│       │   ├── MainActivity.kt          # 入口、edge-to-edge、强制深色状态栏图标
│       │   ├── data/                    # AppEntry、LauncherApps、PinyinIndex、UsageStore、OpenAppsStore、WallpaperStore、WallpaperMeta、IconPackStore、BackupStore、DockPrefs、RecentAppsProvider
│       │   └── util/                    # WallpaperLoader（亮度采样）、BlurredWallpaper（预模糊派生图）
│       └── res/
├── core/
│   └── src/
│       ├── main/kotlin/me/kall/minimal/core/
│       │   ├── AppQuery.kt              # 排序/分组/拼音过滤/最近使用/固定
│       │   ├── RecentTasks.kt           # dumpsys 最近任务解析 + Dock 取前 N（tombstone 过滤）
│       │   ├── WallpaperMath.kt         # 降采样倍数、遮罩透明度、文字亮度判定
│       │   └── WallpaperCrop.kt         # 裁剪归一化与铺满约束
├── docs/
│   ├── 极简桌面设计方案.md               # 完整设计与技术方案
│   ├── 最近应用Dock设计方案.md            # Dock 策划与决策记录
│   └── 开始菜单交互改版方案.md            # A–Z 长按=详情 / 拖拽固定（待实现）
└── gradle.properties
```

## 构建

```bash
# 单元测试（:core，纯 JVM）
./gradlew.bat :core:test --offline --rerun-tasks

# 构建 Debug APK
./gradlew.bat :app:assembleDebug --offline
```

产物路径：`app/build/outputs/apk/debug/app-debug.apk`。

## 安装与设为默认桌面

```bash
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

在支持的系统上可通过「设置 → 应用 → 默认应用 → 桌面」选择本应用；HyperOS 等系统会拦截第三方桌面出现在该列表，可用 adb 绕过：

```bash
# 设为默认桌面
adb shell cmd package set-home-activity me.kall.minimal/.MainActivity

# 恢复系统桌面（小米示例）
adb shell cmd package set-home-activity com.miui.home/.launcher.Launcher
```

## 使用方式

1. 在桌面壁纸任意中下部区域**点按**（不是上滑），开始菜单淡入上浮。
2. 点顶部搜索框输入名称 / 拼音 / 首字母，列表实时过滤；搜索框右侧「↑」按钮回到列表顶部。
3. 空输入时显示「已固定」与「最近使用」；列表右侧字母条可快速跳转。
4. 长按应用行松手打开「应用信息」页；长按后往下拖到屏幕底部的「拖到这里固定」区域即可固定；已固定块长按取消固定。
5. 按返回键、多任务键、Home 键，或在左缘向右滑动收回菜单，回到纯净壁纸。
6. 长按壁纸空白打开编辑面板：选图、调整裁剪、模糊强度、开始菜单遮罩、同步系统壁纸。
8. Dock 点击图标切回应用；上滑把它从 Dock 移除。

## 已知限制

- **系统壁纸**：不支持从系统壁纸导入（HyperOS 4.0 会拦截 `WallpaperManager` 读取），壁纸一律在应用内从相册选择；未选图时透出系统壁纸兜底，开始菜单降级为半透明遮罩。
- **状态栏图标**：作为桌面时系统可能强制下发白色图标，浅色壁纸下不可见，应用会在前台反复下发深色图标（对深色壁纸不友好，后续计划提供手动开关）。
- **背景管控**：桌面类应用易被省电策略回收，建议加入自启动白名单并设为「无限制耗电」。
- **系统升级**：HyperOS 大版本升级可能重置默认桌面。
- **图标包**：只支持 appfilter 标准图标包（Nova / Lawnchair 系），HyperOS 主题商店图标包不适用；配置备份不含壁纸图片。
- **最近应用 Dock**：只能看到「从本桌面打开的应用」——应用自己按返回键退出、或被系统回收时我们无法感知，会留在 Dock 上（点了是冷启动）；重启手机后列表自动清空。

- **开始菜单长按**：长按应用行松手会打开系统「应用信息」页（需要系统有这个页面）；固定操作是「长按后往下拖」，单纯长按不会再固定。

## 路线图

- [x] M1 骨架：默认桌面、壁纸层、应用列表读取与启动
- [x] M2 开始菜单：浮层、预模糊、动画、A–Z 列表、拼音搜索、字母索引
- [x] M3 打磨：遮罩亮度自适应、状态栏图标下发、回到顶部按钮
- [x] M3.5 自持壁纸：仓库、相册选图、裁剪、模糊、遮罩调节、同步系统壁纸
- [x] M4 边角：图标包（appfilter）、配置备份 JSON
- [x] M5 Dock：底部最近应用 Dock（自维护开启列表、重启清空、数量 3–6、上滑移除）




