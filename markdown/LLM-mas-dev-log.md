# Sleepy Monitor Change Log (masdev)
## 当前进度

lmp <lmp@sleepmonitor.android.local> masdev:
  **fork master 完成**：masdev 自 3f34fe9 快进至 master 最新 `721d0a2`——基线已包含 v0.2.0 设置重构、predev 黑屏浮窗全套（法律弹窗/二次确认/锁屏 Overlay/MonitorStateBus）、elydev Onboarding+HTML 协议、历史记录实数据（MediaStore+RecordEventLogger）。
lmp <lmp@sleepmonitor.android.local> masdev:
  **重新 fork**：快进至更新的 master `97969eb`（v0.2.1：初次启动引导移入通用设置二级菜单 + 告警页改触发与执行模式 + 历史首页排序六模式落地），基线 `assembleDebug` 重新构建成功。
lmp <lmp@sleepmonitor.android.local> masdev:
  **开发环境就绪**：local.properties 已配置；基线 `assembleDebug` 成功（applicationId=cn.oarc.sleepymonitor 主线包名，versionCode=12，versionName=0.1.0）。提交身份使用 lmp &lt;lmp@sleepmonitor.android.local&gt;（内联 -c，不改共享配置）。
lmp <lmp@sleepmonitor.android.local> masdev:
  **目标范围 = 监测识别与告警（v0.2.0~v0.4.0）**：
  - v0.2.0 监测触发核心：ImageAnalysis 集成 + 抽帧逻辑 + 帧差法(32×32) + 灵敏度阈值 + 触发系统通知 + MonitoringService 前台服务骨架（以服务内 StateFlow 取代过渡期 MonitorStateBus）；
  - v0.3.0 识别能力：ML Kit 人形检测（仅帧差超阈值时推理）+ AudioRecord RMS→dB 分贝监测 + 识别/分贝触发测试按钮落地；
  - v0.4.0 告警系统：闪光灯闪烁 + 播放指定录音 + 通知完善；AlertService 与 MonitoringService 解耦，支持多告警并行；预留 TriggerSource/Action 抽象（面向 v2.0.x 组件库）。
