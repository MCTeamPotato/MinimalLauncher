# Project Memory Index

This file serves as an index to all project memories.
Memories are automatically loaded when relevant to the current context.

## Memory Types

- **user**: User preferences, role, and working style
- **feedback**: Behavioral guidance (do's and don'ts)
- **project**: Project context, goals, and technical decisions
- **reference**: External resources and documentation

## Memories

- [minimal-launcher-progress](minimal_launcher_progress.md) MinimalLauncher 进度（M1/M2 完成，M3/M4 部分）：底部硬裁切线、多任务键收回菜单已做
- [startsheet-bottom-hard-cutoff](startsheet_bottom_hard_cutoff.md) 开始菜单列表底部硬裁切线：导航条上方不渲染内容
- [minimal-launcher-lockscreen-pulldown-issue](minimal_launcher_lockscreen_pulldown_issue.md) 已解决：锁屏下拉控制中心失效根因是 HyperOS 系统设置 expandable_under_lock_screen=0，与桌面无关
- [launcher-lockscreen-shade-blocked](launcher_lockscreen_shade_blocked.md) 锁屏无法下拉控制中心的问题与复现方法
- [launcher-index-bar-and-pinned](launcher_index_bar_and_pinned.md) 字母索引条与已固定/最近使用（已固定在上）实现要点
- [minimal-launcher-letter-index-and-pin](minimal_launcher_letter_index_and_pin.md) MinimalLauncher 字母索引条+已固定/最近使用规格（已固定在上）
- [minimal-launcher-remaining-milestones](minimal_launcher_remaining_milestones.md) MinimalLauncher 剩余里程碑（索引条/固定已完成）
- [minimal-launcher-clock-matches-lockscreen](minimal_launcher_clock_matches_lockscreen.md) 时钟已按用户要求整体删除，锁屏样式规格留档
- [hyperos-wallpaper-readblock](hyperos_wallpaper_readblock.md) HyperOS 拒读壁纸→系统壁纸透出+写死配色（时钟改为实心深色）
- [launcher-pinyin-search-index](launcher_pinyin_search_index.md) 拼音搜索索引：icu Transliterator + AppLike 拼音字段
- [deliverable-doc-location](deliverable_doc_location.md) 文档放工程 docs/ 且须与实现同步更新
- [startsheet-no-autofocus-search](startsheet_no_autofocus_search.md) 开始菜单不自动聚焦搜索框/不弹输入法
- [minimal-launcher-no-dock-invisible-trigger](minimal_launcher_no_dock_invisible_trigger.md) 手机极简桌面：无 Dock、搜索热区扩到半屏、纯壁纸+时钟
- [hyperos4-launcher-white-statusbar-icons](hyperos4_launcher_white_statusbar_icons.md) HyperOS 4 桌面状态栏白图标：原因与强制深色修复
- [kotlin-android-toolchain-locations](kotlin_android_toolchain_locations.md) 本机 Kotlin/Android 工具链具体路径与"无需另装"结论
- [minimal-phone-launcher-design](minimal_phone_launcher_design.md) 极简桌面项目现状：结构、壁纸透出、拼音分组、无 Dock、隐身入口、状态栏问题
- [hyperos4-default-launcher-workaround](hyperos4_default_launcher_workaround.md) HyperOS 4.0 默认桌面白名单拦截与 adb 绕过方法
- [powershell-source-encoding-pitfall](powershell_source_encoding_pitfall.md) PowerShell 读写源文件必须显式 UTF8，否则中文字面量乱码
- [launcher-app-sorting-pinyin](launcher_app_sorting_pinyin.md) A–Z 分组按拼音首字母（已用 Collator 边界锚点实现）
- [adb-screenshot-and-layout-inspection](adb_screenshot_and_layout_inspection.md) adb 截图/布局校验/日志的正确姿势
- [adb-device-verify-workflow](adb_device_verify_workflow.md) 本机 adb 装机与截图验证流程（含 PowerShell 坑）
- [minimal-launcher-test-package-plan](minimal_launcher_test_package_plan.md) test 包已实现：core 模块 + JUnit5，11 用例离线通过
- [android-project-skeleton-reference](android_project_skeleton_reference.md) 本机 Android 骨架、AGP9 Kotlin/Compose 配置、离线 JUnit5 纯逻辑测试方案
- [gradle-offline-build-capable](gradle_offline_build_capable.md) 本机 Gradle 缓存完整，首次构建后可离线 assembleDebug
- [hyperos-launcher-gesture-constraints](hyperos_launcher_gesture_constraints.md) HyperOS 第三方桌面手势限制与底部热区设计约束
- [launcher-no-root-needed](launcher_no_root_needed.md) 自制桌面不需要 Root，K90 已有默认桌面入口
- [me-kall-package-naming](me_kall_package_naming.md) 所有工程包名统一用 me.kall 前缀
- [android-package-namespace-convention](android_package_namespace_convention.md) Android 包名/命名空间统一用 me.kall 前缀
- [network-campus-download-authority](network_campus_download_authority.md) 校园网无代理，获授权自行联网安装
