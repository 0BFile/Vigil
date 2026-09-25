# Sleepy Monitor 整合开发计划

> 整合来源：`dev-describe.md`（需求与期望）、`LLM-rep.md`（技术规格书）、`dev-upgarde.md`（发版路线图）、初始开发计划。
> 本文件 = 三者整合 + 技术决策，以 `dev-upgarde.md` 的版本号为主轴。

## 0. 决策记录（冲突裁定）

| # | 冲突点 | LLM-rep | 最终结论 | 理由 |
|---|--------|---------|---------|------|
| 1 | 语言 | Kotlin 1.9 | **Kotlin 2.3.21**（AGP 9 内置 Kotlin） | ✅ 已实施；AGP 9 禁止显式 `kotlin.android`，用 `buildscript` classpath 升级 KGP + 仅应用 Compose Compiler 插件 |
| 2 | minSdk | 24 | **29**（已确认） | 不需要 Android 10 以前兼容 |
| 3 | targetSdk | 34 | **37**（Android 17，当前稳定版） | ✅ 已实施；SDK 仅装 android-37，之前的 36 基于过时假设 |
| 4 | 架构 | "单Activity+多Fragment" 但代码示例是 Compose NavHost | **单 MainActivity + Compose Navigation**；Onboarding/Settings/History 均为导航屏幕，仅 Overlay 保留独立 Activity | 统一为纯 Compose |
| 5 | DI | "不引入 DI" 却写 `@AndroidEntryPoint` | **手动管理**，删注解 | 规格书自相矛盾 |
| 6 | 播放器 | ExoPlayer 2.19 | **androidx.media3** | ExoPlayer 2.x 已停更 |
| 7 | 权限库 | Accompanist Permissions | **Compose 原生 API** | Accompanist 已停止维护 |
| 8 | 录制 | CameraX VideoCapture | **分两阶段**：v0.1.0 用 CameraX VideoCapture（全帧率）；v1.1.0 抽帧优化时切换**自建 MediaCodec+MediaMuxer 管线** | 依据发版计划 v1.1.0「抽帧优化」，把最大风险后移，MVP 先跑通录制 |
| 9 | 依赖版本 | 硬编码 | **gradle version catalog** | ✅ 已实施 |
| 10 | 细节 | `sensor/SensorManager.kt`；Room 存 `List<TriggerType>` | 改名 `DeviceSensors.kt`；补 Room TypeConverter | 消除隐患 |

**抽帧语义澄清**（用户确认）：
```
传感器采样(全帧率, 帧率范围可调)
    ├─→ 监测环节: 每 X 帧取 1 帧分析 (预设 X=1, 0=不监测)     ← v0.2.0 实现(ImageAnalysis 跳帧)
    └─→ 录制环节: 无指定状态 每 6 帧写入 1 帧 (0=不录制)       ← v1.1.0 实现(自建管线)
                  有指定状态 每 1 帧写入 1 帧 (0=不录制)
"指定状态" = 画面变动 | 有人 | 设备被移动 | 设备被锁定(监测结束)
```

## 1. 版本路线图 ↔ 里程碑映射

以 `dev-upgarde.md` 版本号为主轴，标注对应技术实现与依赖。

### V0 阶段：开发构建（仅测试）

| 版本 | 主题 | 核心交付物 | 技术要点 |
|------|------|-----------|---------|
| **v0.0.1** | 预览界面 | CameraX 预览 + 权限申请 + MainActivity 布局 | CameraX Preview + AndroidView + 权限流程 + 刘海适配 + 旋转布局 |
| **v0.0.2** | 历史记录界面 | 双列网格骨架 + 模拟数据 + 详情框架 | LazyVerticalGrid + 搜索/多选/更多占位 |
| **v0.0.3** | 设置界面框架 | 一级菜单 + DataStore + 搜索框 | **DataStore 配置模块**（AppConfig+枚举）+ 多级导航 |
| **v0.1.0** | 录制功能 | CameraX VideoCapture + MediaStore 保存 | 全帧率录制（无抽帧）+ 文件命名 |
| **v0.1.1** | 浮窗与叠加层 | 黑色叠加层 + OverlayActivity | `FLAG_SHOW_WHEN_LOCKED` + `FLAG_TURN_SCREEN_ON` |
| **v0.2.0** | 监测触发核心 | 帧差法 + 触发通知 + 前台服务骨架 | ImageAnalysis + 抽帧逻辑 + 帧差(32×32) + 阈值 + MonitoringService |
| **v0.3.0** | 识别能力 | 人形检测 + 分贝监测 | ML Kit（帧差超阈值才推理）+ AudioRecord RMS→dB |
| **v0.4.0** | 告警系统 | 闪光灯 + 录音播放 + 通知 | 告警服务与监测服务解耦，多告警并行 |
| **v0.5.0** | 加速度计 + GPS | 设备移动检测 + 位置水印 | SensorManager + Location + **Room 事件记录** |
| **v0.6.0** | 历史记录完整 | 列表 + 详情 + 播放 + 删除/分享 | Media3 播放 + 时间轴事件标记 + 筛选排序 |
| **v0.7.0** | 关于界面 | 版本号/开源声明/隐私政策 | 静态页面 + 跳转链接 |
| **v0.7.1** | 首次启动界面 | OnboardingActivity（7 屏 + 隐私政策屏） | 首启引导 + 权限 + 公共/私人空间选择 + 全局告警预设；依赖设置/权限/隐私政策就绪 |

### V1 阶段：核心 + 录制优化

| 版本 | 主题 | 核心交付物 | 技术要点 |
|------|------|-----------|---------|
| **v1.0.0** | 首个公开版本 | 完整闭环 + 全局告警 | 汇总 V0（含 v0.7.1 Onboarding）；已知限制：抽帧固定 |
| v1.0.1 | 多镜头切换 | 前后置切换 | CameraSelector 切换 |
| v1.0.2 | 画幅裁切与缩放 | 数字变焦 | CameraControl zoom / crop |
| v1.0.3 | 定时结束 | 监测自动停止 | Alarm/倒计时 |
| v1.0.4 | 循环录制 | 空间满覆盖旧文件 | 存储容量管理 |
| v1.0.5 | 指纹验证 | 进入/监测时验证 | BiometricPrompt |
| **v1.1.0** | 抽帧优化 | 监测/录制抽帧分离 | ⚠️ **自建 MediaCodec+MediaMuxer 管线**（动态 1/6↔1/1 送帧）+ AudioRecord 音轨 + 分片 |
| v1.1.1 | 设置完善 | 全设置项 + 权限管理 | 权限中心 + 电池白名单引导 + 后台保活引导 |
| v1.1.2 | RTMP 推流 | 推流地址/分辨率/流量策略 | 依赖 v1.1.0 编码管线，多路复用输出 |

### V2 阶段：映射表 + 侦测扩展

| 版本 | 主题 | 核心交付物 | 技术要点 |
|------|------|-----------|---------|
| **v2.0.0** | 规则引擎 | 映射卡（当-若-就）+ 配置集 | RuleEngine MAPPING 模式 + 卡片预览/全屏编辑 UI（最复杂，建议拆 3 迭代） |
| v2.0.1 | IP 监测 | ping 触发 | 由在线变下线 + 重试/间隔 |
| v2.0.2 | 条件约束 | "若"段基础 | ALL/ANY 切换 |
| v2.0.3~2.0.12 | 侦测扩展 | 电源/电量/锁屏/触控/物品/动作/手势/声音/网络/设备状态 | 各自独立，无互相依赖 |
| v2.1.0 | 调试模式·诊断 | FPS + 事件日志 + 触发列表 | 诊断面板 |
| v2.1.1 | 调试模式·性能 | SoC 温度 + 压力测试 | thermal_zone 读取 + 高温降帧 + 优化建议 |

### V3 阶段：自动化（计时器 + 变量）

| 版本 | 主题 | 核心交付物 | 技术要点 |
|------|------|-----------|---------|
| v3.0.0 | 自动化核心 | 计时器/变量系统 I/O + 正则命名赋值 | 全局开关 |
| v3.0.1 | 计时器触发 | 计时器达到指定时间 | 作为 Trigger 组件 |
| v3.0.2 | 变量触发 | 变量值变化（x>1、x==0） | 作为 Trigger 组件 |
| v3.0.3 | 计时器动作 | 新建/开始/暂停/重置/销毁 | 作为 Action 组件 |
| v3.0.4 | 变量动作 | 新建/赋值/销毁（表达式） | 作为 Action 组件 |

## 2. 与发版计划的关键对齐点

1. **UI 前置**：历史/设置界面骨架（v0.0.2/3）先于录制（v0.1.0），与我的原计划（录制先）不同 → 采用发版计划的 UI-first 顺序，早期可见进度快。
2. **录制分阶段**：v0.1.0 用 CameraX VideoCapture 全帧率录制，**抽帧管线后移到 v1.1.0**，把全项目最大风险从 MVP 中剥离。
3. **前台服务时机**：v0.1.0 录制在 Activity 内完成，前台服务从 v0.2.0（监测）才引入。
4. **数据层提前**：DataStore 配置模块在 v0.0.3 就位（我原计划的 M1），Room 事件记录在 v0.5.0 就位。
5. **Onboarding 定位**：已补入 **v0.7.1**（V0 末期），依赖设置、权限、隐私政策就绪；v1.0.0 直接复用。
6. **调试模式后置**：温度/FPS 监控在 v2.1.x，但 v1.1.0 抽帧管线 spike 时建议提前复用温度读取辅助调优（可选并行）。

## 3. 预留接口（面向后续版本）

> 原则：**每个模块首次落地时即定义抽象接口，后续版本只"插入新实现/新组件"，不改动已有引擎与调用方。** 避免 v1.1.0/v2.0.0/v3.0.0 返工。

| 接口/抽象 | 首次定义版本 | 预留动机 |
|-----------|------------|---------|
| `CameraManager`（镜头枚举/切换/变焦抽象） | v0.0.1 | v1.0.1 多镜头、v1.0.2 裁切缩放只换实现 |
| `AppConfig` + DataStore 分层访问（用户值/预设值/实验开关回退） | v0.0.3 | 实验性设置 I/O 关闭时"保留用户配置但运行时回退预设值"需配置层支持 |
| `Recorder`（录制抽象，`start/stop` + 状态流） | v0.1.0 | v0.1.0 用 CameraX VideoCapture 实现；v1.1.0 换自建 MediaCodec 实现，上层无感 |
| `TriggerSource`（检测/触发源统一接口）+ `TriggerEvent` | v0.2.0 | 帧差/人形/分贝/加速度计，以及后续 v2.0.x、v3.0.x 触发全部实现此接口，引擎不重复写 |
| `MonitoringService` 状态流契约（`StateFlow`/`SharedFlow` 事件） | v0.2.0 | UI、调试面板(v2.1)、事件日志复用同一契约 |
| `Action`（告警动作统一接口，`execute()`） | v0.4.0 | 通知/闪光灯/录音，后续短信/电话/rtmp/计时器/变量动作复用 |
| `RuleEngine` 抽象（GLOBAL/MAPPING 可插拔） | v0.4.0 | v0.4.0 只实现全局模式，但接口预留 MAPPING；v2.0.0 直接插入，不改告警执行链路 |
| 组件注册表（触发/告警组件库：注册+枚举） | v0.4.0 | dev-describe「组件库」：映射卡 UI(v2.0.0) 动态列出可用的触发/告警组件 |
| `TriggerType` 枚举一次性纳入全部计划类型 + Room TypeConverter | v0.5.0 | 避免 v2.0.x/v3.0.x 触发类型导致 DB 迁移 |
| `NetworkClient`（请求/可达性探测抽象） | v1.1.2 | curl/wget/ping(v2.0.1)、rtmp 复用同一网络层 |

## 4. 关键风险

| 风险 | 对策 |
|------|------|
| v1.1.0 动态抽帧录制管线（自建 MediaCodec） | 风险已后移；在 v1.1.0 前做独立 spike；v0.1.0 先用 CameraX VideoCapture 保底 |
| 检测+录制并行导致发热 | ML Kit 仅帧差超阈值时推理；高温（>60℃）自动降帧（v2.1.1，但可提前复用） |
| Android 14+ 前台服务类型未声明即崩溃 | Manifest 声明 `camera\|microphone\|location`（✅ M0 已完成） |
| 黑色叠加层/锁屏行为的系统级限制 | 按 LockAction 四档降级处理；锁屏显示用 setShowWhenLocked |

## 5. 当前进度

- Change log moved to **LLM-dev-log.md** - append future entries there only.

## 6. 交接说明（v0.9.0 / versionCode 93）

### 6.1 工程与协作约定

| 项 | 值 |
|----|----|
| 开发工作树 | `master/`（master 分支）；`curdev/` `elydev/` `predev/` 为他人目录，**不要修改** |
| 根工作树 | 根目录为 `temp-hold` 分支（为释放 master 而建），`markdown/` 权威副本在此 |
| 构建 | `master/` 下 `.\gradlew.bat :app:assembleDebug` |
| adb | `H:\Library\Android\Sdk\platform-tools\adb.exe`（build-tools 36.0.0 提供 zipalign） |
| 本地配置 | `master/local.properties`（`sdk.dir=H:/Library/Android/Sdk`），不在 git 跟踪 |
| 版本 | `versionName 0.9.0` / `versionCode 93`（`app/build.gradle.kts`） |
| 打包约束 | 16KB 页对齐：`useLegacyPackaging=false` + **`ndk { abiFilters.clear(); abiFilters += "arm64-v8a" }`**（AGP 9 下 `+=` 不清除默认全集，会打进 4 个 ABI）；zipalign `-c -P 16 -v 4` 校验 |
| markdown 目录 | master 工作树对 `markdown/` 是 sparse 排除（`core.sparseCheckout=true`）。要改文档：先 `git sparse-checkout disable`，新增文件需 `git add -f`（根 `.gitignore` 含 `/markdown/`），提交后再 `git sparse-checkout set --no-cone "/*" "!/markdown/"` |
| 历史 | 0.8.8(91)~0.9.0(93) 已压成单个提交；压缩前版本留有备份 `backup/pre-squash-0a104f5`（分支+tag），确认后可删。本地无远端 |

### 6.2 文档入口

| 文档 | 作用 |
|------|------|
| `dev-describe.md` | **UI 规范权威来源**（v2 告警映射卡、组件库、权限清单等以它为准） |
| `LLM-dev-plan.md` | 本文件：整合决策、路线图、风险、交接与待办 |
| `LLM-dev-log.md` | 开发日志，后续变更只追加到这里 |
| `LLM-record-spec-1.2.md` | 录制/事件日志格式规范（v1.2 为终稿） |
| `user-manual.md` / `user-manual-en.md` | 用户手册（中英），应用内帮助页同源：`app/src/main/assets/user_manual*.html`，入口「关于 → 帮助文档」（`ui/docs/DocActivity.kt`） |

### 6.3 本轮已完成（0.8.8 → 0.9.0 概要）

抽帧动态化（触发 5s 内用 `frameSkipTrigger`；录制侧经 `VideoCapture.setTargetFrameRate(30/skip)` 真正降帧率以省空间）、存储与文件管理全量接线（分片时长/大小、最长录制、循环覆盖、会话文件夹、音视频分离、SAF 自定义目录、`.nomedia`、SMB jcifs-ng 上传）、时间水印（camera-effects `OverlayEffect`）、自动化映射卡 UI + 配置集/配置卡、用户手册与帮助页。详见 `LLM-dev-log.md` 与该提交正文。

### 6.4 待办清单（除计时器、变量外）

**A. 映射卡引擎未接线（最高优先级）**
- `AlertEngine` 目前只执行「全局」配置；映射卡的 `当 / 若 / 就` **从未被求值，映射卡不会产生任何真实告警**。
- 需实现 RuleEngine MAPPING：逐卡判定（任一/全部满足）、多卡并行启用、组件参数（`MappingCard.params`）参与判定。
- 告警动作实现现状：已实现 = 通知、闪光灯、播放指定录音、铃声；**未实现 = curl/wget、发送短信、拨打电话、结束录制、进入/退出黑屏、屏幕亮度、等待X秒**（这 7 项在全局模式同样未实现）。
- 触发侧现状：已实现 = 画面变化、人形检测、音量超阈、设备移动、监测开始/结束、录制开始/结束。

**B. 规范有、UI 完全没有的触发项**（`dev-describe.md` 触发方式）
- 物品监测、动作识别、手势识别
- IP 监测(ping)（需重试次数/重试间隔/每次发送间隔参数）、蓝牙断开、电源监测、电量监测
- 模拟按键、设备触摸/按键输入、录制时长达到
- 独立「陀螺仪与加速度计」触发（现仅加速度 = 设备移动）
- 已有触发缺失的子参数：人形检测的**人脸监测 / 移动距离**、声音识别的**声音类型**

**C. 规范有、UI 没有的告警动作**
- 除计时器、变量外基本齐全；缺口在上方 A 的「未实现」7 项执行器。

**D. 其他规范项**
- 「触发项设置 / 监测项设置 / 告警方式设置」三个表头弹窗（点击表头统一配置）未做。
- 存储位置预设目录缺 `DCIM/SleepyMonitor`、`Pictures/SleepyMonitor`（视频）与 `Music/SleepyMonitor`（音频）。
- SMB 规范要求「该地址有效/无效」状态提示未做（当前仅实现上传）。
- 权限页规范列 20 项（附近设备、蓝牙扫描、锁屏显示、媒体音量、电池优化白名单、无障碍、短信/电话权限等），当前未逐项列出与跳转。

### 6.5 建议优先级

1. **A**：映射卡引擎 + 7 个告警动作执行器（否则映射卡是纯 UI 壳）
2. **B**（低成本先行）：ping / 电源 / 电量 / 触摸输入 / 录制时长达到
3. **D**：存储预设目录、SMB 有效性、权限页补全
4. 复杂识别（物品/动作/手势）最后做

