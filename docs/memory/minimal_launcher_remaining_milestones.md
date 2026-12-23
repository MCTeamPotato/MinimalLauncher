---
name: "minimal-launcher-remaining-milestones"
description: "MinimalLauncher 剩余里程碑（索引条/固定已完成）"
type: project
created: 1798031813547
updated: 1798033667585
---

## MinimalLauncher 剩余里程碑（2026-12-23 更新）

已完成：字母索引条（A–Z 拖动定位）、最近使用（按启动时间排序、不超过 5 个）、已固定（长按应用行切换、FlowRow 显示）、使用频次持久化（SharedPreferences + org.json，见 minimal-launcher-letter-index-and-pin）。

进行中/下一步（优先级降序）：
1. **A–Z 列表底部留约 1/4 屏透明空白余量**（用户刚提，未做）。
2. 开始菜单浅色壁纸下的对比度优化、列表逐个入场动画。
3. 手动选图兜底（读得到壁纸像素后可复活预模糊 + 亮度自适应）。
4. M4：文字浅色/深色开关、图标包、双击息屏、编辑面板。
5. 可选：最近使用支持「长按移除某条记录」。

注意：每次改完 UI 都要同步更新 `docs/极简桌面设计方案.md`（见 deliverable-doc-location）。
