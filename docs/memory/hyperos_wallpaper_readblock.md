---
name: "hyperos-wallpaper-readblock"
description: "HyperOS 拒读壁纸→系统壁纸透出+写死配色（时钟改为实心深色）"
type: project
created: 1798029956466
updated: 1798032783510
---

## HyperOS 拒读壁纸 → 透出系统壁纸（最终方案）

HyperOS 4 禁止第三方读壁纸：`getDrawable()` 抛 SecurityException，`getBitmap()` 在 compileSdk 35 编译不过。因此 `WallpaperLoader.loadBitmap` 实际**返回 null**，桌面壁纸是靠主题 `windowShowWallpaper=true` + 透明 `windowBackground` 由系统窗口透出的。

### 后果与决策

- Compose 层拿不到位图时**不要**画不透明背景（否则壁纸消失）。
- **亮度自适应最终放弃**：曾加 `WallpaperLoader.topAreaBrightness(Bitmap)`（采样上半 40%、HARDWARE→ARGB_8888 copy 兜底）+ 回调联动状态栏图标，但位图为 null 所以永远走默认分支 → 已回退删除，改回写死配色。
- 时钟配色：**先**做过「白字 + 深描边」（`OutlinedText` 叠两层 `Text`，底层 `drawStyle = Stroke`，黑 0.75 / width 8f），**后按用户要求改为锁屏同款实心深色无描边**（见 `minimal-launcher-clock-matches-lockscreen`）。`OutlinedText` 组件保留但首页不再使用。
- 状态栏 / 导航栏图标写死深色（`APPEARANCE_LIGHT_*`）。
- 开始菜单背景：有壁纸位图时用 `util/BlurredWallpaper` 预模糊图（见 `minimal-launcher-progress`），否则退化为黑 0.55 蒙层。
- 结论：HyperOS 上唯一稳的路线是「系统壁纸透出 + 写死配色」；要真亮度自适应只能用「手动选图」让应用拿到像素。
