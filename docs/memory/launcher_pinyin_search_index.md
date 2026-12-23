---
name: "launcher-pinyin-search-index"
description: "拼音搜索索引：icu Transliterator + AppLike 拼音字段"
type: project
created: 1798032455764
updated: 1798032455764
---

## 拼音搜索实现（已落地，与"拼音分组"是两套机制）

分组（`initialOf`）用 Collator 边界锚点；**搜索**另走一套索引，两者都要保留。

### core 侧（可单测，不依赖 Android）

`AppLike` 新增两个带默认空串的属性，`AppQuery.filter` 依次匹配：
名称 contains（忽略大小写）→ 包名 contains → `pinyinFull` contains → `pinyinInitials` contains。
查询串先 `lowercase(Locale.ROOT)` 并**去掉空格**，所以 `" W X "`、`"Wei Xin"` 都能命中。
索引为空（无拼音）时自动跳过，不影响按名称搜索。

### app 侧生成索引

`data/PinyinIndex.kt`：`android.icu.text.Transliterator.getInstance("Han-Latin; Latin-ASCII; Any-Lower")`
（API 24+ 自带，无第三方库）；结果按空格切音节 → `full` 去掉所有非字母数字拼接（微信→`weixin`），
`initials` 取每音节首字符（微信→`wx`，爱奇艺→`aqy`）。异常/不可用一律返回 `PinyinText.EMPTY`。
`LauncherApps.load()` 建 `AppEntry` 时同步写入。

### 测试

`AppQueryTest` 新增 4 例：首字母命中、全拼命中（wei/qiyi）、空格与大小写容错、无拼音应用仍可按名匹配。

### 已知限制

本机 HyperOS 上桌面读不到壁纸（见 hyperos-wallpaper-readblock），与此无关但同期实现；
拼音转换效果只能在真机确认（plain JVM 无 android.icu）。
