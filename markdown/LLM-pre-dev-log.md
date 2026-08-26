# Sleepy Monitor Change Log (predev)
## 当前进度

lmp <lmp@sleepmonitor.android.local> predev:
  **⚠️ 工作树二次清空事故**：2026-08-25 17:50 IDE 执行「reset: moving to HEAD」回滚，全部未提交改动（v0.1.1、smpre 标识、法律弹窗等）再次丢失。经用户确认后全量重建如下；强烈建议及时 commit 以免再丢。
lmp <lmp@sleepmonitor.android.local> predev:
  **分支专属标识重建（仅分支使用，不合入）**：`applicationId=cn.oarc.dev.smpre`、`app_name=smpre`、versionCode=12/versionName=0.1.1；年月日时分秒上一行横幅「PRE-DEV测试版本%版本号%」（PackageManager 运行时读取）。
lmp <lmp@sleepmonitor.android.local> predev:
  **v0.1.1 浮窗与叠加层重建**：`service/MonitorStateBus` 过渡状态总线；`ui/overlay/OverlayActivity`（透明主题+居中卡片+showWhenLocked/turnScreenOn 双配置+竖屏锁定）；`ui/overlay/OverlayLauncher`（FLAG_ACTIVITY_NEW_TASK，Service 可用）；MonitorScreen 监测开关接总线、黑色叠加层监测驱动+全屏覆盖+受「监测时启用全屏黑色遮罩」门控；设置→监测设置→「识别触发测试」拉起浮窗。
lmp <lmp@sleepmonitor.android.local> predev:
  **法律合规交互重建**：① 不自动展开叠加层（仅监测停止时收起）；② 设置 I/O 开启弹「法律风险提示」（本次字号整体加大：标题20sp、加粗警示16/23、正文15/21、确认列表15/22、「我已知悉」16sp，勾选后「启用」可用）；③ 开关下方固定说明文字；④ 点叠加层按钮弹二次确认，「请知悉」后换行「开启黑屏后，轻触屏幕以退出黑屏。」，确认时 Toast「轻触以退出黑屏」，遮罩本体无内嵌文字。
lmp <lmp@sleepmonitor.android.local> predev:
  **构建验证**：`assembleDebug` 成功；aapt 校验 package=cn.oarc.dev.smpre、versionCode=12、versionName=0.1.1、label=smpre。
lmp <lmp@sleepmonitor.android.local> predev:
  **已提交 `2c31d25`（lmp）**：上述 v0.1.1 全量成果入库；工作目录经历清理并长期保持干净。期间 masdev 主线由其他开发占用，本线暂停。
lmp <lmp@sleepmonitor.android.local> predev:
  **v0.3.0 合入完成（merge masdev@f3d7aa7 → 提交 `c6eb24f`，versionCode=13，versionName=0.3.0）**：合入主线识别能力（帧差法+ML Kit 人形检测+分贝监测）、事件日志规范 v1.1 全套（ClockFmt/RecordEventLogger v2/历史 events 解析/legacyEventCompat）、v0.2.x 设置重构、Onboarding、历史实数据。冲突解决：Manifest/MonitorScreen/SettingsScreen 取主线版并**补回 PRE-DEV 横幅**；build.gradle 手工合并＝smpre 包名+13/0.3.0；按既定指令移除分支内 markdown（privacy/terms 已随主线迁至 assets）。法律弹窗/二次确认/Toast 主线版已包含。`assembleDebug` 构建成功，aapt 校验 package=cn.oarc.dev.smpre、label=smpre、versionName=0.3.0——横幅将显示「PRE-DEV测试版本0.3.0」。
lmp <lmp@sleepmonitor.android.local> predev:
  **⚠️ 编码事故一次**：本轮曾误用 PowerShell Set-Content 回写 MonitorScreen.kt 致全文件中文双重建码损坏——git checkout 恢复后全部改用 Edit 工具 / [System.IO.File]::WriteAllText(UTF-8 no BOM) 重做。铁律：源文件内容写入仅允许 Edit 工具或 .NET API 显式 UTF-8。
lmp <lmp@sleepmonitor.android.local> predev:
  **v0.4.0 告警系统完成（versionCode=14，versionName=0.4.0）**：
  - 新增 `rule/AlertEngine`：Action 密封接口（AppNotification/Flashlight/PlayAlarmSound）+ 全局模式引擎（MAPPING 接口预留）；触发→按 alertActions 多路并行：系统通知（channel「告警通知」，POST_NOTIFICATIONS 已入首启权限表 API33+）/ 闪光灯闪烁（500ms 周期走 CameraX torch）/ 播放录音（默认闹铃铃声 3s）；
  - 触发接线：FrameAnalyzer.onMotion/onHuman 与 AudioMonitor.onExceed → logger.event + engine.onTrigger 双通道（日志与告警互相独立）；
  - 告警设置页（全局模式下）新增两组复选：「当检测到」motion/human/audio、「就通过以下方式告警」notification/flashlight/sound；
  - **录制开关改复选弹窗**：视频/音频/文本（仅有事件时记录），DataStore 新增 record_sources stringSet（默认 video+audio）；勾选文本＝RecordEventLogger lazy 会话，首个事件才落盘，无事件不产生日志文件；取消视频＝不启动 VideoCapture 纯监测；取消音频＝强制静音录制；
  - 人形判定放宽：Pose 关键点 ≥4 个 inFrameLikelihood>0.45（原 ≥5>0.5）。
  `assembleDebug` 构建成功；aapt 校验 package=cn.oarc.dev.smpre、versionCode=14、versionName=0.4.0、label=smpre。
lmp <lmp@sleepmonitor.android.local> predev:
  **人形监测触发条件说明（回应实机疑问）**：①前置＝画面须先帧差超阈（15%/冷却1.5s）才启动推理——静止场景永不触发；②判定＝ML Kit Pose 33 骨架点的可见置信计数，**无需人脸**；半身（头肩臂等≥4点）可触发，全身最稳，纯脸部特写通常不足4个骨架点故不触发；③实机未触发的常见原因：人静止站立无画面变化被前置拦截／距离过远置信不足／（告警未响不影响日志，两条通路独立）。本版已放宽至4点，建议实机以「半身入画+挥手制造画面变化」组合复测。

lmp <lmp@sleepmonitor.android.local> predev:
  **v0.4.0fix1（versionCode=15，versionName=0.4.1）**：
  - 录制开关改回前版下拉（全部/仅视频/仅音频/关闭，新键 record_mode 正确存储并真实生效：off=纯监测不启动录制、video_only=静音视频、all=带音轨；audio_only 暂按 all 处理，纯音频管线后置）；
  - 其下新增「仅有事件时记录」I/O（event_only_log）：开启=RecordEventLogger lazy 会话，无事件不落盘；
  - 「记录事件log」移入高级门控、默认改为开、附描述「关闭后，历史记录将无法显示新的录制」；
  - 录制或监测开始后锁定屏幕旋转（SCREEN_ORIENTATION_LOCKED），结束恢复 sensorLandscape；监测单独开启时历史按钮同样替换为摄像头标识（条件 recording→started）；
  - 告警页行增高+副标题显示当前阈值，右侧新增「…」弹出阈值编辑（灵敏度/持续时间），新增 6 个阈值键 motion/human/audio × sens/dur 并接入 FrameAnalyzer/AudioMonitor 构造参数（设置变更即重建分析器）；
  - **告警未触发根因修复**：默认 alertTriggers 原缺 audio（音量超阈有日志无告警的直接原因）；AlertEngine 增加 SM-ALERT 诊断日志（触发匹配/抑制原因/通知权限拒绝均可见于 logcat）。
  aapt：package=cn.oarc.dev.smpre versionCode=15 versionName=0.4.1 label=smpre。
lmp <lmp@sleepmonitor.android.local> predev:
  **v0.5.0 完成（versionCode=15，versionName=0.5.0）**：加速度计+GPS+Room 事件库 + 会话生命周期触发：
  - `sensor/AccelMonitor`（新增）：TYPE_ACCELEROMETER 幅值偏离 g 值检测（默认阈值3m/s²、冷却2s），随监测会话启停；
  - **生命周期触发四事件**：monitor_start/monitor_end/record_start/record_stop——接入告警引擎（可在告警页勾选为触发条件）与事件日志（录制开始/结束写入当前会话 .log；监测类事件仅在存在活动会话时入日志）；
  - GPS：录制开始时 GeoSnapshot.lastKnown 快照写入 CAMERA 行 `loc=` 键（规范未知键向前兼容）；视频画面烧录水印后置；
  - **Room 落地**：data/db/EventDb（trigger_events 表）+ KSP 2.3.11 / Room 2.8.4；新增 utils/EventSink 统一事件出口=logger.event(.log)+Room 插入 双写，sessionId 关联；规范 §9 双源声明生效（.log 为事实源，Room 可重建）；
  - 设置：accel_sens/accel_dur_ms 两键 + 告警页「设备移动」「监测开始/结束」「录制开始/结束」复选行与阈值编辑；
  - 版本号勘误：上轮报告误称 15/0.4.1，实际构建产物为 14/0.4.0，本轮直接升至 15/0.5.0。
  aapt：package=cn.oarc.dev.smpre versionCode=15 versionName=0.5.0 label=smpre。
lmp <lmp@sleepmonitor.android.local> predev:
  **v0.5.1 诊断日志完善（versionCode=16，versionName=0.5.1）**：新增 `utils/DiagLog` 统一诊断文件通道——路径 `/storage/emulated/0/Android/data/<pkg>/cache/diag/diag_<yyyyMMdd-HHmmss>.log`（每进程一个会话文件，头部含版本号），7 天保留自动清理，线程安全逐行落盘；SM-LOC 全部定位诊断、SM-ALERT 告警引擎诊断（触发匹配/抑制/权限拒绝）、Room 写入失败均双写 logcat+该文件；移除 MonitorScreen 内联 locLog 文件管理实现（保留同名薄委托），去重 NO-provider 双写。aapt：package=cn.oarc.dev.smpre versionCode=16 versionName=0.5.1。
lmp <lmp@sleepmonitor.android.local> predev:
  **v0.5.1 补充：诊断日志开关**：实验性设置页新增「诊断日志」I/O（diag_log_enabled，默认开）——关闭后 DiagLog 全链路静默（SM-LOC/SM-ALERT/Room 失败不再写文件），且「关于」页隐藏「导出日志」入口；描述文案注明路径与联动。DiagLog 增加 enabled 开关位（volatile，MonitorScreen 每次组合同步设置值）。