---
name: "minimal-launcher-test-package-plan"
description: "test 包已实现：core 模块 + JUnit5，11 用例离线通过"
type: project
created: 1798021417174
updated: 1798024428544
---

## 极简桌面：test 包（已实现，2026-12 完成）

用户要求为 `D:\ModDev\MinimalLauncher` 写 **test 包**，测「逻辑性」的东西并核对布局预期（底栏 ≤4 图标、Dock 偏好顺序、搜索过滤、A–Z 分组等）。用户容忍度：离线实在测不了就先放弃，不要为凑测试阻塞。

**实际落地（已验证 11 tests PASSED，全程 `--offline`）**：

- 新建纯 JVM 模块 `:core`（`core/build.gradle`），`settings.gradle` 加 `include ':core'`。
- 可测逻辑集中在 `core/src/main/kotlin/me/kall/minimal/core/AppQuery.kt`：接口 `AppLike`（label/packageName/initial 默认实现）、`sealed interface AppListRow<out T : AppLike>{Header, Item}`、`AppQuery.initialOf/filter/alphabetRows/pickDock`。
- app 侧 `AppEntry` 实现 `AppLike`，`StartSheet`/`HomeScreen` 调用 `AppQuery`，保证测的是真实在跑的逻辑而非复制品。
- 测试：`core/src/test/kotlin/me/kall/minimal/core/AppQueryTest.kt`（JUnit5，FakeApp 假数据）。
- 运行：`.\gradlew.bat :core:test --offline`。
- 布局像素级（时钟位置、胶囊宽度、模糊半径）单测测不了，Robolectric 未缓存，只能真机验证——这点已向用户说明。

具体配置细节（buildscript classpath 绕开缺失插件 marker、force error_prone_annotations 2.28.0）见 memory `android-project-skeleton-reference`。
