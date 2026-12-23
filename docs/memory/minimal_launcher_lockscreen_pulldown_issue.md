---
name: "minimal-launcher-lockscreen-pulldown-issue"
description: "已解决：锁屏下拉控制中心失效根因是 HyperOS 系统设置 expandable_under_lock_screen=0，与桌面无关"
type: project
created: 1798034231918
updated: 1798034554266
---

## 已解决（2026-12-23）：锁屏顶部下滑唤不出控制中心

结论：**不是 MinimalLauncher 引起的**，是 HyperOS 系统设置项 `expandable_under_lock_screen`（锁屏时是否允许展开通知/控制中心）被关闭（值 `0`）。

### 定位过程
1. adb 注入锁屏+下滑，复现（真实锁屏截图，`isKeyguardShowing=true`、焦点窗口 `NotificationShade`）。
2. `adb shell cmd statusbar expand-settings` → 锁屏态下控制中心**能**正常展开 ⇒ 面板本身没被阻塞，只是手势被设置拦住。
3. 对照组：`cmd package set-home-activity com.miui.home/.launcher.Launcher` 后同样下滑**依然无反应** ⇒ 排除第三方桌面因素。
4. `adb shell settings list system | findstr shade` 发现 `expandable_under_lock_screen=0`（同目录还有 `lock_screen_show_notifications=0`、`lockscreen_show_controls=0`）。
5. `adb shell settings put system expandable_under_lock_screen 1` → 重新休眠唤醒后同一下滑**成功唤出控制中心**（desktop 仍是 me.kall.minimal）。

### 修复/设置路径
- adb：`adb shell settings put system expandable_under_lock_screen 1`
- 手机 UI：设置 → 通知与控制中心 / 锁屏相关项里的「锁屏时下拉控制中心」开关。

### 重要经验
- **adb 注入的滑动在锁屏上是有效的**（本次可稳定复现/验证），不必怀疑输入注入被 SystemUI 丢弃；结论要靠对照组而不是猜。
- 关键排查组合：`cmd statusbar expand-settings`（绕过手势测面板）+ 切系统桌面做对照 + `settings list system` grep shade/lock。
- 锁屏验证手法：`input keyevent KEYCODE_SLEEP` → 2s → `KEYCODE_WAKEUP` → 3s → `input swipe 630 8 630 1200 800` → screencap。
- 操作锁屏前先确认手机没在被使用（用户会打断注入事件）。
