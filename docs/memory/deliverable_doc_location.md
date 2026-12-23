---
name: "deliverable-doc-location"
description: "文档放工程 docs/ 且须与实现同步更新"
type: feedback
created: 1798011657272
updated: 1798032144607
---

## 产物文档存放位置与维护

用户的规则演进（以后者为准）：

- **当前规则（2026-12 更正）**：方案/设计类 markdown 放到**工程内的 `docs/` 文件夹**，与 `app`、`build`、`core` 等同级。第一次是放在 D 盘根目录（`D:\极简桌面设计方案.md`），随后用户要求「把方案 markdown 挪到工程文件夹来，新建个跟 app、build 等文件夹同级的 docs 文件夹」。
- 现有文档：`D:\ModDev\MinimalLauncher\docs\极简桌面设计方案.md`（已从 D 盘根目录移入）。
- **文档要保持与实现同步**：用户会主动说「改吧」让文档跟上代码（2026-12-23 已同步一次：废弃 Dock/底栏、隐形半屏热区、时钟 72sp Thin、状态栏强制深色、壁纸透出、adb 绕过、里程碑状态列）。实现或需求变更后应主动提议更新，不要攒成"文档债"。
- 早先（已被推翻）：曾要求"写 D 盘根目录里就行"。
- 注意：工作目录 `D:\AndroidStudio` 实际是 Android Studio 的安装目录（bin/lib/plugins/uninstall.exe），**不要**往里写任何项目文件。
