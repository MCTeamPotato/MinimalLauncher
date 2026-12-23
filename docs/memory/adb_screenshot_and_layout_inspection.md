---
name: "adb-screenshot-and-layout-inspection"
description: "adb 截图/布局校验/日志的正确姿势"
type: reference
created: 1798030000505
updated: 1798030000505
---

## 真机截图与布局校验（Windows + adb）

- adb 路径：`D:\AndroidSDK\platform-tools\adb.exe`（不在 PATH）。
- **不要**用 PowerShell `adb exec-out screencap -p > file.png`：PS 的 `>` 重定向会破坏二进制，得到"improper image header"的坏 PNG。正确做法：
  1. `adb shell screencap -p /sdcard/x.png`
  2. `adb pull /sdcard/x.png <本地路径>`
  3. 缩小再读：`& "C:\Program Files\ImageMagick-7.1.2-Q16-HDRI\magick.exe" in.png -resize 720x out.png`（2K 屏原图 5–10MB，直接看太浪费）
- **校验布局位置**用 `adb shell uiautomator dump /sdcard/ui.xml` + `adb shell cat /sdcard/ui.xml`：Compose 的 Text/Image 会带 `text`/`content-desc` 和 `bounds`，可精确验证时钟、Dock、搜索胶囊有没有渲染到预期坐标（白字白底看不见时特别有用）。
- 判断应用是否在前台/是否启动：`adb shell am start -n pkg/.Activity`；改了代码要先 `adb shell am force-stop pkg` 再启，否则可能命中旧实例。
- 看应用日志只过滤本应用 tag：`adb logcat -d -s <TAG>`（先 `adb logcat -c` 清空）。
