# Sleepy Monitor Change Log (curdev)

> author: lmc <lmc@sleepmonitor.android.local>
> branch: curdev

## 当前进度

lmc <lmc@sleepmonitor.android.local> curdev:
    **M0 完成**：Kotlin 2.3.21 + Compose BOM 2026.08.00 + M3 骨架。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1 完成**：CameraX 预览 + 权限申请 + `CameraManager` 抽象。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix1 完成**：录制/预览界面按 dev-describe 细化描述重构（左栏历史缩略图/16:9 画面/底部控制，右栏时间·位置·电量+权限警告/三录制按钮/提示）。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix2 完成**：药丸形三键开始/停止控件（左录制开关·中 Primary 综合开关·右监测开关，图标+文字在药丸外下方）；闪光灯三态（开/关/自动，torch 已接线）；右栏状态条（WiFi/蓝牙/电池）；录制后隐藏历史条与摄像头选择、设置→黑屏叠加层；引入 material-icons-extended。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix3 完成**：字号整体翻倍并收紧行距（lineHeight≈fontSize+2sp）；药丸左右次要元素改与药丸同色（surfaceVariant，融入背景）；药丸宽度=中心圆直径×3（左/中/右各占一倍，unit=68dp）；右栏加宽至 250dp。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix4 完成**：隐藏状态栏（WindowInsetsController）；纵向时间紧贴画面底部（RightPanel topPadding=0）；横向历史条居中+改图标、画面用 BoxWithConstraints 将上下留白压至 3/4；闪光灯去文字改下拉菜单（开/关/自动）；设置改图标；摄像头切换改为动态摄像头列表圆形按钮（等效缩放倍数文字、前置用翻转图标、未用=surface/正用=onSurface）；药丸下方标签字号减半（20→10sp）。CameraManager 新增 getCameraItems/bindCameraById（Camera2 焦距→等效焦距→缩放倍数）。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix5 完成**：横屏底部控件（闪光灯/摄像头/设置）对齐画面宽度、不再贴屏幕边侵入刘海，历史条左对齐；竖屏重构为"画面居中+两侧控件"（左:历史/闪光灯，右:设置/摄像头切换），画面不再占满屏宽；历史/闪光灯/设置统一 surface 圆形背景（CircleIconButton），使用中摄像头改用 primary；预览改 fillMaxSize 填充。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix6 完成**：两个窄边各留 1 控件宽刘海缓冲区（CONTROL=44dp）、预览固定 16:9、横屏左 1.2 控件宽(LONG_SIDE_MARGIN)+右侧 1 控件宽、竖屏两侧控件即缓冲区；删除"电量"二字；竖屏日期/时间/地点与 网络/蓝牙/电量图标/百分比 均单行；录制中改 RoundedCornerShape(50) 100% 圆角+加大内边距；竖屏录制时隐藏历史/摄像头切换、设置→黑屏叠加层图标；预览窗按 16:9 内切自适应（横竖一致）。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix7 完成**：预览改 `fillMaxSize` 填满容器（去除 16:9 内切留白），横屏不再有多余空白边框、竖屏不再上半黑；录制时长移入"录制中"右侧同一 Row。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix8 完成**：预览四周加 PREVIEW_MARGIN(12dp) 内边距（横竖屏统一缩小，竖屏边缘控件不再压到画面）；横屏移除上下刘海缓冲区（历史/底部控件贴近边缘）；录制后在预览角放 Videocam 图标（横屏左上/竖屏右上，标注状态+对齐边框）；"黑屏叠加层"文字改为 Smartphone 手机图标（active 时 primary）；CircleIconButton 增加 active 态。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix9 完成**：按 dev-describe 新版布局重排——预览改 `aspectRatio(16/9)`+`FIT_CENTER` 居中显示完整画面（完整/无遮挡/无裁切），移除预览上的图标遮挡；摄象机图标改放顶栏（横屏左上条、竖屏右上列）替代历史；状态栏药丸始终显示「正在录制」(红,100%圆角)+时长 或「未在录制」(灰)+锁定提示；顶部日期/时间单行、底部含经纬度+网络/蓝牙/电池+%；竖屏改为左(闪光灯/摄像头选择/设置-黑屏)、右(历史/摄象机图标)；字号整体下调。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix10 完成**：横屏预览窗 4:3、竖屏 3:4；竖屏侧栏加宽至 64dp 并改为上/中/下分布(SpaceBetween，右列顶对齐)；摄象机图标颜色与闪光灯统一(surface/onSurface，去 active 高亮)；去除"经纬度"字样只留数值；Manifest 锁定 `sensorLandscape`(依重力)。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix12 完成**：左侧整体/上半整体改为内容自适应——横屏移除权重、区块宽度=预览宽+16dp 并用弹性 Spacer 推 RightPanel 靠右；竖屏上半区块高度=预览宽×4/3、宽度=预览宽+两侧栏，剩余空间由上下加权 Spacer 均分，布局边界与内容贴合；闪光灯下拉菜单当前选中项文字使用 primary 强调色；CircleIconButton 支持自定义圆圈底色/前景，摄象机指示图标改为灰色圆底+白色图标。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix13 完成**：摄象机图标圆圈加深为 DarkGray；修正横屏左侧宽度公式——扣除顶栏56+底栏64的 chromeHeight 后再乘 4/3（此前多出约 120×4/3 的空白，正是"两侧各差4/3控件直径"的来源）；日期时间前增加一个空行(22dp)。⚠️ 事故记录：本轮误用 PowerShell GBK 编码读写导致文件中文损坏且不可逆（仓库无提交），已按修改历史全量重建 MonitorScreen.kt（含 fix9~fix13 全部特性）并通过编译。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix14 完成**：控件圆圈直径缩至 80%（CONTROL 44→35.2，CircleIconButton/CameraButton 及图标同步），侧栏 64→51.2、顶/底栏 56→44.8、64→51.2、刘海缓冲与左边距随 CONTROL 等比缩小——省出的空间自动增大预览窗（比例保持 4:3/3:4 不变）；右侧面板改为 `weight(1f)` 填满剩余宽度、竖屏下半部分改 `weight(1f)` 填满剩余高度，均贴合预览窗边缘；删除固定 RIGHT_PANEL_WIDTH(250)/height(200)。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix15 完成**：圆圈直径定为 32dp（修正上轮误做的 35.2）；两端刘海各 +3dp（CUTOUT_BUFFER=38、LONG_SIDE_MARGIN=45）；全部 dp 值整数化（侧栏51、顶栏44、底栏51、图标18），布局其余不变。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix16 完成**：控件圆圈直径缩至 25dp；图标增大至 20dp（CameraButton 同步）；定位并修复"圆圈超出预览窗两侧"根因——Material3 IconButton 默认 48dp 最小触摸目标使布局占位大于视觉圆圈，通过 `LocalMinimumInteractiveComponentSize provides 0.dp` 关闭本屏强制，布局边界=视觉边界。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix17 完成**（含用户手改 CONTROL/CUTOUT_BUFFER/LONG_SIDE_MARGIN=39dp）：药丸左右按钮改为独立开关——「录制」只切 recording、「监测」只切 monitoring，互不影响对方；四个状态文案合并为固定「录制」「监测」；中央按钮保留 开始(双开)/终止(全停)；关闭录制时仍清除黑屏叠加。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix18 完成**：经纬度真实显示落地——新增 `rememberCoordinates()`：框架 `LocationManager`（无 GMS 依赖）取 GPS/Network 的 lastKnown 立即回显，再 `requestSingleUpdate` 刷新一次，格式 `%.4f, %.4f`；无权限/无提供器时保持 "--"。初期目标「GPS定位」的显示部分完成（水印待录制管线）。requestSingleUpdate 已弃用但为兼容 API29 保留。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix19 完成**：修复"授权后仍显示--且系统记录零调用"——根因是取数挂在 LaunchedEffect(Unit) 仅在首组合时检查权限（当时未授权即永久跳过），且应用从未运行时请求过定位。修复：①定位权限加入首启 RequestMultiplePermissions 申请列表；②改由 Lifecycle ON_RESUME 观察者实时重查授权并驱动重取；③失败路径接入 Log.e(tag=SleepyMonitor) 便于 logcat 排查。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix20 完成（版本号保持不变）**："需要摄像头权限"字号 20→16sp 并去掉"以显示预览画面"；权限缺少警告改 100% 圆角胶囊；SM-LOC 定位诊断日志落盘到 `externalCacheDir`（`/storage/emulated/0/Android/data/cn.oarc.sleepymonitor/cache/`），文件名 `yyyyMMdd-HHmmss.log`（每进程启动新建、逐行追加时间戳+消息+异常栈），logcat 同步保留。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix21 完成**：日志定位根因——`enabled=[]`，即系统级「位置信息服务」总开关关闭（权限申请流程本身已验证通畅）。UI 改为：该状态显示橙色「定位服务未开启」（替代"--"），点击直接跳转系统位置设置页；开启后 ON_RESUME 自动重查并取位。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix22 完成**：定位关闭文案改为「系统定位服务未开启」并使用灰色（点击仍跳设置）；新 log 确认 enabled=[gps,network] 且 getCurrentLocation 已发出；状态行间距调整——WiFi/蓝牙成对靠紧、电池/百分比成对靠紧、两组间 10dp；网络图标动态化：Wi-Fi 传输用 Wifi 图标，蜂窝数据用 SignalCellularAlt。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix23 完成**：修复"--"不刷新的真根因——取位请求只发给第一个提供器（固定 GPS），室内 GPS 长时间无首修则永远无结果，而其他 App 用网络/融合定位秒得。现改为 lastKnown 取双提供器中最新的一条 + 对每个启用提供器并行发 getCurrentLocation/单次更新（首个到达者即显示）；状态行去掉全部间距；顺带修复电池百分比 Text 重复。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix24 完成**：坐标加 NSWE 半球标识（格式 `N39.9042 E116.4074`，负值自动 S/W）；权限检测写入日志——ON_RESUME 检查记录 fine/coarse 明细、取位开始时记录 granted/fine/coarse。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.1fix25 完成**：NSWE 移至数值末尾（`39.9042N 116.4074E`）；appicon.png(1024²) 中心裁切生成 5 档密度背景层（108/162/216/324/432）替换自适应图标 background，前景透明、移除旧 monochrome；新增 `checkedPermission()`——每一次单项权限检查均写入日志，ON_RESUME 全量扫描 6 项权限并刷新 cameraGranted/missingCount。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.2 完成（versionCode=2）**：历史记录界面骨架——新增 `HistoryScreen`（顶栏 返回/标题/搜索框切换/多选切换/更多菜单(筛选·排序占位)；双列 LazyVerticalGrid 卡片=缩略图占位+日期+位置+大小时长；长按进多选、点选高亮、多选底栏 删除(真实移除)/分享 占位）与 `HistoryDetailScreen` 框架（顶菜单、坐标行、16:9 视频占位、Slider 时间轴、⏪5s/播放暂停/倍速循环/⏩5s/全屏 控制条、事件 Chip 行、可点击事件列表联动时间轴）；模拟数据 6 条(HistoryRepository)；MonitorScreen 以 `AppScreen` 密封类 + BackHandler 实现三屏切换，横竖屏历史入口接通。全部使用模拟数据，无真实播放。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.2fix1 完成**：历史记录按 dev-describe 新版重写——列表页不锁旋转(FULL_USER 依重力)+显示状态栏(statusBarsPadding)、横屏 3 列/竖屏 2 列；详情页横竖双布局：竖屏=顶菜单→时间+位置→16:9 视频占位→时间轴→控制条→状态 Chip→事件列表(头部 排序/筛选 占位)；横屏=左侧视频+下方 时间/位置，右列=顶菜单/时间轴/控制条/Chip/事件列表；事件行点击联动时间轴；抽离 TopMenu/ControlsRow/ChipsRow/EventsSection 复用。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.2fix2 完成**：修复历史页三问题——①状态栏不显示/②不切竖屏：上轮遗漏了 screen 联动效果，现 `LaunchedEffect(screen)` 统一处理 requestedOrientation（预览=sensorLandscape、历史/详情=PORTRAIT）与状态栏 hide/show；③相机未释放：离开预览即 `release()`、返回时按 selectedCameraId 重绑（CameraManager 移除 released 单向闩锁，支持反复释放/重绑）；旧启动效果仅枚举镜头列表+补默认选择，绑定统一由 screen 效果负责。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.2fix3 完成**：多选模式按返回=退出多选（HistoryScreen 内 BackHandler 优先拦截）而非返回预览；坐标格式带逗号 `39.9042 N, 116.4074 E` 并缩小字号(13sp)；搜索框改为搜索图标下方 DropdownMenu 弹出、100% 圆角(50)、深色底；修复顶栏括号错配导致的 weight 作用域错误。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.2fix4 完成**：搜索弹窗右对齐（锚点近右缘自动内收）、DropdownMenu 外层容器 100% 圆角(shape=50)+深色 containerColor、空输入时显示占位文字「搜索...」（覆盖层，输入即消失）。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.2fix5 完成**：搜索面板脱离锚定菜单，改为顶栏下独立行内面板——右缘贴合屏幕缓冲区(39dp)、外层深色胶囊 50% 圆角、内层透明边框输入框同 50% 圆角（内外一致）；空输入占位「搜索...」保留。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.2fix6 完成**：修复搜索入口丢失——顶栏补回搜索切换按钮（激活时 primary 高亮），点击开/关下方独立搜索面板。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.2fix7 完成**：搜索面板紧凑化——左右留白 39→8dp 占满宽度、高度降至 36dp 胶囊（BasicTextField 替代 OutlinedTextField）；展开/收起加过渡动画（expandVertically/shrinkVertically+fadeIn/fadeOut 180ms）；有输入时显示圆形清除按钮。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.2fix8 完成**：「搜索...」占位文字改为左对齐——BasicTextField 与占位文字叠加布局（Box 叠加），占位固定在文本起始位置，不再被空输入框挤到右端。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.3 完成（versionCode=3）**：设置界面框架——新增 `data/SettingsRepository.kt`（DataStore Preferences，AppSettings 13 字段 + 类型化 setter）与 `ui/settings/SettingsScreen.kt`（大标题+帮助入口、M3 搜索框过滤分组、灰字 Android 限制提示、8 个一级分组行→二级框架页；系统权限组显示 已授权/未授权 状态并跳应用详情；深色模式行点击循环 auto/light/dark 并持久化）；MonitorScreen 接入 AppScreen.Settings（强制竖屏+显示状态栏+释放相机），预览两处设置按钮接通。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.3 完成（versionCode=10）**：设置界面框架——新增 `data/SettingsRepository.kt`（DataStore Preferences，AppSettings 13 字段 + 类型化 setter）与 `ui/settings/SettingsScreen.kt`（大标题+帮助入口、M3 搜索框过滤分组、灰字 Android 限制提示、8 个一级分组行→二级框架页；系统权限组显示 已授权/未授权 状态并跳应用详情；深色模式行点击循环 auto/light/dark 并持久化）；MonitorScreen 接入 AppScreen.Settings（强制竖屏+显示状态栏+释放相机），预览两处设置按钮接通。**深色模式联动背景色落地**：MonitorScreen 收集 darkMode 并以 `SleepyMonitorTheme(darkTheme=...)` 包裹全部屏幕（预览/历史/详情/设置均随主题切换 surface/onSurface 颜色）。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.3fix1 完成**：设置页 M3 风格重构——每个设置项为统一「圆形图标+文字」色块行（surfaceContainerLow 圆角块 + primaryContainer 图标圆），分组容器圆角化；搜索框 leadingIcon 内边距修正（不再贴左缘）；通用与界面设置组全控件落地：语言/深色模式/生物识别/接入电源提示/使用唤醒锁 下拉菜单、黑色遮罩 Switch、其余 Chevron 占位；深色模式设置真正联动全局主题背景色。
lmc <lmc@sleepmonitor.android.local> curdev:
    **master分支构建通过**：`local.properties` 已补入 master worktree（sdk.dir=H:/Library/Android/Sdk），assembleDebug 通过。设置页全部控件已就位。
lmc <lmc@sleepmonitor.android.local> curdev:
    **下一步 = v0.0.4**：录制功能——CameraX VideoCapture + MediaStore 保存 + 录制开关接线。
lmc <lmc@sleepmonitor.android.local> curdev:
    **多镜头说明**：设备仅上报正面+背面广角两个 CameraX 逻辑摄像头属正常现象——多数机型将多个物理镜头合成一个逻辑 multi-camera id，物理镜头需经 Camera2 physicalId 枚举（归入 v1.0.1 多镜头切换）。
lmc <lmc@sleepmonitor.android.local> curdev:
    **下一步 = v0.0.3**：设置界面框架（DataStore 配置存储 + 一级菜单）。
lmc <lmc@sleepmonitor.android.local> curdev:
    **分支专属配置 完成**：applicationId 改为 `cn.oarc.dev.smcur`（namespace 与源码包路径不动，仅本分支使用、不合入）；录制界面右栏年月日时分秒上方换行处新增「CUR-DEV测试版本0.1.0」标识行（新增 rememberVersionName() 读取 versionName，样式同 ELY-DEV：白 60% 透明度 12sp）。已复制 local.properties 并通过 `:app:compileDebugKotlin` 编译验证。
lmc <lmc@sleepmonitor.android.local> curdev:
    **分支内markdown移除 完成**：`git rm -r markdown` 并提交 e69aa19（17 文件），文档/日志统一使用根目录 markdown；无代码引用 html 资源，编译不受影响。
lmc <lmc@sleepmonitor.android.local> curdev:
    **保存提示改Toast 完成**：录制结束后右栏「未在录制」旁不再显示"已保存…"文字（恢复默认灰字提示、去除 Finished 绿色高亮），改为 Toast 弹出「已保存 大小 · Movies/SleepyMonitor」（LENGTH_LONG）。assembleDebug 已重新构建。
lmc <lmc@sleepmonitor.android.local> curdev:
    **App名称改为smcur 完成**：strings.xml `app_name` → `smcur`（分支专属，不合入），assembleDebug 验证通过。
lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.2.0 完成（versionCode=13，跳过 v0.1.1）**：监测触发核心——新增 `monitor/` 包：`TriggerEvent.kt`（TriggerTypes/TriggerEvent/TriggerSource 接口，预留 v2.0.x/v3.0.x 触发组件）、`MonitorBus.kt`（MonitorState 状态流 + 事件 SharedFlow 契约）、`FrameDiffAnalyzer.kt`（ImageAnalysis.Analyzer：32×32 灰度帧差→变化像素占比%，阈值默认15%、防抖冷却默认1000ms、抽帧每X帧取1帧且0=不监测、STRATEGY_KEEP_ONLY_LATEST 单线程执行器）、`MonitoringService.kt`（前台服务骨架：camera 类型 startForeground、双通知渠道 status/alerts、采集事件→HIGH 优先级触发通知「检测到画面变动 X%」）。CameraManager 集成 ImageAnalysis 用例（setAnalyzer 幂等挂载/延迟卸载，录制中不重绑避免打断录制；onStartBoth 先挂分析器再开录规避重绑竞态）；AppSettings 新增 monitorFrameSkip(1)/motionThreshold(15f)/motionCooldownMs(1000)；REQUIRED_PERMISSIONS 加入 POST_NOTIFICATIONS；Manifest 注册服务。assembleDebug 通过。

lmc <lmc@sleepmonitor.android.local> curdev:
    **v0.0.3fix2 设置页M3重构完成**：每个设置项为统一圆形图标+文字色块行；通用组 ToggleGroup(深色模式/生物识别/电源提示/唤醒锁)+Switch(黑色遮罩+法律责任小字)+Dropdown(语言/锁屏行为)；录制组 文件存储位置→文件、文件命名方式/分片/最长录制时间 整行输入框；权限组 绿/红胶囊徽章；关于页 去除所有Chevron+版本号小字第二行；实验性设置 rtmp推流与自动化相关独立容器+调试模式入口。