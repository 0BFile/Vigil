# Sleepy Monitor Change Log（early 分支 · elydev）

lme <lme@sleepmonitor.android.local> early:
  **v0.1.0 完成（versionCode=12）**：基础录制落地——①新增 `Recorder` 抽象接口（`start(RecordRequest)/stop()` + `StateFlow<RecordState>`：Idle/Recording/Finished(uri·时长·字节)/Failed，v1.1.0 换自建 MediaCodec 管线时上层无感）；②`CameraManager` 集成 VideoCapture 与 Preview 同周期绑定（QualitySelector 按设置分辨率映射 480p/720p/1080p/4k，高低质量回退；录制中拒绝重绑防中断）；③视频经 MediaStore 保存至 `Movies/SleepyMonitor`（IS_PENDING=1 写入、Finalize 成功后清零转正），RECORD_AUDIO 已授权则自动带音轨；④基础文件命名——设置「命名方式」pattern 经 SimpleDateFormat 生成文件名（默认 yyyyMMdd_HHmmss），非法字符清洗，重名由 MediaStore 自动追加序号；⑤MonitorScreen 录制状态改由 recordState 驱动——录制/开始/终止三键真实生效，时长实时累计，停止后在状态行显示「已保存 大小 · Movies/SleepyMonitor」（绿）或失败原因（红）；⑥新增 `utils/FileHelper.kt`（命名构建 + 字节格式化）。CameraX 1.6 API 变更适配：`OutputResults.getOutputUri()` 替代已移除的 `getUri()`；`MediaStoreOutputOptions.Builder.setRelativePath()` 已移除，相对路径改由 ContentValues 的 RELATIVE_PATH 声明。`:app:compileDebugKotlin` 与 `assembleDebug` 均通过。
lme <lme@sleepmonitor.android.local> early:
  **分支专属改动（不合入 master）**：`applicationId` 改为 `cn.oarc.dev.smely`——仅用于 early 分支独立安装/共存测试；`namespace` 与全部代码包名保持 `cn.oarc.sleepymonitor` 不变，合入时零冲突。aapt2 校验产物包名 `package: name='cn.oarc.dev.smely' versionCode='12' versionName='0.1.0'`，assembleDebug 通过。
lme <lme@sleepmonitor.android.local> early:
  **early 下一步 = v0.1.1**：浮窗与叠加层（黑色叠加层 + OverlayActivity + SHOW_WHEN_LOCKED/TURN_SCREEN_ON）。
lme <lme@sleepmonitor.android.local> early:
  **v0.1.5 完成（versionCode=13）**：初次启动引导 OnboardingActivity 落地——①7 屏流程（简介→隐私政策→权限→[引导模式]告警触发项/告警方式/其他设置介绍/开始吧 或 [跳过模式]权限后直接完成），Manifest 锁定纵向；②首屏含 压缩帧率提示卡（灯泡图标/橙底）与 法律责任警告卡（三角叹号/红底）、双按钮 跳过引导（同背景描边）/下一步（强调色，100%圆角）；③隐私政策屏含 5 条条款、「查看完整《隐私政策》/《用户协议》」经内嵌 DocViewer 加载 assets 中 privacy.html/terms.html（Html→纯文本渲染），勾选「已阅读并同意+年满18周岁」后方可用 同意并继续；④权限屏四卡片（摄像头/麦克风/位置/通知），跳过=不拉起系统授权、下一步=RequestMultiplePermissions 批量申请；⑤DataStore 新增 onboarding_done / alert_triggers / alert_actions（stringSet，默认 motion+human / notification+flashlight）；⑥MainActivity 收集配置，onboardingDone=false 时自动拉起向导（rememberSaveable 防重复）；⑦设置→通用与界面设置 底部新增「初次启动引导」行（非设置项，SubRow 启动 Activity）。aapt2 校验 `versionName='0.1.5' versionCode='13'`，assembleDebug 通过。
lme <lme@sleepmonitor.android.local> early:
  **v0.1.5fix1 完成（版本号不变）**：引导页视觉与交互修订——①②「提示」「警告」卡片整体容器分别改为 橙色(0xFFEF6C00)/红色(0xFFC62828) 背景，图标章改为半透明白底、标题正文白色；③首屏按钮「跳过引导」更名「快速开始」；④全局去除文本箭头——`->` 改 ArrowForward 图标、`>>` 改 KeyboardDoubleArrowRight 图标（新增 NavButton 通用构件：描边/强调两种样式+尾部图标）；⑤隐私政策与用户协议改用系统 WebView 渲染 assets HTML（loadUrl file:///android_asset/，JS 关闭，DisposableEffect 销毁实例），替代原 Html→纯文本方案。assembleDebug 通过。
lme <lme@sleepmonitor.android.local> early:
  **v0.1.5fix2 完成（版本号不变）**：①OnboardingActivity onCreate 显式 enableEdgeToEdge + show(statusBars)，保证各页展示状态栏；②提示/警告容器改浅色 橙#FFF6E5、红#FEF0F0，图标章恢复 v0.1.5 初版强色 橙0xFFEF6C00 / 红0xFFC62828，正文回深色；③移除「开始吧」屏，流程缩为 6 屏，「其他设置介绍」底部按钮改为「完成」直接标记 onboarding_done 并结束；④删除底部页面指示器圆点（PageScaffold 仅保留背景+状态栏内边距）；返回键回退路径同步改为线性（其他→告警方式→触发项→隐私）。assembleDebug 通过。
lme <lme@sleepmonitor.android.local> early:
  **v0.1.5fix3 完成（版本号不变）**：提示/警告卡配色微调——容器稍加深（提示 #FFF0DC、警告 #FBE4E4）；圆角方形图章改用比容器更深的同系色（#FFDDB3 / #F7CFCF）；图标本体着色为原强色（橙 0xFFEF6C00 / 红 0xFFC62828）。assembleDebug 通过。
lme <lme@sleepmonitor.android.local> early:
  **v0.1.5fix4 完成（版本号不变）**：提示/警告卡布局调整——图章与「提示/警告」标题同行（图左标题右），正文移至其下方整行铺开。assembleDebug 通过。
lme <lme@sleepmonitor.android.local> early:
  **v0.1.5fix5 完成（版本号不变）**：卡片标题「提示」「警告」字号 15sp→19sp。assembleDebug 通过。
lme <lme@sleepmonitor.android.local> early:
  **v0.1.5fix6 完成（版本号不变）**：首屏「快速开始」「下一步」按钮固定至页面底部——标题/简介/提示卡/警告卡置于可滚动区(weight 1f)，按钮脱离内容流贴底。assembleDebug 通过。
lme <lme@sleepmonitor.android.local> early:
  **v0.1.5fix7 完成（版本号不变）**：提示/警告卡文字颜色脱离主题强调——改用固定墨色 标题 #1C1B1F、正文 #49454F（此前 onSurface 在动态取色/深色模式下会随主题偏移，视觉近似强调色）。assembleDebug 通过。
lme <lme@sleepmonitor.android.local> early:
  **分支专属改动（不合入 master）**：①App 名改为 `smely`（values/strings.xml app_name）；②录制界面右栏在日期时间前的空行处插入「ELY-DEV测试版本 0.1.0」标识——`rememberVersionName()` 运行时经 PackageManager 读取 versionName（AGP 9 默认关闭 BuildConfig，不引入 buildConfig 开关），替换原 Spacer(22dp) 为 4dp+标识文字+2dp。aapt2 校验 `application-label:'smely'`，assembleDebug 通过。
