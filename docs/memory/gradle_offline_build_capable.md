---
name: "gradle-offline-build-capable"
description: "本机 Gradle 缓存完整，首次构建后可离线 assembleDebug"
type: project
created: 1798021425596
updated: 1798021425596
---

## 本机 Gradle 离线构建能力（2026-12 实测）

- `D:\ModDev\MinimalLauncher` 首次成功 `assembleDebug` 后，依赖已全部落入 `GRADLE_USER_HOME=D:\.gradle` 缓存（gradle-9.8.2-bin、AGP 9.5.3、kotlin 2.2.10、compose 全套）。
- 结论：**之后可断网/无代理直接构建**（用户会主动开关代理，出门/切校园网时关代理）。改动代码后 `.\gradlew.bat :app:assembleDebug` 不需要联网；只有新增依赖、换版本、换 AGP/Gradle 时才需要外网。
- 判断依据：本机到 dl.google.com / repo.maven.apache.org / services.gradle.org / plugins.gradle.org 的 443 直连本来也通（无代理亦可），失败通常发生在下载大依赖时。
