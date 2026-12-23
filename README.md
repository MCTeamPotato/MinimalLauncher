# Minimal Launcher（极简桌面）

一个把「桌面 = 壁纸本身」贯彻到底的 Android 桌面替代应用。桌面上**不放任何常驻图标、Dock 或小组件**，所有应用入口收进一个点按即浮现、离开即消失的开始菜单（Start Sheet）。

设计原型参考 Windows 11 开始菜单：纯壁纸 + 隐形热区 + 按需浮出的应用列表。

---

## 特性

- **纯壁纸桌面**：无图标、无 Dock、无时钟/日期，主体画面不被遮挡。
- **隐形热区**：屏幕中下部 82% 宽 × 50% 高完全透明区域（无背景、无水波纹），点按弹出开始菜单。
- **玻璃质感开始菜单**：壁纸预模糊位图 + 黑色遮罩；读不到壁纸时退化为纯黑半透明遮罩。
- **搜索优先 + 拼音匹配**：支持按应用名、包名、全拼、首字母过滤（如 微信 → `wx` / `weixin`）。
- **A–Z 分组列表**：按中文排序规则分组，右侧字母索引条可点按/拖动快速定位。
- **已固定 + 最近使用**：长按列表行或已固定块即可切换固定状态，使用频次与固定列表持久化。
- **细节交互**：打开菜单不自动聚焦搜索框；返回键、多任务键、Home 键、点击「取消」均可收回菜单；列表底部留出空白余量并在导航条上沿硬裁切。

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
│       ├── AndroidManifest.xml          # HOME / LAUNCHER intent-filter、QUERY_ALL_PACKAGES
│       ├── kotlin/me/kall/minimal/
│       │   ├── MainActivity.kt          # 入口、edge-to-edge、强制深色状态栏图标
│       │   ├── data/                    # AppEntry、LauncherApps、PinyinIndex、UsageStore
│       │   ├── ui/                      # HomeScreen（壁纸+热区）、StartSheet（开始菜单）、IconPainter
│       │   └── util/                    # WallpaperLoader、BlurredWallpaper
│       └── res/
├── core/
│   └── src/
│       ├── main/kotlin/me/kall/minimal/core/AppQuery.kt   # 排序/分组/拼音过滤/最近使用/固定
│       └── test/kotlin/.../AppQueryTest.kt                # JUnit 5 单测
├── docs/
│   ├── 极简桌面设计方案.md               # 完整设计与技术方案
│   └── memory/                          # 开发过程记录
├── build.gradle / settings.gradle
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
2. 点顶部搜索框输入名称 / 拼音 / 首字母，列表实时过滤。
3. 空输入时显示「已固定」与「最近使用」；列表右侧字母条可快速跳转。
4. 长按应用行可固定 / 取消固定。
5. 按返回键、多任务键、Home 键，或点「取消」收回菜单，回到纯净壁纸。

## 已知限制

- **壁纸位图读取**：HyperOS 4.0 上 `WallpaperManager` 的 `drawable` / `getBitmap` 会被拦截（SecurityException），因此桌面依赖系统壁纸窗口透出，开始菜单预模糊与亮度自适应在该环境下降级为半透明遮罩。
- **状态栏图标**：作为桌面时系统可能强制下发白色图标，浅色壁纸下不可见，应用会在前台反复下发深色图标（对深色壁纸不友好，后续计划提供手动开关）。
- **背景管控**：桌面类应用易被省电策略回收，建议加入自启动白名单并设为「无限制耗电」。
- **系统升级**：HyperOS 大版本升级可能重置默认桌面。

## 路线图

- [x] M1 骨架：默认桌面、壁纸层、应用列表读取与启动
- [x] M2 开始菜单：浮层、预模糊、动画、A–Z 列表、拼音搜索、字母索引
- [ ] M3 打磨：浅色壁纸对比度、列表入场动画、手动选图兜底
- [ ] M4 边角：编辑面板、图标包、双击息屏、文字浅色/深色开关、配置备份

更完整的设计与决策记录见 [`docs/极简桌面设计方案.md`](docs/极简桌面设计方案.md)。
