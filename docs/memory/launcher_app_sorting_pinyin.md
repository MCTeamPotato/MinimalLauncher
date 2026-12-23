---
name: "launcher-app-sorting-pinyin"
description: "A–Z 分组按拼音首字母（已用 Collator 边界锚点实现）"
type: project
created: 1798029944458
updated: 1798030229670
---

## 应用列表排序规则（用户明确要求，已实现）

MinimalLauncher 开始菜单的 A–Z 分组**必须按拼音首字母**，不能用汉字本身当分组字母：
「闲鱼」→ X、「顺丰」→ S、「微信」→ W、英文名取首字母大写（Authy → A）、空名 → `#`。

### 实现方式（`core/.../AppQuery.kt`，无需第三方拼音库）

本机离线、无 pinyin 库可用，改用 `java.text.Collator.getInstance(Locale.CHINA)`（strength = PRIMARY）做两件事：

1. `initialOf(label)`：中文首字与「字母边界锚点」逐个比较，取最后一个 `compare(first, anchor) >= 0` 的字母。
   锚点表（每个字母一个该韵母起始汉字）：A 阿 / B 八 / C 擦 / D 搭 / E 蛾 / F 发 / G 噶 / H 哈 / J 击 / K 喀 / L 拉 / M 妈 / N 拿 / O 哦 / P 啪 / Q 期 / R 然 / S 撒 / T 塌 / W 挖 / X 昔 / Y 压 / Z 匝。
   ASCII 直接取首字母大写。锚点按拼音升序，命中即 break。
2. `compareLabels(a, b)`：拼音序比较，供排序用。

### 关键坑：排序必须先按「字母」再按拼音

只用 Collator 排序会出现 **Latin 全部排在汉字之前**（Authy, bilibili, Chrome, 爱奇艺…），
于是 `Authy`(A) 和 `爱奇艺`(A) 被分到两处，A 组出现**两个重复 header**。

正确做法（已改为这样）：
`sortByLabel` = 先比 `initial`（字符串自然序），相等再用 `collator.compare(label, label)`。

`LauncherApps.load()` 也用 `AppQuery.sortByLabel`，不要在 app 侧另写 `CASE_INSENSITIVE_ORDER`。

### 测试

`core/src/test/.../AppQueryTest.kt` 覆盖：中文首字→拼音字母、Latin 与中文混排后的 header 唯一且连续、
同字母合并、过滤、Dock 选取。用 `.\gradlew.bat :core:test --offline --rerun-tasks` 跑（`--rerun-tasks` 否则可能 UP-TO-DATE 看不到结果）。
