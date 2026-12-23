---
name: "adb-device-verify-workflow"
description: "本机 adb 装机与截图验证流程（含 PowerShell 坑）"
type: reference
created: 1798029967757
updated: 1798029967757
---

## 本机 adb 装机与看画面流程

- adb：`D:\AndroidSDK\platform-tools\adb.exe`（不在 PATH，必须写全路径）
- 手机识别为 MTP（`Get-PnpDevice` 里 `WPD / REDMI K90`）但 `adb devices` 为空 = **USB 调试没开**，不是驱动问题
- 首次 `adb install` 报 `INSTALL_FAILED_USER_RESTRICTED: Install canceled by user` 时，**原样重试一次通常就成功**（手机上会弹 USB 安装确认）；仍失败才去开发者选项开「USB 安装」
- 装机验证：`adb install -r <apk>` → `adb shell am force-stop <pkg>` → `adb shell am start -n <pkg>/.MainActivity`

### 截图（关键坑）

PowerShell 的 `adb exec-out screencap -p > x.png` 会写出**损坏的 PNG**（二进制被当文本处理，magick 报 `improper image header`）。正确做法：

```powershell
adb shell screencap -p /sdcard/l.png
adb pull /sdcard/l.png C:\Users\lenovo\AppData\Local\Temp\deveco\l.png
& "C:\Program Files\ImageMagick-7.1.2-Q16-HDRI\magick.exe" l.png -resize 720x l_s.png
```

再用 read 查看缩小后的图（原始 2510×1156 约 5MB，直接看没必要）。

### 布局核对

`adb shell uiautomator dump /sdcard/ui.xml` + `adb shell cat` 可拿到 Compose 节点的 text/bounds，用来确认元素位置是否符合预期（Compose 的每个 Text/ImageView 都是独立节点，带 content-desc 的图标更好定位）。
