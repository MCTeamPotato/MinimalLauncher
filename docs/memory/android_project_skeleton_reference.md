---
name: "android-project-skeleton-reference"
description: "本机 Android 骨架、AGP9 Kotlin/Compose 配置、离线 JUnit5 纯逻辑测试方案"
type: reference
created: 1798012408559
updated: 1798021708531
---

## 本机可复用的 Android 工程骨架

`D:\ModDev\UniformReader` 是本机**已成功构建**的 Android 工程（纯 Java、无 AndroidX），可作为新工程配置参考：

- 根 `build.gradle`：`id 'com.android.application' version '9.5.3' apply false`（Groovy DSL）
- `settings.gradle`：`pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }` + `dependencyResolutionManagement { repositories { google(); mavenCentral() } }`（无 `FAIL_ON_PROJECT_REPOS`）
- `gradle.properties`：`org.gradle.jvmargs=-Xmx3072m -Dfile.encoding=UTF-8`、`org.gradle.parallel=true`
- `local.properties`：`sdk.dir=D\:\\AndroidSDK`（SDK 在 `D:\AndroidSDK`，本机无 ANDROID_HOME）
- `gradle/wrapper/gradle-wrapper.properties`：`distributionUrl` 指向 gradle-9.8.2-bin（本地已缓存）
- `app/build.gradle`：`compileSdk 35`，`buildToolsVersion '36.0.0'`，`compileOptions` Java 17

已验证组合：**AGP 9.5.3 + Gradle 9.8.2 + JDK 25(JBR) + compileSdk 35 + build-tools 36.0.0**。已装平台只有 android-35 和 android-37.0，**没有 android-36**，compileSdk 用 35。

## AGP 9.x + Kotlin + Compose 的正确配置（2026-12 实测通过）

`D:\ModDev\MinimalLauncher` 已构建成功（Kotlin 2.2.10 + Compose）：

- **绝对不要** apply `org.jetbrains.kotlin.android`：AGP 9 内建 Kotlin 已注册 `kotlin` 扩展，再 apply 报
  `Cannot add extension with name 'kotlin', as there is an extension already registered with that name`。
- 只留 compose 编译器插件：根 `build.gradle` 写 `id 'org.jetbrains.kotlin.plugin.compose' version '2.2.10' apply false`，app 里 apply（无版本）。
  缺它会报 `Starting in Kotlin 2.0, the Compose Compiler Gradle plugin is required when compose is enabled`。
- `gradle.properties` 需 `android.useAndroidX=true`；`android { buildFeatures { compose true } }`。
- `kotlin { compilerOptions { jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_17) } }` 在 AGP 9 下可用；源码放 `app/src/main/kotlin/`。
- 依赖钉死版本（不用 BOM 便于排查）：activity-compose 1.10.1、ui/foundation/ui-tooling-preview 1.7.8、material3 1.3.1。
- 构建：项目根 `.\gradlew.bat :app:assembleDebug --offline`，产物 `app/build/outputs/apk/debug/app-debug.apk`（约 23MB）。
- **离线构建可行**：依赖齐全后加 `--offline` 正常通过。

## 纯逻辑单元测试（离线可跑，JUnit5）

本机没有 junit4 / kotlin-test / Robolectric / 官方 `org.jetbrains.kotlin.jvm` 插件 marker，但有**JUnit5（jupiter 5.10.3 + platform-launcher 1.10.3）和 kotlin-compiler-embeddable 2.2.10** 缓存。做法（MinimalLauncher 的 `:core` 模块已验证）：

- 建纯 JVM 模块 `core/`，用 buildscript classpath 方式绕开缺失的插件 marker：
  ```groovy
  buildscript {
      repositories { mavenCentral() }
      configurations.all { resolutionStrategy.force 'com.google.errorprone:error_prone_annotations:2.28.0' }
      dependencies { classpath 'org.jetbrains.kotlin:kotlin-gradle-plugin:2.2.10' }
  }
  apply plugin: 'java-library'
  apply plugin: 'org.jetbrains.kotlin.jvm'
  ```
  `force error_prone_annotations` 是必须的：KGP 2.2.10 要 2.27.0，本机只缓存了 2.28.0/2.36.0 等，不加会 offline 失败。
- `dependencies { testImplementation 'org.junit.jupiter:junit-jupiter:5.10.3'; testRuntimeOnly 'org.junit.platform:junit-platform-launcher:1.10.3' }` + `tasks.named('test') { useJUnitPlatform() }`。
- Android app 模块 `implementation project(':core')`；把可测的纯逻辑（过滤、分组、Dock 选取）放 core，Android 类型用接口隔离（`AppLike`）。
- Android 侧单测（JUnit4/Robolectric）离线不可用，UI 布局只能真机验证。

## 解包工具链备忘

Windows PowerShell 上 `[System.IO.Compression.ZipFile]::ExtractToDirectory($src,$dst,$true)` 会因重载歧义报 entryNameEncoding 错误，去掉第三个参数即可。模板/AGP 解包产物在 `D:\Sources\AndroidStudioWizardTemplates`。
