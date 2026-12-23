---
name: "launcher-lockscreen-shade-blocked"
description: "锁屏无法下拉控制中心的问题与复现方法"
type: project
created: 1798034263811
updated: 1798034263811
---

## 未解决：锁屏无法下拉通知/控制中心

用户反馈（2026-12-23）：把 MinimalLauncher 设为默认桌面后，**锁屏界面从顶部下滑不再弹出控制中心/通知面板，必须先解锁**；解锁后（如截图）下拉正常。

### 现状
- 怀疑与本 launcher 有关，但 `MainActivity` 里没有任何锁屏相关设置：无 `setShowWhenLocked`、无 `FLAG_DISMISS_KEYGUARD`，只有 `enableEdgeToEdge(SystemBarStyle.light)` + 反复 `setSystemBarsAppearance(LIGHT_*)`。
- 待验证方向：① 对比恢复系统桌面（`cmd package set-home-activity com.miui.home/.launcher.Launcher`）后锁屏下拉是否恢复；② 检查 theme（`windowShowWallpaper=true`）与全屏手势区是否影响了 SystemUI 的锁屏手势。

### 复现方法（adb）
- 关屏再唤醒：`adb shell input keyevent KEYCODE_SLEEP` → 等 2s → `KEYCODE_WAKEUP`，`dumpsys window | grep isKeyguardShowing` 确认 `mDreamingLockscreen=true`。
- 顶部下滑：`adb shell input swipe 630 60 630 1800 300`，再截图看是否出现 NotificationShade。
- 注意：用户可能同时在操作手机，复现前告知或确认，避免误判；一次 swipe 截图只有 17KB 说明屏幕可能已黑/被干扰。
