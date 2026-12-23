---
name: "android-package-namespace-convention"
description: "Android 包名/命名空间统一用 me.kall 前缀"
type: user
created: 1798012881269
updated: 1798012881269
---

## Android 包名约定

用户的 Android / Minecraft 模组命名空间一律是 `me.kall.*`，不要自造 `com.<用户名>.<项目名>` 形式。

- 现有实例：`me.kall.uniformreader`、`me.kall.modernemb`、`me.kall.narutooverlay`、`me.kall.lighto`
- 2026-12 明确纠正：极简桌面（MinimalLauncher）工程的包名要写成 `me.kall` 系列，而不是 AI 建议的 `com.zhouhaojie.minimal`
- 新建 Android 工程时 `namespace` 与 `applicationId` 都用 `me.kall.<项目名>`，Kotlin 源码目录同步为 `app/src/main/kotlin/me/kall/<项目名>/`
