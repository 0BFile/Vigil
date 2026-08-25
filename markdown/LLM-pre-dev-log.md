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
