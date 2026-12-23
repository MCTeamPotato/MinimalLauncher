---
name: "minimal-launcher-no-dock-invisible-trigger"
description: "手机极简桌面：无 Dock、搜索热区扩到半屏、纯壁纸+时钟"
type: project
created: 1798030470734
updated: 1798031484343
---

## MinimalLauncher 首页形态（用户明确要求）

- 首页只要「壁纸 + 时钟」，**不要底部 Dock / 快捷方式**：用户明确说不想要电话 / 相机 / 微信 / 浏览器这四个快捷方式，已删除 HomeScreen 的 Dock 逻辑与 DOCK_PACKAGES（`core.AppQuery.pickDock` 仍保留但 app 不再调用）。
- 搜索胶囊要**完全隐身**：不渲染搜索框 / 文字 / 背景 / 水波纹（`clickable(interactionSource, indication = null)`），只留可点热区；点即弹出开始菜单（模糊背景 + A–Z 应用列表 + 搜索）。
- **热区尺寸（2026-12-23 用户确认）**：宽度 `fillMaxWidth(0.82f)`（左右边线不变），高度 `fillMaxHeight(0.5f)` 从半屏往上盖到原底部位置（`navigationBarsPadding()` + `padding(bottom = 24.dp)`），即半屏高的隐形热区；实机 tap y=1500 成功唤出。
- 结论：首页可交互元素只有这块半屏隐形热区，视觉上纯壁纸 + 时钟。

## 相关已知问题

- 隐身前曾出现：首页胶囊里的中文 Text 渲染成乱码（如「鐣滅暏鏂扮殑...」），而开始菜单内文字正常。既然胶囊要隐藏，直接移除该 Text 即可规避。
- 移除 Dock 后 HomeScreen 精简为：壁纸 Image（可空）、ClockBlock（左上）、BottomCenter 的半屏隐形点击区、StartSheet 覆盖层。
- 热区不可与顶部时钟区域重叠：时钟在 TopStart（top 96dp），热区顶部到半屏，两者不冲突。
