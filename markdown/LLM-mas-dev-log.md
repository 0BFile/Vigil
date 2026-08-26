# Sleepy Monitor Change Log (masdev)
## 当前进度

lmp <lmp@sleepmonitor.android.local> masdev:
  **fork master 完成**：masdev 自 3f34fe9 快进至 master 最新 `721d0a2`——基线已包含 v0.2.0 设置重构、predev 黑屏浮窗全套（法律弹窗/二次确认/锁屏 Overlay/MonitorStateBus）、elydev Onboarding+HTML 协议、历史记录实数据（MediaStore+RecordEventLogger）。
lmp <lmp@sleepmonitor.android.local> masdev:
  **重新 fork**：快进至更新的 master `97969eb`（v0.2.1：初次启动引导移入通用设置二级菜单 + 告警页改触发与执行模式 + 历史首页排序六模式落地），基线 `assembleDebug` 重新构建成功。
lmp <lmp@sleepmonitor.android.local> masdev:
  **事件记录格式规范 v1.1 评估通过并实施**：评估结论与 3 条实施注记已写入 LLM-record-spec-1.1.md §11。落地内容：
  - 新增 `utils/ClockFmt`（msToClock/clockToMs，组合时钟唯一换算点，`dur=-1` 特例、瞬时事件回退按 t+0）；
  - `RecordEventLogger v2`：`.log` 后缀、START(含±HH:MM)/META(ver+schema=1)/CAMERA/EV/END(DURATION=clock + FILES/SIZES 键对齐) 写入、`sanitizeLabel()`（`"`→`’`、控制符→空格、空→`label=""`）、逐行落盘；MonitorScreen 两处调用点适配新签名（start 带 cameraMeta.id，end videoCount=1）；
  - `HistoryEvent` 新增 `type:String=""`；`HistoryRepository.load` 挂起化并内部读取 DataStore——双后缀发现(.log+.txt)、EV 解析(引号感知 tokenizer)、legacy EVENT 行「接续末尾」定位（受 legacyEventCompat 开关控制，默认关）、双 END 格式解析、按 t 稳定排序、events 填充（播放器 EventsSection/ChipsRow 零改动）；
  - 设置新增 `legacyEventCompat`（DataStore key/AppSettings/setter）+ 实验性页高级门控开关。
  `assembleDebug` 构建成功。遗留项见规范 §10（真实侦测源接入 logger.event 为 v0.3.0 起接线）。
lmp <lmp@sleepmonitor.android.local> masdev:
  **v0.3.0 识别能力完成（versionCode=13，versionName=0.3.0）**——本版为实机验收版，验收方式＝读取日志确认 EV 行写入：
  - `camera/FrameAnalyzer`（新增）：ImageAnalysis.Analyzer，32×32 灰度帧差（阈值15%、像素Δ24、冷却1.5s）；**仅帧差超阈时**送 ML Kit Pose(STREAM_MODE, pose-detection 18.0.0-beta3) 人形推理，≥5 个关键点 inFrameLikelihood>0.5 判定人形；proxy 关闭严格一次。
  - `sensor/AudioMonitor`（新增）：AudioRecord(44.1k/mono/16bit) 后台线程 RMS→dBFS+90 估算，阈值75dB、冷却2s，回调 onLevel/onExceed；无 RECORD_AUDIO 权限时 start 返回 false。
  - `CameraManager`：常驻 ImageAnalysis 用例（KEEP_ONLY_LATEST + 单线程 executor + 转发器）；**录制期间 setFrameListener 挂起**为 pendingFrameListener，VideoRecordEvent.Finalize 后自动重绑接管——避免录制中重绑打断录制。
  - `MonitorScreen`：monitoring 开关联动 setFrameListener + AudioMonitor.start/stop；motion/human/audio 触发即写 `logger.event(...)`（diff/peak extras）。
  - 设置→监测设置：「识别触发测试」改写 synthetic human 事件并拉起浮窗；「分贝触发测试」接通写 synthetic audio 事件（此前均为占位）。
  - 依赖：gradle catalog 新增 mlkit-pose=18.0.0-beta3（18.0.0 正式版不存在，已按规格书回退 beta3）。
  - 实机验收路径：开始录制/监测 → 制造画面变化/声响 → 读取 `/storage/emulated/0/Android/data/cn.oarc.sleepymonitor/files/Data/record/rec_*.log` 检查 EV 行（adb shell run-as 或 AS Device Explorer）。
lmp <lmp@sleepmonitor.android.local> masdev:
  **开发环境就绪**：local.properties 已配置；基线 `assembleDebug` 成功（applicationId=cn.oarc.sleepymonitor 主线包名，versionCode=12，versionName=0.1.0）。提交身份使用 lmp &lt;lmp@sleepmonitor.android.local&gt;（内联 -c，不改共享配置）。
lmp <lmp@sleepmonitor.android.local> masdev:
  **目标范围 = 监测识别与告警（v0.2.0~v0.4.0）**：
  - v0.2.0 监测触发核心：ImageAnalysis 集成 + 抽帧逻辑 + 帧差法(32×32) + 灵敏度阈值 + 触发系统通知 + MonitoringService 前台服务骨架（以服务内 StateFlow 取代过渡期 MonitorStateBus）；
  - v0.3.0 识别能力：ML Kit 人形检测（仅帧差超阈值时推理）+ AudioRecord RMS→dB 分贝监测 + 识别/分贝触发测试按钮落地；
  - v0.4.0 告警系统：闪光灯闪烁 + 播放指定录音 + 通知完善；AlertService 与 MonitoringService 解耦，支持多告警并行；预留 TriggerSource/Action 抽象（面向 v2.0.x 组件库）。
