<div align="center">

<img src="app/src/main/ic_launcher-playstore.png" width="132" alt="觉图标" />

# 觉

**睡着时，替你醒着。**

把 Android 设备变成一台本地优先的值守看护相机与告警终端

`Android 10+ (API 29)` · `Kotlin` · `Jetpack Compose` · `CameraX` · `1.0beta (219)`

<p>简体中文 · <a href="README.md">英文</a></p>

</div>

---

## 简介

**觉** 是一款本地优先的 Android 监控与告警应用。它利用设备的摄像头、麦克风、加速度计和系统状态，在锁屏或后台持续录像与监测，并在满足条件时按「当…若…就…」规则执行告警动作。

所有视频、音频、事件与配置默认只保存在设备本地；应用不含广告 SDK 与行为统计 SDK，不申请「所有文件访问」或无障碍权限。

> **使用前提**：本应用仅可用于本人拥有或已获得明确授权的场所，严禁用于侵犯隐私、秘密拍摄、偷拍跟踪或任何违法用途。详见应用内《使用条款》与《隐私政策》。

## 功能特性

### 录制与存储
- CameraX 录像与音频采集，支持前置 / 后置摄像头切换、分辨率与帧率范围设置
- 录制抽帧与「触发时抽帧」，支持触发后保持时间与触发时切换录制帧率（默认关闭）
- 按单片时长、文件大小自动分片；循环录制覆盖清理最旧分片；最长录制时间限制
- 时间水印（叠加 / 白底黑字 / 黑底白字，烧录进视频）
- 文件命名：预设格式或自定义占位符（`YYYY/yyyy`、`MM`、`DD`、`HH`、`mm`、`SS`、`E`、`p`、`Length` 等）
- 存储位置：系统相册默认目录、应用内部目录、系统文件选择器（SAF）自定义目录、SMB/CIFS 网络存储
- 「隐藏相册」在 应用内部或可写 SAF 目录写入 `.nomedia`；公共目录会被校验并引导改用 SAF
- 声音与视频分开保存、隐式收音

### 监测与检测
- **画面变化**：逐帧灰度对比区域分析
- **人形检测**：ML Kit Pose Detection 本地推理，按关键点数与持续时间判定
- **音量超阈**：麦克风分贝检测
- **设备移动**：加速度计检测
- **监测画面范围**：独立页面拖动框选监测区域，支持「恢复默认」
- **自动闪光灯**：根据环境光传感器自动开关（低光开启 / 充足关闭，带滞回），切换后短暂豁免画面变化与人形触发
- 高温自动降帧（可开关）

### 告警与规则
- 三种模式：**关闭 / 全局 / 映射**
- 映射卡支持「当（任一触发）… 若（全部 / 任一满足）… 就（顺序执行）」与时间段条件
- 配置集（预设）：快速切换多套触发、动作与阈值配置，支持从配置集批量导入映射卡
- 系统类触发：IP 监测（ping）、电源接入/断开、电量低于/高于阈值、蓝牙断开、网络断开/连接、设备输入、录制时长达到
- 告警动作：通知、闪光灯、播放指定录音、铃声、curl/wget 请求、发送短信、拨打电话、结束录制、进入/退出黑屏、屏幕亮度、等待 X 秒
- 800ms 防抖、条件锁存窗口与按卡阈值过滤

### 历史与回放
- 索引系统相册、应用内部目录与 SAF 目录中的录像，支持缩略图、搜索、6 种排序、筛选、多选删除与分享
- 播放页：进度拖动、倍速、循环、记忆播放位置、全屏、事件区间叠加
- 事件列表：时间格式、日期分隔、类型图标、搜索/筛选/排序、CSV 导出
- 自动匹配录像分片、事件与位置记录

### 体验与安全
- Material 3 + Jetpack Compose，支持浅色 / 深色 / 跟随系统
- 简体中文 / 英文界面与文档
- Navigation Compose 预测性返回、独立监测范围页面、下拉式设置项
- 首次启动引导、应用内帮助与完整文档中心
- 应用权限中心（应用侧实时检测 14 项权限与电池优化白名单）
- 生物识别应用锁、黑屏悬浮窗、画中画、透明浮窗保活、调试模式
- 透明矢量自适应图标与 Android 13 单色主题图标

## 技术栈

| 类别 | 组件 |
| --- | --- |
| 语言与构建 | Kotlin 2.3.21、AGP 9.3.1、Gradle 9.5.0、KSP 2.3.11 |
| 界面 | Jetpack Compose（BOM 2026.08.00）、Material 3、Navigation Compose 2.10.2 |
| 相机与录制 | CameraX 1.6.1（Camera2 / Lifecycle / Video / Effects） |
| 本地识别 | Google ML Kit Pose Detection 18.0.0-beta5（本地推理） |
| 数据存储 | DataStore Preferences 1.1.1、Room 2.8.4、DocumentFile 1.0.1 |
| 网络存储 | jcifs-ng 2.1.10（SMB/CIFS） |
| 最低系统 | Android 10（API 29），targetSdk / compileSdk 37 |
| ABI | arm64-v8a |

## 项目结构

```text
app/src/main/
├─ java/oarc/vigil/
│  ├─ camera/        CameraManager、FrameAnalyzer、Recorder
│  ├─ data/          SettingsRepository（DataStore）、映射卡/配置集模型、db（Room）
│  ├─ rule/          AlertEngine、MappingRuleEngine、SystemTriggerMonitor、ThermalMonitor、ActionExecutors
│  ├─ sensor/        AudioMonitor、AccelMonitor
│  ├─ service/       MonitorStateBus、OverlayWindowHelper
│  ├─ ui/            Compose 页面：preview / settings / history / help / onboarding / overlay / docs / theme / i18n
│  └─ utils/         FileHelper、StorageAccess、RecordEventLogger、EventSink、SmbUploader、LocationSampler 等
├─ res/              矢量自适应图标、中英文字符串、主题、备份规则
├─ assets/           用户手册、隐私政策、使用条款、开源声明（中文 / 英文）
└─ AndroidManifest.xml

markdown/            用户手册与隐私政策/条款副本、图标源文件与开发文档
gradle/              Gradle Wrapper 与版本目录（libs.versions.toml）
```

## 构建与运行

### 环境要求
- Android Studio（支持 compileSdk 37）
- JDK 17 或更高版本
- Android SDK Platform 37 与 Build-Tools
- 可选：Android 10+ 真机（arm64-v8a）用于相机与传感器功能

### 构建调试版 APK

```powershell
# Windows
.\gradlew.bat :app:assembleDebug --console=plain

# macOS / Linux
./gradlew :app:assembleDebug
```

产物路径：`app/build/outputs/apk/debug/app-debug.apk`

```powershell
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

> 首次构建前请确认 `local.properties`（不纳入版本控制）中已配置 `sdk.dir`，或在 Android Studio 中同步项目。

## 权限与隐私

- **本地优先**：视频、音频、事件、配置默认保存在本机，不上传开发者服务器。
- **相机 / 麦克风**：预览、录像、画面/声音检测。
- **相册/媒体读取**：在历史记录中读取系统相册录像与音频；自定义目录仅通过 SAF 授权访问。
- **通知 / 位置 / 短信 / 电话**：仅在启用对应告警或位置记录时使用。
- **附近设备（蓝牙）/ 网络**：蓝牙断开触发、IP 监测、curl/wget 与 SMB。
- **悬浮窗 / 前台服务 / 唤醒锁**：黑屏遮罩、浮窗或透明浮窗保活、显示在其他应用上层；不使用无障碍权限。
- 应用不申请 `MANAGE_EXTERNAL_STORAGE`（所有文件访问）。
- 识别与检测结果仅供参考，不应作为安全、安防、医疗或法律决策的唯一依据。

详细说明见：[隐私政策](markdown/privacy.html) · [使用条款](markdown/terms.html) · [开源项目使用声明](app/src/main/assets/licenses.html)

## 文档

- [用户手册（中文）](markdown/user-manual.md)
- [英文用户手册](markdown/user-manual-en.md)
- 应用内：`设置 → 关于 → 帮助文档 / 隐私政策/使用条款`
- 应用内嵌文档源文件：`app/src/main/assets/`

## 测试与质量

```powershell
# 单元测试
.\gradlew.bat :app:testDebugUnitTest

# 连接设备 / 模拟器的仪器测试
.\gradlew.bat :app:connectedDebugAndroidTest
```

当前版本为 `1.0beta`，已通过调试版构建与基础单元测试；自动化测试与持续集成仍在补充中。欢迎提交可复现的问题与合并请求。

### 已知限制与后续方向
- 变量值条件（映射卡「若」）当前版本尚未实现（恒不满足）。
- 长时间后台/锁屏录像受厂商省电策略、悬浮窗与电池白名单影响，不同设备表现可能不同。
- 历史记录目前会在载入时扫描媒体库与录像日志；数据量大时可进一步引入索引缓存与缩略图缓存。
- 画面分析存在逐帧位图转换与缩放开销，后续可复用缓冲区/减少拷贝以降低 CPU 与内存压力。
- 计划补充：核心规则引擎与文件命名/存储逻辑单元测试、映射卡与告警链路回归测试、多机型后台稳定性与耗电测试。

## 参与贡献

1. 复制仓库并创建功能分支
2. 保持与现有代码风格一致，避免提交本地 `.idea/`、构建产物与含个人路径的脚本
3. 提交前运行 `:app:assembleDebug` 与 `:app:testDebugUnitTest`
4. 在合并请求中说明变更内容、测试方式与影响范围

## 致谢与许可

本项目采用 [MIT + No Capture License（MITNC-1.1）](LICENSE) 授权，即 [MIT-No Claude / MITNC 许可](https://github.com/the-shop/mitnc) 的当前版本（v1.0 已冻结为 `MITNC-1.0`）。该许可属于源码可用许可，并非 OSI 开源许可；完整条款见 [LICENSE](LICENSE)。

本应用使用 AndroidX / Jetpack、Jetpack Compose、CameraX、Room、DataStore、Navigation Compose、Google ML Kit、jcifs-ng 等开源与第三方组件；完整列表与许可证见[开源项目使用声明](app/src/main/assets/licenses.html)。

> 应用包名 `oarc.vigil`；默认媒体目录 `Movies/SleepyMonitor` / `Recordings/SleepyMonitor` 保留旧名称以兼容历史录像。
