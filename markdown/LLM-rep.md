## Android开发技术规格书

### 文档说明

本文档是将“Sleepy Monitor”产品需求翻译为技术实现语言的规格书，供开发者和AI代码生成工具使用。每项需求均以精确的技术术语描述，可直接转换为代码。


### 1. 技术选型

| 模块 | 选型 | 版本 | 用途 |
|------|------|------|------|
| 开发语言 | Kotlin | 1.9+ | 全部代码使用Kotlin |
| UI框架 | Jetpack Compose | 2024.09+ | 声明式UI，简化界面开发 |
| 最低SDK | Android 7.0 (API 24) | — | 覆盖绝大多数设备 |
| 目标SDK | Android 14 (API 34) | — | 最新稳定版 |
| 相机 | CameraX | 1.4.0+ | 预览 + ImageAnalysis + 录制 |
| 视频播放 | ExoPlayer | 2.19.0+ | 嵌入式播放器，自定义控制栏 |
| 配置存储 | DataStore (Preferences) | 1.1.0+ | 键值对存储，替代SharedPreferences |
| 结构化存储 | Room | 2.6.0+ | 存储事件日志、历史记录 |
| 网络请求 | OkHttp + Retrofit | 4.12.0+ / 2.11.0+ | curl/wget/RTMP推流 |
| AI推理 | Google ML Kit | 1.0.0+ | 人形检测、动作识别 |
| 异步处理 | Kotlin Coroutines + Flow | 1.7.0+ | Service与UI通信、后台任务 |
| 依赖注入 | 不引入 | — | 手动管理，保持简单 |
| 前台服务 | Service + Notification | — | 监测保活 |
| 权限处理 | Accompanist Permissions | 0.35.0+ | Compose权限申请封装 |

**关键依赖清单 (build.gradle.kts)：**

```kotlin
dependencies {
    // Compose
    implementation(platform("androidx.compose:compose-bom:2024.09.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.0")
    implementation("androidx.navigation:navigation-compose:2.7.7")
    
    // CameraX
    implementation("androidx.camera:camera-core:1.4.0")
    implementation("androidx.camera:camera-camera2:1.4.0")
    implementation("androidx.camera:camera-lifecycle:1.4.0")
    implementation("androidx.camera:camera-view:1.4.0")
    
    // ExoPlayer
    implementation("com.google.android.exoplayer:exoplayer-core:2.19.1")
    implementation("com.google.android.exoplayer:exoplayer-ui:2.19.1")
    
    // DataStore
    implementation("androidx.datastore:datastore-preferences:1.1.0")
    
    // Room
    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    kapt("androidx.room:room-compiler:2.6.1")
    
    // Network
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    
    // ML Kit
    implementation("com.google.mlkit:object-detection:16.2.9")
    implementation("com.google.mlkit:pose-detection:18.0.0-beta3")
    
    // Permissions
    implementation("com.google.accompanist:accompanist-permissions:0.35.0-alpha")
}
```


### 2. 架构设计

采用 **单Activity + 多Fragment** 架构，由Navigation管理导航。

```
app/
├── ui/
│   ├── MainActivity.kt              # 唯一Activity，NavHost容器
│   ├── preview/
│   │   ├── PreviewFragment.kt       # 录制预览（默认）
│   │   └── DebugFragment.kt         # 调试模式
│   ├── onboarding/
│   │   └── OnboardingFragment.kt    # 初次启动向导（7屏，ViewPager2）
│   ├── settings/
│   │   └── SettingsFragment.kt      # 设置主界面（含多级导航）
│   ├── history/
│   │   ├── HistoryFragment.kt       # 历史记录列表
│   │   └── DetailFragment.kt        # 单次录制详情
│   └── overlay/
│       └── OverlayActivity.kt       # 透明告警弹窗（独立Activity）
├── service/
│   ├── MonitoringService.kt         # 前台服务，核心监测逻辑
│   └── AlertService.kt              # 告警执行服务（通知/闪光/录音等）
├── data/
│   ├── model/                       # 数据类（Config, Rule, Trigger...）
│   ├── repository/                  # Repository层（配置、日志、文件）
│   ├── database/                    # Room数据库 + DAO
│   └── datastore/                   # DataStore配置存储
├── camera/
│   ├── CameraManager.kt             # CameraX封装（预览+分析+录制）
│   └── FrameAnalyzer.kt             # 帧差法 + ML Kit人形检测
├── sensor/
│   └── SensorManager.kt             # 加速度计 + 麦克风（分贝检测）
├── rule/
│   ├── RuleEngine.kt                # 规则引擎（当-若-就执行）
│   └── TriggerEvaluator.kt          # 触发条件评估器
├── network/
│   └── NetworkClient.kt             # OkHttp + Retrofit封装（curl/RTMP）
└── utils/
    ├── PermissionHelper.kt          # 权限申请封装
    ├── FileHelper.kt                # MediaStore文件操作
    └── ThermalHelper.kt             # 温度读取
```

**通信方式**：
- Service → UI：`StateFlow` / `LiveData`（监测状态、触发事件）
- UI → Service：通过ViewModel调用Service的方法（绑定后持有Binder引用）
- 配置变更：配置存储在DataStore中，通过`Flow`订阅变化并通知Service更新


### 3. 数据模型定义

**3.1 配置存储 (DataStore)**

```kotlin
// Config.kt - 所有设置项的数据类
data class AppConfig(
    // 通用与界面设置
    val language: String = "follow_system",      // follow_system / zh / en
    val darkMode: DarkMode = DarkMode.AUTO,      // AUTO / LIGHT / DARK
    val blackOverlay: Boolean = false,
    val biometricAuth: BiometricLevel = BiometricLevel.NEVER,  // APP_OPEN / SETTINGS / NEVER
    val powerPrompt: PowerPromptLevel = PowerPromptLevel.APP_START,  // APP_START / MONITOR_START / NEVER
    val wakeLock: WakeLockLevel = WakeLockLevel.RECORDING,  // RECORDING / ALWAYS / NEVER
    val lockAction: LockAction = LockAction.BACKGROUND,  // SAVE_EXIT / STOP_ONLY / BACKGROUND / KEEP
    
    // 画面与音频采样设置
    val cameraEnabled: Boolean = true,
    val defaultCamera: CameraLens = CameraLens.BACK,  // BACK / FRONT / ASK
    val cropRatio: Float = 1.0f,                     // 采样画面范围（比例）
    val captureResolution: Resolution = Resolution.RES_1080P,
    val captureFpsRange: IntRange = 15..30,          // 帧率范围
    val audioEnabled: Boolean = true,
    val audioSampleRate: Int = 44100,
    
    // 监测设置
    val monitorCropRatio: Float = 1.0f,              // 监测画面范围
    val monitorResolution: Resolution = Resolution.RES_SOURCE,  // 全（跟随采样）
    val monitorFrameSkip: Int = 1,                   // 监测抽帧比例（1=不抽帧）
    val curlKeepaliveInterval: Float = 60f,          // 秒
    
    // 告警与触发设置
    val alertMode: AlertMode = AlertMode.GLOBAL,    // GLOBAL / MAPPING / DISABLED
    val globalTriggers: List<TriggerType> = listOf(
        TriggerType.MOTION, TriggerType.HUMAN
    ),
    val globalActions: List<ActionType> = listOf(
        ActionType.NOTIFICATION, ActionType.FLASHLIGHT
    ),
    val rules: List<Rule> = emptyList(),            // 映射卡列表
    
    // 录制设置
    val recordMode: RecordMode = RecordMode.ALL,     // ALL / VIDEO_ONLY / AUDIO_ONLY / DISABLED
    val videoDir: String = "Movies/SleepyMonitor",
    val hideMedia: Boolean = false,                  // .nomedia
    val folderPerSession: Boolean = false,
    val separateAudio: Boolean = false,
    val fileNameTemplate: String = "YYYY/MM/DD_HH:mm-HH:mm.type",
    val saveResolution: Resolution = Resolution.RES_SOURCE,
    val normalRecordSkip: Int = 6,
    val triggerRecordSkip: Int = 1,
    val watermark: WatermarkMode = WatermarkMode.DISABLED,
    val enableLog: Boolean = false,
    val logLocation: String = "app_internal",
    val segmentMinutes: Int = 0,                     // 0=不分片
    val maxStorageGb: Int = 0,                       // 0=不限
    val maxRecordMinutes: Int = 0,                   // 0=不限
)

enum class DarkMode { AUTO, LIGHT, DARK }
enum class BiometricLevel { APP_OPEN, SETTINGS, NEVER }
enum class PowerPromptLevel { APP_START, MONITOR_START, NEVER }
enum class WakeLockLevel { RECORDING, ALWAYS, NEVER }
enum class LockAction { SAVE_EXIT, STOP_ONLY, BACKGROUND, KEEP }
enum class CameraLens { BACK, FRONT, ASK }
enum class Resolution { RES_480P, RES_720P, RES_1080P, RES_4K, RES_SOURCE }
enum class RecordMode { ALL, VIDEO_ONLY, AUDIO_ONLY, DISABLED }
enum class WatermarkMode { DISABLED, OVERLAY, OUTSIDE_WHITE, OUTSIDE_BLACK }
enum class AlertMode { GLOBAL, MAPPING, DISABLED }
```

**3.2 规则系统（映射卡）**

```kotlin
// Rule.kt - 当-若-就 规则引擎数据模型
data class Rule(
    val id: String = UUID.randomUUID().toString(),
    val name: String = "未命名规则",
    val enabled: Boolean = true,
    val triggers: List<Trigger> = emptyList(),      // 当（至少一项）
    val conditions: List<Condition> = emptyList(),  // 若（可为空）
    val actions: List<Action> = emptyList(),        // 就（至少一项）
    val conditionMode: ConditionMode = ConditionMode.ALL  // ALL / ANY
)

enum class ConditionMode { ALL, ANY }  // 全部满足 / 任一满足

// 触发方式（Trigger）
sealed class Trigger {
    data class Motion(val duration: Int = 0, val threshold: Int = 50) : Trigger()
    data class Human(val duration: Int = 0, val face: Boolean = false, val distance: Int = 0) : Trigger()
    data class Object(val duration: Int = 0, val type: String = "", val distance: Int = 0) : Trigger()
    data class Action(val duration: Int = 0, val type: String = "") : Trigger()
    data class Gesture(val duration: Int = 0, val type: String = "") : Trigger()
    data class Sound(val duration: Int = 0, val type: String = "") : Trigger()
    data class Volume(val duration: Int = 0, val db: Int = 60) : Trigger()
    data class IpPing(val retries: Int = 3, val interval: Int = 60, val timeout: Int = 5) : Trigger()
    data class Power(val event: PowerEvent = PowerEvent.ANY) : Trigger()  // DISCONNECT / CONNECT / ANY
    data class Battery(val below: Int = 15, val above: Int = 100) : Trigger()
    data class ScreenLock : Trigger()
    data class TouchInput : Trigger()
    data class Accelerometer(val duration: Int = 0, val threshold: Int = 50) : Trigger()
    data class RecordDuration(val minutes: Int) : Trigger()
    data class RecordEnded : Trigger()
    data class TimerReached(val timerName: String) : Trigger()
    data class VariableChanged(val name: String, val operator: String, val value: String) : Trigger()
}

enum class PowerEvent { DISCONNECT, CONNECT, ANY }

// 条件约束（Condition）
sealed class Condition {
    // 当前无具体条件类型，可扩展
    object None : Condition()
}

// 告警方式（Action）
sealed class Action {
    data class Notification(val content: String = "") : Action()
    data class Flashlight(val duration: Int = 3000) : Action()
    data class ScreenBrightness(val level: Int = 255) : Action()
    data class PlaySound(val files: List<Uri> = emptyList()) : Action()
    data class CurlWget(val url: String, val method: String = "GET") : Action()
    data class SendSms(val number: String, val content: String) : Action()
    data class DialPhone(val number: String) : Action()
    object StopRecording : Action()
    data class Wait(val seconds: Int) : Action()
    data class TimerStart(val name: String, val duration: Int) : Action()
    data class TimerResume(val name: String) : Action()
    data class TimerPause(val name: String) : Action()
    data class TimerReset(val name: String, val duration: Int) : Action()
    data class TimerDestroy(val name: String) : Action()
    data class VarCreate(val name: String, val value: String) : Action()
    data class VarSet(val name: String, val expression: String) : Action()  // x=x+1
    data class VarDestroy(val name: String) : Action()
}
```

**3.3 历史记录（Room）**

```kotlin
// History.kt - 历史记录数据模型
@Entity(tableName = "sessions")
data class Session(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startTime: Long,                    // 开始时间戳
    val endTime: Long,                      // 结束时间戳
    val triggerTypes: List<TriggerType>,   // 触发了哪些事件
    val location: String,                  // 地理编码（如"北京·朝阳区"）
    val latitude: Double?,
    val longitude: Double?,
    val videoPath: String?,
    val audioPath: String?,
    val fileSizeBytes: Long,
    val durationSeconds: Int
)

@Entity(tableName = "events")
data class Event(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,                    // 关联Session
    val timestamp: Long,                    // 事件时间戳
    val triggerType: TriggerType,
    val videoOffsetSeconds: Int,            // 在视频中的偏移位置
    val description: String
)

enum class TriggerType {
    MOTION, HUMAN, OBJECT, ACTION, GESTURE,
    SOUND, VOLUME, IP_PING, POWER, BATTERY,
    SCREEN_LOCK, TOUCH, ACCELEROMETER,
    RECORD_DURATION, RECORD_ENDED,
    TIMER_REACHED, VARIABLE_CHANGED
}
```


### 4. 界面实现规格

**4.1 MainActivity + Navigation**

```kotlin
// MainActivity.kt - 唯一Activity，承载所有Fragment
@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SleepyMonitorTheme {
                val navController = rememberNavController()
                // 首次启动判断
                val isFirstLaunch = // DataStore读取
                if (isFirstLaunch) {
                    // 跳转Onboarding
                }
                NavHost(navController, startDestination = "preview") {
                    composable("preview") { PreviewFragment() }
                    composable("debug") { DebugFragment() }
                    composable("onboarding") { OnboardingFragment() }
                    composable("settings") { SettingsFragment() }
                    composable("history") { HistoryFragment() }
                    composable("detail/{sessionId}") { DetailFragment() }
                }
            }
        }
    }
}
```

**4.2 预览界面 (PreviewFragment)**

| 布局区域 | 实现方式 | 关键组件 |
|---------|---------|---------|
| 左侧摄像头画面 | Compose + CameraView | `AndroidView { CameraView }` |
| 右侧控制面板 | Compose Column | `Button` × 3（仅录制/录制+监测/仅监测） |
| 闪光灯开关 | `IconButton` | 调用Camera的闪光灯 |
| 设置入口 | `IconButton` | 跳转SettingsFragment |
| 历史记录入口 | `IconButton` | 跳转HistoryFragment |
| 摄像头切换 | `IconButton` | 切换CameraLens |
| 监测状态 | `Text` | “监测中”/“已停止” |
| 权限警告 | `Text` | 显示缺少的权限 |

**4.3 设置界面 (SettingsFragment)**

采用**多级列表**结构，使用Compose的`LazyColumn` + `Navigation`实现二级/三级页面跳转。

| 一级菜单 | 二级内容 | 实现 |
|---------|---------|------|
| 通用与界面设置 | 语言下拉、深色模式、黑屏遮罩、生物识别、电源提示、唤醒锁、锁屏行为、后台保活引导 | `ExposedDropdownMenuBox` + `Switch` |
| 画面与音频采样设置 | 画面采样开关、摄像头选择、分辨率、帧率、音频采样开关、解析度 | `Slider` + `DropdownMenu` |
| 监测设置 | 监测画面范围、分辨率、抽帧、测试按钮、curl保活、ping测试、传感器测试 | 同上 |
| 告警与触发设置 | 关闭/全局/映射切换 + 规则列表 | 自定义规则编辑界面 |
| 录制设置 | 录制模式、存储位置、命名方式、抽帧、水印、分片、循环覆盖 | 多种控件组合 |
| 系统权限设置 | 各权限状态+跳转 | `Row` + `Text` + `Button` |
| 关于 | 版本号、项目地址、翻译、反馈、导出日志、开源声明、隐私政策 | 跳转链接或WebView |
| 实验性设置 | 高级设置开关、RTMP、计时器、变量、调试模式 | 独立色块 + 子项 |
| 恢复默认 | 弹窗确认 | `AlertDialog` |

**4.4 历史记录 (HistoryFragment)**

参考已设计的UI布局：
- 双列网格卡片（`LazyVerticalGrid`，`GridCells.Fixed(2)`）
- 每张卡片显示：缩略图（首帧截图）+ 日期时间（大字号）+ 位置（大字号）+ 大小/时长（小字号）
- 顶栏：返回、搜索、多选、更多（筛选/排序）
- 长按进入多选模式（`Selectable`状态）
- 点击卡片跳转DetailFragment（传sessionId）

**4.5 单次录制详情 (DetailFragment)**

参考已设计的UI布局：
- 顶菜单：返回、当前播放时间、设备位置、更多操作（导出/重命名/删除）
- 视频预览：ExoPlayer（全宽无边框）
- 时间轴：`Slider` + 事件标记（`Canvas`绘制）
- 播放控制：后退5s、播放/暂停、前进5s、静音、倍速、全屏
- 检测状态标签：`Chip`组
- 事件列表：`LazyColumn` + 时间跳转

**4.6 告警遮罩 (OverlayActivity)**

独立透明Activity，从Service启动：
```xml
<style name="Theme.Overlay" parent="Theme.Material3.NoActionBar">
    <item name="android:windowIsTranslucent">true</item>
    <item name="android:windowBackground">@android:color/transparent</item>
    <item name="android:windowShowWhenLocked">true</item>
    <item name="android:windowTurnScreenOn">true</item>
</style>
```

布局：透明背景 + 居中圆角卡片（`Card`）+ 标题 + 时间 + 标签 + 操作按钮

**4.7 初次启动 (OnboardingFragment)**

7屏ViewPager2，每屏内容参考设计文档。


### 5. 服务实现规格

**5.1 MonitoringService（前台服务）**

```kotlin
class MonitoringService : Service() {
    // Binder用于Activity通信
    private val binder = LocalBinder()
    inner class LocalBinder : Binder() {
        fun getService(): MonitoringService = this@MonitoringService
    }
    
    // 核心组件
    private lateinit var cameraManager: CameraManager
    private lateinit var frameAnalyzer: FrameAnalyzer
    private lateinit var sensorManager: SensorManager
    private lateinit var ruleEngine: RuleEngine
    
    // 状态流（供UI订阅）
    private val _state = MutableStateFlow(MonitorState.IDLE)
    val state: StateFlow<MonitorState> = _state.asStateFlow()
    private val _events = MutableSharedFlow<TriggerEvent>()
    val events: SharedFlow<TriggerEvent> = _events.asSharedFlow()
    
    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(NOTIFICATION_ID, createNotification())
        // 根据intent指令启动/停止监测
        return START_STICKY
    }
    
    fun startMonitoring(config: AppConfig) {
        // 1. 初始化CameraX（预览 + 分析 + 录制）
        // 2. 初始化传感器（加速度计、麦克风）
        // 3. 启动帧分析器（按config.monitorFrameSkip抽帧）
        // 4. 启动规则引擎
    }
    
    fun stopMonitoring() {
        // 释放所有资源
    }
}
```

**5.2 CameraManager（CameraX封装）**

| 用例 | 实现 | 说明 |
|------|------|------|
| 预览 | `Preview` | 绑定到`CameraView` |
| 分析 | `ImageAnalysis` | 设置`STRATEGY_KEEP_ONLY_LATEST`，按抽帧比例调用`FrameAnalyzer` |
| 录制 | `VideoCapture` | 触发时`startRecording()`，停止时`stopRecording()` |
| 音频 | `AudioCapture` | 与VideoCapture配合或独立 |
| 闪光灯 | `CameraControl.enableTorch()` | 开关控制 |

**5.3 FrameAnalyzer（帧分析器）**

```kotlin
class FrameAnalyzer(
    private val onMotionDetected: (Float) -> Unit,
    private val onHumanDetected: () -> Unit
) : ImageAnalysis.Analyzer {
    private var previousBitmap: Bitmap? = null
    private var frameCount = 0
    
    override fun analyze(imageProxy: ImageProxy) {
        frameCount++
        if (frameCount % skipFrames != 0) {
            imageProxy.close()
            return
        }
        
        // 1. 帧差法（检测画面变动）
        val currentBitmap = imageProxy.toBitmap()
        val diff = previousBitmap?.let { calculateDiff(it, currentBitmap) } ?: 0f
        previousBitmap = currentBitmap
        
        if (diff > threshold) {
            onMotionDetected(diff)
        }
        
        // 2. 人形检测（仅在画面变动时运行，节省算力）
        if (diff > threshold) {
            detectHuman(imageProxy)
        }
        
        imageProxy.close()
    }
}
```

**5.4 RuleEngine（规则引擎）**

```kotlin
class RuleEngine(
    private val config: AppConfig,
    private val onAction: (Action) -> Unit
) {
    private val activeTriggers = mutableMapOf<String, Boolean>()
    
    fun onTriggerEvent(event: TriggerEvent) {
        when (config.alertMode) {
            AlertMode.DISABLED -> return
            AlertMode.GLOBAL -> {
                // 检查是否匹配全局触发条件
                if (event.trigger in config.globalTriggers) {
                    config.globalActions.forEach { onAction(it) }
                }
            }
            AlertMode.MAPPING -> {
                // 遍历所有启用的规则
                config.rules.filter { it.enabled }.forEach { rule ->
                    // 检查triggers是否匹配
                    val triggerMatched = rule.triggers.any { it matches event }
                    if (triggerMatched) {
                        // 检查conditions（若有）
                        val conditionMatched = if (rule.conditions.isEmpty()) {
                            true
                        } else {
                            // 根据conditionMode判断ALL/ANY
                        }
                        if (conditionMatched) {
                            rule.actions.forEach { onAction(it) }
                        }
                    }
                }
            }
        }
    }
}
```

**5.5 AlertService（告警执行）**

```kotlin
class AlertService(
    private val context: Context
) {
    fun execute(action: Action) {
        when (action) {
            is Action.Notification -> sendNotification(action.content)
            is Action.Flashlight -> toggleFlashlight(true, action.duration)
            is Action.PlaySound -> playAudio(action.files)
            is Action.CurlWget -> networkClient.request(action.url, action.method)
            is Action.SendSms -> smsManager.sendTextMessage(action.number, ...)
            is Action.DialPhone -> dialManager.dial(action.number)
            is Action.StopRecording -> cameraManager.stopRecording()
            is Action.Wait -> delay(action.seconds * 1000L)
            // 计时器操作
            is Action.TimerStart -> timerManager.start(action.name, action.duration)
            // 变量操作
            is Action.VarSet -> varManager.set(action.name, action.expression)
        }
    }
}
```


### 6. 权限处理策略

| 权限 | 申请时机 | 实现方式 |
|------|---------|---------|
| 摄像头 | 首次启动 | `rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission())` |
| 麦克风 | 首次启动 | 同上 |
| 相册 (Android 13+) | 首次启动 | `RequestMultiplePermissions()`（VIDEO + AUDIO） |
| 通知 (Android 13+) | 首次启动 | `RequestPermission()` |
| 动作传感器 | 启用加速度计监测时 | `RequestPermission()` |
| 位置 | 启用GPS水印时 | `RequestPermission()` |
| 短信 | 配置短信告警时 | `RequestPermission()` |
| 电话 | 配置电话告警时 | `RequestPermission()` |
| 悬浮窗 | 启用锁屏浮窗时 | `startActivity(Settings.ACTION_MANAGE_OVERLAY_PERMISSION)` |
| 电池优化白名单 | 首次启动引导 | `startActivity(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)` |

**权限状态管理**：使用`Accompanist Permissions`库，在Compose中声明式管理权限状态，权限未授予时相应UI控件自动禁用并显示引导。


### 7. 关键交互与数据流

```
用户点击"开始监测"
    ↓
MainActivity → ViewModel → MonitoringService.startMonitoring()
    ↓
CameraManager.start() → 预览显示 + ImageAnalysis开始
SensorManager.start() → 加速度计 + 麦克风开始
    ↓
FrameAnalyzer.analyze() 每帧/抽帧执行
    ↓ 检测到触发
RuleEngine.onTriggerEvent(event)
    ↓
AlertService.execute(action)
    ↓
通知 / 闪光灯 / 录音 / 录制开始...
    ↓
录制停止 → 保存到MediaStore → 写入Room（Session + Events）
    ↓
HistoryFragment 自动刷新（通过Room Flow订阅）
```


### 8. 性能与功耗优化要点

| 优化点 | 实现方式 |
|-------|---------|
| 抽帧策略 | 监测抽帧（默认1帧/次），录制抽帧（常态6，触发态1） |
| 人形检测 | 仅在画面变动超过阈值时启动ML Kit推理 |
| 唤醒锁 | 用户可选择关闭（仅录制时/总是/从不） |
| 黑色叠加层 | 减少OLED屏幕功耗 |
| 高温保护 | 读取`/sys/class/thermal/thermal_zone0/temp`，超过60℃自动降帧或提醒用户 |
| 前台服务 | 绑定通知，防止系统杀进程 |
| 后台保活 | 引导用户加入电池优化白名单 + 应用锁定（分厂商指引） |


### 9. 存储与文件管理

| 数据类型 | 存储方式 | 路径 |
|---------|---------|------|
| 配置 | DataStore（Preferences） | `/data/data/包名/preferences/` |
| 事件日志 | Room数据库 | `/data/data/包名/databases/` |
| 视频/音频 | MediaStore（Android 10+） | `Movies/SleepyMonitor/YYYY/MM/DD/` |
| .nomedia | 写入对应文件夹 | 用户启用隐私相册时写入 |
| 日志导出 | .zip文件 | 通过系统分享菜单发送 |


### 10. 开发阶段划分

| 阶段 | 任务 | 预计输出 |
|------|------|---------|
| P0 | 项目搭建 + 依赖注入 | 可编译的空项目 |
| P1 | DataStore配置读写 + 数据模型 | 配置存储模块 |
| P2 | CameraX预览 + 权限申请 | 能看到画面的预览界面 |
| P3 | 帧差法动作监测 | 控制台打印检测事件 |
| P4 | MediaRecorder录制 + MediaStore保存 | 能录制并保存视频 |
| P5 | 通知 + 闪光灯告警 | 告警功能 |
| P6 | 全局告警模式完整链路 | 从检测到告警到录制的完整闭环 |
| P7 | 设置界面全部实现 | 所有设置项可编辑 |
| P8 | 映射卡规则引擎 | 当-若-就 可配置多规则 |
| P9 | 历史记录列表 + 详情 | 浏览回放 |
| P10 | 实验性功能（RTMP/变量/计时器） | 扩展功能 |
| P11 | 调试模式 + 性能监控 | 诊断信息显示 |
| P12 | 全面测试 + 优化 | 可发布版本 |


### 11. 给AI生成代码的精准Prompt模板

**示例：P3阶段——实现帧差法动作监测**

```
在现有CameraX预览项目基础上，实现帧差法动作监测：

1. 在ImageAnalysis.Analyzer的analyze()方法中：
   - 将ImageProxy转换为Bitmap
   - 与上一帧Bitmap计算像素差异（使用`Bitmap.createScaledBitmap`缩放到32x32后逐像素比较）
   - 差异值 = 变化像素数 / 总像素数 * 100

2. 当差异值超过阈值（默认15%）时：
   - 通过LiveData/Flow发送动作事件：`MotionEvent(threshold = 15f, value = 23.5f)`

3. 在PreviewFragment中订阅该事件，收到时在控制台打印：
   "Motion detected: 23.5%"

4. 配置项：在AppConfig中增加：
   - motionThreshold: Float = 15f（检测灵敏度）
   - motionCooldownMs: Long = 1000（防抖，1秒内不重复触发）

5. 使用Kotlin协程，不要阻塞主线程。
```


这份技术规格书已经涵盖了全部核心功能的技术实现路径。如果你需要，我也可以将这份文档分割成多个阶段性的开发任务，直接作为Prompt输入给AI代码生成工具，确保每个阶段产出可运行、可测试的代码。