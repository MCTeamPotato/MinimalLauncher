---
name: "hyperos4-launcher-white-statusbar-icons"
description: "HyperOS 4 桌面状态栏白图标：原因与强制深色修复"
type: project
created: 1798030969690
updated: 1798031375991
---

## HyperOS 4.0 默认桌面：状态栏图标变白（已解决）

设为默认桌面后状态栏 时间/信号/5G 图标变白，压在浅色壁纸上看不见 —— 用户自己定位：**就是白色图标撞色了**，不是被隐藏、不是 SystemUI 重启。剩下的"2台"胶囊（深底）和绿色电量百分比（彩色）自然还看得见。

### 修复（已验证，l10/l12 截图）

`MainActivity`：

```kotlin
enableEdgeToEdge(
    statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
    navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
)
applyDarkSystemBarIcons()
// onResume 与 onWindowFocusChanged(hasFocus) 各再下发一次
window.decorView.windowInsetsController?.setSystemBarsAppearance(
    APPEARANCE_LIGHT_STATUS_BARS or APPEARANCE_LIGHT_NAVIGATION_BARS,
    APPEARANCE_LIGHT_STATUS_BARS or APPEARANCE_LIGHT_NAVIGATION_BARS,
)
```

- 只改 `themes.xml` 的 `windowLightStatusBar` 无效；必须在代码里 `setSystemBarsAppearance`，且要**在 onResume / onWindowFocusChanged 重复下发**，否则 HyperOS 会重置回白色。
- 因拿不到壁纸亮度（见 `hyperos-wallpaper-readblock`），深色图标是**写死**的。若用户换深色壁纸，状态栏图标会反过来不可见 —— 需要时加「浅色/深色文字」手动开关。
