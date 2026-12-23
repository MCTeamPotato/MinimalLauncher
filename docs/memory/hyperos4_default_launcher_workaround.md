---
name: "hyperos4-default-launcher-workaround"
description: "HyperOS 4.0 默认桌面白名单拦截与 adb 绕过方法"
type: project
created: 1798030800531
updated: 1798030800531
---

Redmi K90 / HyperOS 4.0 (Android 17) 的「设置→应用→默认应用→桌面」会拦截第三方桌面：弹「无法设置默认桌面…仅支持设置官方认证过的三方应用为默认桌面」，UI 路径不可用。

**Why:** 小米在系统设置 App 里加了白名单校验，只挡 UI 入口，底层 PackageManager 仍接受 set-home-activity。

**How to apply:** 绕过方式（已在本机验证成功，Home 键直接进极简桌面）：
- 设为默认：`adb shell cmd package set-home-activity me.kall.minimal/.MainActivity`
- 恢复系统桌面：`adb shell cmd package set-home-activity com.miui.home/.launcher.Launcher`
- 校验：`adb shell cmd package resolve-activity --brief -a android.intent.action.MAIN -c android.intent.category.HOME`
注意 resolve-activity 必须带 `-a android.intent.action.MAIN`，只给 `-c ...HOME` 会返回 "No activity found"。
