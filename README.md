# 芽芽坦克队

《芽芽坦克队》是一局可离线玩的原生空间棋盘游戏，面向 **Spatial 空间应用创作 · Android Kotlin Compose**。玩家点选立体发车牌调动一辆园艺小坦克，适时切换豆芽舱或薄荷舱，再用有限水滴布置藤蔓，守住通往小温室的三条路。

- [网页交互试玩](design/preview.html)
- [产品需求与演示脚本](docs/requirements.md)
- [空间 UI 设计](design/design-doc.md) · [设计规格](design/design-spec.json)
- [开发计划](docs/development-plan.md) · [验收记录](docs/verification.md)
- [0.1.0 测试 APK](releases/yaya-garden-0.1.0-debug.apk) · [校验值](releases/SHA256SUMS)

## 构建

Java 17 编译目标、Android SDK 36、Gradle 8.13、AGP 8.13.2、Kotlin 2.0.21、PICO Spatial SDK 6.1.9。运行目标为 PICO OS 6，APK 采用 ARM64。用 Android Studio 打开本目录，或在配置 Android SDK 后执行。

```sh
./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug
```

`design/design-spec.json` 管理规则、关卡、文案、颜色和 UI 状态。修改设计规格后运行 `python3 tools/build_preview.py`，刷新自包含 HTML、应用的离线规则配置和颜色定义。生成器默认读取父目录 PICO Spatial App Designer 技能中的 SpatialUI Web bundle，也可以用 `--bundle` 指定本地 bundle。

`GardenRulesUseCase` 负责固定步长规则。ViewModel 管理回合与场景生命周期，Compose 负责控件和状态，`GardenScene` 管理苗圃模型、碰撞体和显示同步。路牌与快捷键都发出同一条车道事件。

## 窗口结构

主窗口是承载三维苗圃棋盘的 Volumetric 窗口；右侧另有一个独立的 Planar「苗圃手册」支持窗口，静态展示规则说明、植物模块与虫种图鉴，不参与对局计时。主窗口头部的「手册」按钮经空间导航打开或关闭该支持窗口。

## 开源许可

本项目依据 Apache License 2.0 开源，版权所有 © 2026 wangyangke。完整许可文本见 [LICENSE.txt](LICENSE.txt)。PICO Spatial SDK 及其依赖归其各自许可条款所有。
