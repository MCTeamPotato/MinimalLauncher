---
name: "powershell-source-encoding-pitfall"
description: "PowerShell 读写源文件必须显式 UTF8，否则中文字面量乱码"
type: feedback
created: 1798030599259
updated: 1798030599259
---

## PowerShell 改源码必须显式指定编码

在本机（PowerShell 5.1，系统代码页 GBK）用脚本批量改源文件时会静默破坏中文字面量，表现为 App 里出现 `鎼滅储搴旂敤` 这类乱码（UTF-8 字节被按 GBK 解码后又被写成 UTF-8）。

踩坑组合（都错）：
```powershell
$lines = Get-Content -LiteralPath $p | Where-Object {...} | Set-Content -LiteralPath $p -Value $lines -Encoding UTF8
```
`Get-Content` 无 `-Encoding` 时按 ANSI/GBK 读，`Set-Content -Encoding UTF8` 再写回 → 中文全毁。

规则：
- 脚本里读写源码一律 `Get-Content <path> -Encoding UTF8` / `Set-Content <path> -Encoding UTF8`（或 `-Value <string[]> -Encoding utf8NoBOM`）。
- **首选**：改代码用 edit 工具做精确字符串替换；只在确实需要批量删行/改多行时才用 PowerShell，且必须带 `-Encoding UTF8`。
- 症状自查：App 里的中文显示成生僻字组合而非方块时，先怀疑是构建前的文件编码被破坏，而不是字体/资源问题。
- 改完最好核对一次：`Get-Content <path> -Encoding UTF8 | Select-String "中文关键词"` 确认原文完好。
