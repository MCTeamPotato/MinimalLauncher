---
name: "kotlin-android-toolchain-locations"
description: "本机 Kotlin/Android 工具链具体路径与\"无需另装\"结论"
type: reference
created: 1798031139305
updated: 1798031139305
---

## 本机 Kotlin/Android 工具链实际位置（2026-12 实测）

用户没有 Android 开发经验，曾问"需要先准备什么"、"先装 Kotlin 相关应用"。结论：**不必单独安装 Kotlin**，环境已随 Android Studio 内置齐备。

- Android Studio 安装目录 `D:\AndroidStudio`（build.txt = AI-262.10968.63.2622.16840690，即 2026.2；启动器 `bin\studio64.exe`）。该目录是安装目录，不要往里写项目。
- Kotlin 编译器（随 Studio 插件内置）：`D:\AndroidStudio\plugins\Kotlin\kotlinc\bin\kotlinc.bat`（另有 kotlin.bat、kapt、kotlinc-js/wasm）。
- JDK：Studio 自带 JBR `D:\AndroidStudio\jbr\bin\java.exe` = openjdk 25.0.4。做 Android 时用它，不要改用 `D:\GraalVM17/24/25`。
- Android SDK：`D:\AndroidSDK`，`platform-tools\adb.exe` 与 `emulator\emulator.exe` 均在；平台只有 android-35、android-37.0（无 android-36）；build-tools 34.0.0、36.0.0；system-image `android-37.0\google_apis_playstore\x86_64`。
- 已有 AVD：`Medium_Phone`（`%USERPROFILE%\.android\avd`，对应 API 37.0），可直接起模拟器验证，无需先有真机。
- Gradle 发行版已缓存：`D:\.gradle\wrapper\dists\gradle-9.8.2-bin\<hash>\gradle-9.8.2\bin\gradle.bat`；`gradle` 不在 PATH，也无需在 PATH（走工程 gradlew.bat）。
- `ANDROID_HOME` / `ANDROID_SDK_ROOT` 均未设置——靠工程 `local.properties` 的 `sdk.dir=D\:\\AndroidSDK` 即可，不必去改系统环境变量。
- `java`、`adb`、`gradle` 都不在 PATH（直接敲命令会失败），要用绝对路径。

## 校园网可达性实测

校园网、不开系统代理时，以下主机 443 端口实测**全部可通**，无需代理或镜像：dl.google.com、repo.maven.apache.org、services.gradle.org、plugins.gradle.org、maven.aliyun.com、mirrors.cloud.tencent.com。即首次构建联网拉依赖没问题；缓存齐后可 `--offline`。
