# 《芽芽坦克队》0.1.0 验收

2026 年 11 月 28 日。PICO OS 6 模拟器 6.1.0，Android API 36，设备序列号 `emulator-5564`。

| 检查 | 结果 |
| --- | --- |
| 设计规格 | PICO JSON Schema、状态引用、空间面板结构检查通过。HTML 内嵌规格与文件一致 |
| 浏览器试玩 | 检查了默认 1000 px 和最窄 760 px。通过开局、实体发车牌、种植耗水、换道冷却、模块切换、暂停继续、胜负结算、重玩和重试 |
| Android 构建 | Debug APK 构建成功，包名 `com.spatialgarden.yaya`，版本 `0.1.0`，ARM64，v2 签名通过 |
| Kotlin 测试 | 9/9 通过，含完整双波次通关、幼苗耗尽、换道限制、减速、耗水、暂停和场景重试 |
| Android Lint | 0 错误，8 警告。主要为 PICO 目标 API 和架构兼容性、依赖版本及启动主题提示 |
| SpatialUI 检查 | 0 错误，0 警告。架构检查通过 |
| PICO 模拟器 | 已安装并启动最终 APK。运行日志确认 Volumetric 窗口、三条路线和路牌点击目标就绪。眼手模式用鼠标验证了点立体路牌换道、右路种藤蔓、换薄荷舱、暂停继续和失败结算 |

[网页试玩画面](screenshots/ui-playing.png) · [模拟器守卫画面](screenshots/simulator-playing.png) · [模拟器暂停画面](screenshots/simulator-paused.png)。模拟器画面截自 PICO 空间合成帧，裁去了周围房间。

PICO CLI 0.6.0 的环境检查报告 Codex 项目插件有两处缺项，PICO 开发知识为 6.1。工程采用工作区已验证的 SDK 6.1.9 和 Gradle 配置构建，通过本机安装的 PICO 模拟器与指定目标 ADB 验证。APK 使用开发测试签名，签名和校验值见 [归档包](../releases/yaya-garden-0.1.0-debug.apk) 和 [SHA-256](../releases/SHA256SUMS)。

真机待验证项包括典型坐姿下的观看距离、裸手点选小路牌的命中率、深度舒适度和首次试玩理解。模拟器鼠标测试用于验证应用操作链路。[PICO 模拟器验收范围](https://developer.picoxr.com/document/pico-cli/emulator-guide/)
