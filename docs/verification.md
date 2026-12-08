# 《芽芽坦克队》0.1.0 验收

2026 年 11 月 28 日。PICO OS 6 模拟器 6.1.0，Android API 36，设备序列号 `emulator-5564`。

| 检查 | 结果 |
| --- | --- |
| 设计规格 | PICO JSON Schema、状态引用、空间面板结构检查通过。HTML 内嵌规格与文件一致 |
| 浏览器试玩 | 检查了默认 1000 px 和最窄 760 px。通过开局、实体发车牌、种植耗水、换道冷却、模块切换、暂停继续、胜负结算、重玩和重试 |
| Android 构建 | Debug APK 构建成功，包名 `com.spatialgarden.yaya`，版本 `0.1.0`，ARM64，v2 签名通过 |
| Kotlin 测试 | 9/9 通过，含完整四波次通关、幼苗耗尽、换道限制、减速、耗水、暂停和场景重试 |
| Android Lint | 0 错误；0.1.0 归档时 8 警告，2026-12-07 本轮复跑 9 警告。主要为 PICO 目标 API 和架构兼容性、依赖版本及启动主题提示，均为既有类别 |
| SpatialUI 检查 | 0 错误，0 警告。架构检查通过 |
| PICO 模拟器 | 已安装并启动最终 APK。运行日志确认 Volumetric 窗口、三条路线和路牌点击目标就绪。眼手模式用鼠标验证了点立体路牌换道、右路种藤蔓、换薄荷舱、暂停继续和失败结算 |

[网页试玩画面](screenshots/ui-playing.png) · [模拟器守卫画面](screenshots/simulator-playing.png) · [模拟器暂停画面](screenshots/simulator-paused.png)。模拟器画面截自 PICO 空间合成帧，裁去了周围房间。

PICO CLI 0.6.0 的环境检查报告 Codex 项目插件有两处缺项，PICO 开发知识为 6.1。工程采用工作区已验证的 SDK 6.1.9 和 Gradle 配置构建，通过本机安装的 PICO 模拟器与指定目标 ADB 验证。APK 使用开发测试签名，签名和校验值见 [归档包](../releases/yaya-garden-0.1.0-debug.apk) 和 [SHA-256](../releases/SHA256SUMS)。

真机待验证项包括典型坐姿下的观看距离、裸手点选小路牌的命中率、深度舒适度和首次试玩理解。模拟器鼠标测试用于验证应用操作链路。[PICO 模拟器验收范围](https://developer.picoxr.com/document/pico-cli/emulator-guide/)

## 2026-12-07 优化轮复核

- 规则：波次由 2 波扩为 3 波 17 虫（仅跳跳虫/背壳虫两种）；JVM 单元测试 9/9 通过，通关用例跑满 W3 末波 `Won`、3 株幼苗未漏。
- 窗口：新增独立 Planar「苗圃手册」支持窗口，静态只读展示规则说明、植物模块与虫种图鉴，不接主窗 ViewModel、不起第二游戏时钟；主窗头部「手册」按钮经空间导航打开或关闭该窗口，主棋盘 Volumetric 窗口保持不变。
- 素材：详情图 3 张与 landscape 均为 2560×1440。本轮在线设备为普通 gphone AVD 与 Android 手机，无 PICO 空间运行时，无法截取原生空间合成帧；详情帧由 headless Chrome 对自包含网页预览 `design/preview.html` 的 2D canvas 等距投影重新光栅化（2x DPR 后等比缩至 2560×1440），**属 2D 网页预览投影，非真机或原生空间渲染帧**。临时 seeded 网页副本与平衡模拟脚本仅存于工作区 `_optimize/`，未入库。
- 构建：`./gradlew :app:assembleDebug :app:testDebugUnitTest` 通过；APK 沿用 Debug 测试签名，未新增 release keystore 或签名配置。
- 开源：仓库根补 `LICENSE.txt`（Apache-2.0，Copyright 2026 wangyangke），README 增加许可说明。

## 2026-12-08 第二轮优化复核

- 规则：波次由三波 17 虫扩为四波 23 虫，波次分布 `[4,6,7,6]`，仍仅跳跳虫/背壳虫两种；水滴（起始 3 / 上限 6 / 每 55 tick 补 1）、双舱（seed 2/7/0、mint 1/8/14）、虫种（jumper 4/15、shell 8/11）基础数值一律未动，未新增虫种。
- 门槛：真实引擎 JVM `changingLanesWinsAllWavesWithAllSprouts` naive 参考策略跑满 W4 `Won`、末波索引 `rules.waves.lastIndex`（=3）、3/3 苗未漏、900 tick 预算内通过；单测 9/9，0 失败 0 错误。
- 结算文案：`won` 补「共守 {waves} 波」、`lost` 补「第 {wave} 波」；`waves = rules.waves.size`、`wave = round.wave + 1`，纯文案级未改 `GardenRound` 结构；spec→生成器→garden.json→preview 三处消息占位符一致，无残留字面 `{waves}`/`{wave}`。
- 素材：detail-1/2/3 与 landscape 按四波口径同 seeded 链路重驱重截，HUD 标签 `1/4`，均 2560×1440 ≤5MB、四哈希互异，icon 未动；旧 1/3 帧未保留。详情帧仍由 headless Chrome 对自包含网页预览 `design/preview.html` 的 2D canvas 等距投影重新光栅化（2x DPR 后等比缩至 2560×1440），**属 2D 网页预览投影，非真机或原生空间渲染帧**。临时 seeded 副本与构建脚本仅存于工作区 `_optimize/`，未入库。
- 构建：`./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` 通过；APK 沿用 Debug 测试签名，未新增 release keystore 或签名配置；Lint 0 错误、9 警告（既有类别，无新增）。

## 2026-12-08 第三轮优化复核

- 战绩记录：新增纯 Kotlin 内存态 `GardenRecord`（wins / bestSprouts / bestWave，1-based），随 `GardenUiState.record` 流下发，重玩/新局/场景重试不清零；仅在非终态→终态相位转换时更新一次，终态后重复 Tick 不二次累计。`bestSprouts` 取全部已结算局全局最大值（不限通关局，只增不减）；`bestWave` 通关记满波数、失败记当前波次。记录不落盘，进程重启清零属已知缺口。
- 余虫数：头部 HUD 派生 `remaining = waves[wave].size - arrivalIndex + bugs.size`（未出 + 场上），仅 Defending/Paused 显示；只读派生，不改出虫时序与规则。
- 引导文案：`ready` 提示补一句操作顺序与手册入口，纯 spec 文案，无新状态。
- 测试：单测 15/15，0 失败 0 错误；覆盖 Won 累计与最佳更新、Lost 推进 bestWave 且 bestSprouts 全局 max、wins 不变、重玩保留记录、终态重复推进不重复计数、余虫出虫前/场上/清场三态。
- 构建：`./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` 通过；Lint 0 错误、9 警告（既有类别，无新增）；未加 release keystore 或签名配置。

## 2026-12-08 第四轮优化复核

- 战绩落盘：`GardenRecord` 由纯内存态改为跨重启持久化。领域端口 `RecordStore{load/save}` 与纯 Kotlin `GardenRecordCodec`（`v=1` 信封，无 Android / org.json 依赖，JVM 可验）；平台薄封装 `PrefsRecordStore` 走 SharedPreferences（MODE_PRIVATE，键 `garden_record`），零新依赖，不引入 DataStore / Room / 序列化库。store 经 factory 注入 ViewModel，ViewModel/UI 不直接取 Context。
- 迁移与容错：版本未知 / 字段缺失 / 非数字 / 负值 / 乱码 / 旧格式整体回退默认 `GardenRecord()`，不做逐字段钳制；未知多余键忽略；首版无跨版本字段迁移。空档启动不回写、不覆盖已有存档。
- 幂等写入：仅非终态→终态结算转换 fold 成功且 record 变更后写一次；终态后重复 Tick、Pause/Resume、Start 重玩不写。恢复记录上继续 fold，bestSprouts/bestWave 跨重启不回退、wins 只增不减。
- 验证边界（本机未验，不声称已验）：SharedPreferences 在真机 / 模拟器的真实写入、跨进程存活、卸载清理无 Android 运行时，不在 JVM 证据内；JVM 仅覆盖编解码、恢复口径与幂等 fold。
- 测试：单测 24/24，0 失败 0 错误；覆盖 codec 往返无损、容错矩阵整体回退、重启恢复同 store 一致、幂等写入计数（转换 1 次后续 0 次）、非法存档不抛、恢复后 Won/Lost max 口径一致、空档不回写覆盖。
- 构建：`./gradlew :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` 通过；Lint 0 错误、9 警告（既有类别，无新增）；未加 release keystore 或签名配置。难度档位本轮留后，未写代码、不留未接线字段。

## 2026-12-08 图标同源修复（0.5.1）

- 背景：云端驳回「安装包图标与后台图标不符」。根因：APK launcher 图标为旧矢量 `drawable/ic_garden`，与后台市场 `vibelab-assets/icon.png` 不同源。
- 修复：新增可复现脚本 `scripts/make_launcher_icon.py`，以后台 `icon.png` 同源纯缩小（不放大）再生 legacy 全密度（mdpi48/hdpi72/xhdpi96/xxhdpi144/xxxhdpi192）与 adaptive 前后景（108dp 画布 108/162/216/324/432）；背景取四角均值纯色 `(218,214,212)`，前景主体缩至 0.66 安全区居中透明底；`mipmap-anydpi/ic_launcher.xml` 引用前后景并补 monochrome 层。Manifest `android:icon` 改指 `@mipmap/ic_launcher`；旧 `drawable/ic_garden.xml` 全仓仅 Manifest 引用，已删除。
- 构建核对：`assembleDebug` + `assembleRelease`（无 keystore，unsigned）+ `testDebugUnitTest` 24 项 0 失败 0 错误 + `lintDebug` 0 错误、9 既有警告无新增；aapt2 双包 `package=com.spatialgarden.yaya`、`versionCode=6`、`versionName=0.5.1`；release 资源表 `mipmap/ic_launcher(_background/_foreground)` 在位。
- 边界：后台 `icon.png` 本身未动（MD5 `7b56d37b…`）；spec→garden.json→preview.html 管线产物未动；冻结数值未变。SP 真机跨进程存活/卸载清理仍为本机未验缺口；详情帧 2D 预览投影与真机头显验收缺口沿用。
