---
name: "startsheet-bottom-hard-cutoff"
description: "开始菜单列表底部硬裁切线：导航条上方不渲染内容"
type: project
created: 1798035115550
updated: 1798035115550
---

## 开始菜单底部硬裁切线（用户 2026-12-23 要求并验收）

用户原话意图："给这个列表在屏幕上加个底线，底线下不会渲染图标或者文字，必须滑到下面才会"——即屏幕底部居中系统导航条（三 口 <）区域必须留空，列表内容不能在导航条上方溢出。

### 实现（`ui/StartSheet.kt`）
- 菜单根 `Column`：`Modifier.fillMaxSize().statusBarsPadding().navigationBarsPadding().padding(bottom = 12.dp)`。
- 效果：整块列表区域在导航条上沿截止并被 LazyColumn 裁剪 —— 底线以下不画任何图标/文字，被截断的项必须上滑才进视野。
- 右侧字母索引条（`AlphabetIndex`）底部 padding 由 40dp 改为 12dp，与新底线对齐。
- 原「列表末尾 25% 屏高空白 item」保留不变（两者互补：一个是硬裁切，一个是滚到底的余量）。
- 实机已验证成功，设计文档第七节第 11 条 + 结构图已同步。

### 注意
- 这是硬裁剪（限制列表可绘区域），**不是** `contentPadding`——后者只影响滚动末端，滚动中途内容仍会画到导航条上。
