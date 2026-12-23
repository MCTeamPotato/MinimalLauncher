---
name: "startsheet-no-autofocus-search"
description: "开始菜单不自动聚焦搜索框/不弹输入法"
type: project
created: 1798031732714
updated: 1798031732714
---

## 开始菜单（StartSheet）搜索框交互约定

用户需求（2026-12-23 提出并已实现）：点击桌面隐形热区打开开始菜单时，**既不 focus 搜索框，也不唤出输入法**；必须用户再点一次顶部的搜索框，才聚焦并弹出输入法。

### 实现

- `ui/StartSheet.kt` 的 `SearchBar` 中移除 `FocusRequester` / `focusRequester` / `LaunchedEffect { requestFocus() }`；`TextField` 保持默认行为（点击才聚焦）。
- 顺带清理不再使用的 import：`androidx.compose.ui.focus.FocusRequester`、`focusRequester`、`androidx.compose.runtime.LaunchedEffect`。

### 备查

- 该行为是用户明确要的，不要"优化"成打开即聚焦；`StartSheet` 是纯 Compose 覆盖层（非 Dialog），无窗口级抢焦点问题。
