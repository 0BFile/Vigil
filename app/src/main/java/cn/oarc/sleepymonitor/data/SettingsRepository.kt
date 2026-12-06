package cn.oarc.sleepymonitor.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import cn.oarc.sleepymonitor.utils.MonitorArea
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.map

private val Context.dataStore by preferencesDataStore(name = "settings")

private object Keys {
    val LANGUAGE = stringPreferencesKey("language")
    val DARK_MODE = stringPreferencesKey("dark_mode")
    val BLACK_OVERLAY = booleanPreferencesKey("black_overlay")
    val BIOMETRIC = stringPreferencesKey("biometric")
    val POWER_PROMPT = stringPreferencesKey("power_prompt")
    val WAKE_LOCK = stringPreferencesKey("wake_lock")
    val LOCK_BEHAVIOR = stringPreferencesKey("lock_behavior")
    val CAMERA_ENABLED = booleanPreferencesKey("camera_enabled")
    val RESOLUTION = stringPreferencesKey("resolution")
    val DEFAULT_CAMERA = stringPreferencesKey("default_camera")
    val FPS_MIN = intPreferencesKey("fps_min")
    val FPS_MAX = intPreferencesKey("fps_max")
    val AUDIO_ENABLED = booleanPreferencesKey("audio_enabled")
    val AUDIO_SAMPLE_RATE = intPreferencesKey("audio_sample_rate")
    val ALERT_MODE = stringPreferencesKey("alert_mode")
    val ADVANCED_ENABLED = booleanPreferencesKey("advanced_enabled")
    val DEBUG_START = booleanPreferencesKey("debug_start")
    val HIDE_GALLERY = booleanPreferencesKey("hide_gallery")
    val VIDEO_STORAGE_PATH = stringPreferencesKey("video_storage_path")
    val NAMING_PATTERN = stringPreferencesKey("naming_pattern")
    val SEGMENT_MINUTES = intPreferencesKey("segment_minutes")
    val MAX_RECORD_MINUTES = intPreferencesKey("max_record_minutes")
    val LOCATION_INTERVAL_MIN = intPreferencesKey("location_interval_min")
    val WATERMARK = stringPreferencesKey("watermark")
    val EVENT_LOG_ENABLED = booleanPreferencesKey("event_log_enabled")
    val FRAME_SKIP_NORMAL = intPreferencesKey("frame_skip_normal")
    val MONITOR_RESOLUTION = stringPreferencesKey("monitor_resolution")
    val MONITOR_FRAME_SKIP = intPreferencesKey("monitor_frame_skip")
    val MONITOR_AREA = stringPreferencesKey("monitor_area")
    val CURL_ENABLED = booleanPreferencesKey("curl_enabled")
    val CURL_URL = stringPreferencesKey("curl_url")
    val CURL_KEEPALIVE = stringPreferencesKey("curl_keepalive")
    val RECORD_RESOLUTION = stringPreferencesKey("record_resolution")
    val FRAME_SKIP_TRIGGER = intPreferencesKey("frame_skip_trigger")
    val RTMP_ENABLED = booleanPreferencesKey("rtmp_enabled")
    val RTMP_URL = stringPreferencesKey("rtmp_url")
    val TIMERS_ENABLED = booleanPreferencesKey("timers_enabled")
    val VARIABLES_ENABLED = booleanPreferencesKey("variables_enabled")
    val FOLDER_PER_START = booleanPreferencesKey("folder_per_start")
    val SEPARATE_AV = booleanPreferencesKey("separate_av")
    val AUDIO_STORAGE_PATH = stringPreferencesKey("audio_storage_path")
    val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
    val ALERT_TRIGGERS = stringSetPreferencesKey("alert_triggers")
    val ALERT_ACTIONS = stringSetPreferencesKey("alert_actions")
    val ALARM_MODE = stringPreferencesKey("alarm_mode")
    val MAPPING_CARDS = stringPreferencesKey("mapping_cards")
    val CONFIG_SETS = stringPreferencesKey("config_sets")
    val ACTIVE_CONFIG_SET = stringPreferencesKey("active_config_set")
    val CONFIG_SET_AUTO_SAVE = booleanPreferencesKey("config_set_auto_save")
    val SMS_NUMBER = stringPreferencesKey("sms_number")
    val ALERT_WAIT_SECONDS = intPreferencesKey("alert_wait_seconds")
    val PING_ENABLED = booleanPreferencesKey("ping_enabled")
    val PING_HOST = stringPreferencesKey("ping_host")
    val PING_INTERVAL = intPreferencesKey("ping_interval_sec")
    val PING_FAIL_COUNT = intPreferencesKey("ping_fail_count")
    val BATTERY_LOW = intPreferencesKey("battery_low")
    val BATTERY_HIGH = intPreferencesKey("battery_high")
    val RECORD_DURATION_MIN = intPreferencesKey("record_duration_min")
    val HIGH_TEMP_REDUCE = booleanPreferencesKey("high_temp_reduce")
    val DIAG_ENABLED = booleanPreferencesKey("diag_enabled")
    val LEGACY_EVENT_COMPAT = booleanPreferencesKey("legacy_event_compat")
    val RECORD_MODE = stringPreferencesKey("record_mode")
    val EVENT_ONLY_LOG = booleanPreferencesKey("event_only_log")
    val MOTION_SENS = intPreferencesKey("motion_sens")
    val MOTION_DUR = intPreferencesKey("motion_dur_ms")
    val HUMAN_SENS = intPreferencesKey("human_sens")
    val HUMAN_DUR = intPreferencesKey("human_dur_ms")
    val AUDIO_SENS = intPreferencesKey("audio_sens_db")
    val AUDIO_DUR = intPreferencesKey("audio_dur_ms")
    val ACCEL_SENS = intPreferencesKey("accel_sens")
    val ACCEL_DUR = intPreferencesKey("accel_dur_ms")
    val FLASH_TIMES = intPreferencesKey("flash_times")
    val DIAG_LOG_ENABLED = booleanPreferencesKey("diag_log_enabled")
    val NOTIFICATION_CONTENT = stringPreferencesKey("notification_content")
    val SOUND_FILES = stringSetPreferencesKey("sound_files")
    val SOUND_SELECTED = stringPreferencesKey("sound_selected")
    val RING_SELECTED = stringPreferencesKey("ring_selected")
    val LAST_ROUTE = stringPreferencesKey("last_route")
    val LEAVE_BEHAVIOR = stringPreferencesKey("leave_behavior")
    val OVERLAY_MODE = stringPreferencesKey("overlay_mode")
    val STORE_VIDEO = booleanPreferencesKey("store_video")
    val STORE_AUDIO = booleanPreferencesKey("store_audio")
val SIZE_SPLIT_ENABLED = booleanPreferencesKey("size_split_enabled")
val NOTIFY_MISSING_PERM = booleanPreferencesKey("notify_missing_perm")
val SPLIT_SIZE_MB = intPreferencesKey("split_size_mb")
    val LOOP_GB = intPreferencesKey("loop_gb")
    val SMB_ENABLED = booleanPreferencesKey("smb_enabled")
    val SMB_PATH = stringPreferencesKey("smb_path")
    val SMB_USER = stringPreferencesKey("smb_user")
    val SMB_PASSWORD = stringPreferencesKey("smb_password")
    val SMB_DOMAIN = stringPreferencesKey("smb_domain")

    // 播放设置
    val EVENT_TIME_FORMAT = stringPreferencesKey("event_time_format")
    val EVENT_SHOW_DATE = booleanPreferencesKey("event_show_date")
    val SHOW_EVENT_TYPE_ICON = booleanPreferencesKey("show_event_type_icon")
    val SHOW_EVENT_RANGES_ON_BAR = booleanPreferencesKey("show_event_ranges_on_bar")
    val TOP_SHOW_DATE = booleanPreferencesKey("top_show_date")
    val TOP_SHOW_LOCATION = booleanPreferencesKey("top_show_location")
    val TOP_SHOW_FPS = booleanPreferencesKey("top_show_fps")
    val DEFAULT_SPEED = stringPreferencesKey("default_speed")
    val AUTO_PLAY = booleanPreferencesKey("auto_play")
    val LOOP_PLAYBACK = booleanPreferencesKey("loop_playback")
    val REMEMBER_POSITION = booleanPreferencesKey("remember_position")
    val DEFAULT_MUTED = booleanPreferencesKey("default_muted")
    val SEEK_STEP = intPreferencesKey("seek_step_sec")
    val PLAYBACK_POSITIONS = stringPreferencesKey("playback_positions")
    val TRIGGER_FPS_SWITCH = booleanPreferencesKey("trigger_fps_switch")
    val TRIGGER_HOLD_SECONDS = intPreferencesKey("trigger_hold_seconds")
}

data class AppSettings(
    val language: String = "system",
    val darkMode: String = "auto",
    val blackOverlay: Boolean = false,
    val biometric: String = "never",
    val powerPrompt: String = "app_start",
    val wakeLock: String = "recording",
    val lockBehavior: String = "background",
    val cameraEnabled: Boolean = true,
    val resolution: String = "1080p",
    val defaultCamera: String = "back",
    val fpsMin: Int = 30,
    val fpsMax: Int = 30,
    val audioEnabled: Boolean = true,
    val audioSampleRate: Int = 44100,
    val alertMode: String = "global",
    val advancedEnabled: Boolean = false,
    val debugStart: Boolean = false,
    val hideGallery: Boolean = false,
    val videoStoragePath: String = "",
    val namingPattern: String = "yyyyMMdd_HHmm",
    val segmentMinutes: Int = 0,
    val maxRecordMinutes: Int = 0,
    /** 记录位置间隔（分钟）；0 表示仅记录开始时的位置 */
    val locationIntervalMin: Int = 0,
    val watermark: String = "none",
    val eventLogEnabled: Boolean = true,
    val frameSkipNormal: Int = 6,
    val monitorResolution: String = "full",
    val monitorFrameSkip: Int = 1,
    val monitorArea: MonitorArea = MonitorArea.Full,
    val curlEnabled: Boolean = false,
    val curlUrl: String = "",
    val curlKeepalive: String = "",
    val recordResolution: String = "same",
    val frameSkipTrigger: Int = 1,
    val rtmpEnabled: Boolean = false,
    val rtmpUrl: String = "",
    val timersEnabled: Boolean = false,
    val variablesEnabled: Boolean = false,
    val folderPerStart: Boolean = false,
    val separateAV: Boolean = false,
    val audioStoragePath: String = "",
    val onboardingDone: Boolean = false,
    val alertTriggers: Set<String> = setOf("motion", "human", "audio"),
    val alertActions: Set<String> = setOf("notification", "flashlight"),
    val alarmMode: String = "global",
    val mappingCards: String = "",
    val configSets: String = "",
    val activeConfigSet: String = "",
    val configSetAutoSave: Boolean = false,
    val smsNumber: String = "",
    val alertWaitSeconds: Int = 5,
    val pingEnabled: Boolean = false,
    val pingHost: String = "",
    val pingIntervalSec: Int = 30,
    val pingFailCount: Int = 3,
    val batteryLowPercent: Int = 20,
    val batteryHighPercent: Int = 90,
    val recordDurationMin: Int = 0,
    val highTempReduce: Boolean = true,
    val diagEnabled: Boolean = false,
    val legacyEventCompat: Boolean = false,
    val recordMode: String = "all",
    val eventOnlyLog: Boolean = false,
    val motionSens: Int = 15,
    val motionDurMs: Int = 800,
    val humanSens: Int = 4,
    val humanDurMs: Int = 0,
    val audioSens: Int = 75,
    val audioDurMs: Int = 1000,
    val accelSens: Int = 3,
    val accelDurMs: Int = 1000,
    val flashTimes: Int = 3,
    val diagLogEnabled: Boolean = true,
    val notificationContent: String = "",
    val soundFiles: Set<String> = emptySet(),
    val soundSelected: String = "",
    val ringSelected: String = "",
    val lastRoute: String = "p",
    val leaveBehavior: String = "overlay",
    val overlayMode: String = "off",
    val storeVideo: Boolean = true,
    val storeAudio: Boolean = true,
    val sizeSplitEnabled: Boolean = false,
    val splitSizeMb: Int = 2048,
    val loopGb: Int = 0,
    val smbEnabled: Boolean = false,
    val smbPath: String = "",
    val smbUser: String = "",
    val smbPassword: String = "",
    val smbDomain: String = "",
    val notifyMissingPerm: Boolean = true,

    // 播放设置
    val eventTimeFormat: String = "relative",
    val eventShowDate: Boolean = false,
    val showEventTypeIcon: Boolean = true,
    val showEventRangesOnBar: Boolean = false,
    val topShowDate: Boolean = true,
    val topShowLocation: Boolean = true,
    val topShowFps: Boolean = true,
    val defaultSpeed: String = "1.0",
    val autoPlay: Boolean = false,
    val loopPlayback: Boolean = false,
    val rememberPosition: Boolean = false,
    val defaultMuted: Boolean = false,
    val seekStepSec: Int = 5,
    val playbackPositions: String = "",
    /** 触发窗口内切换录制帧率（会结束当前片段，默认关闭） */
    val triggerFpsSwitch: Boolean = false,
    /** 触发结束后保持「触发时抽帧」的秒数，默认 10；必须为正整数 */
    val triggerHoldSeconds: Int = 10,
)

class SettingsRepository(private val context: Context) {

    val settings: Flow<AppSettings> = context.dataStore.data.map { p ->
        AppSettings(
            language = p[Keys.LANGUAGE] ?: "system",
            darkMode = p[Keys.DARK_MODE] ?: "auto",
            blackOverlay = p[Keys.BLACK_OVERLAY] ?: false,
            biometric = p[Keys.BIOMETRIC] ?: "never",
            powerPrompt = p[Keys.POWER_PROMPT] ?: "app_start",
            wakeLock = p[Keys.WAKE_LOCK] ?: "recording",
            lockBehavior = p[Keys.LOCK_BEHAVIOR] ?: "background",
            cameraEnabled = p[Keys.CAMERA_ENABLED] ?: true,
            resolution = p[Keys.RESOLUTION] ?: "1080p",
            defaultCamera = p[Keys.DEFAULT_CAMERA] ?: "back",
            // 历史版本可能存过 >30 的值，统一收敛到录制上限内
            fpsMin = (p[Keys.FPS_MIN] ?: 30).coerceIn(1, 30),
            fpsMax = (p[Keys.FPS_MAX] ?: 30).coerceIn(1, 30),
            audioEnabled = p[Keys.AUDIO_ENABLED] ?: true,
            audioSampleRate = p[Keys.AUDIO_SAMPLE_RATE] ?: 44100,
            alertMode = p[Keys.ALERT_MODE] ?: "global",
            advancedEnabled = p[Keys.ADVANCED_ENABLED] ?: false,
            debugStart = p[Keys.DEBUG_START] ?: false,
            hideGallery = p[Keys.HIDE_GALLERY] ?: false,
            videoStoragePath = p[Keys.VIDEO_STORAGE_PATH] ?: "",
            namingPattern = (p[Keys.NAMING_PATTERN] ?: "yyyyMMdd_HHmm").removeSuffix(".type"),
            segmentMinutes = p[Keys.SEGMENT_MINUTES] ?: 0,
            maxRecordMinutes = p[Keys.MAX_RECORD_MINUTES] ?: 0,
            locationIntervalMin = (p[Keys.LOCATION_INTERVAL_MIN] ?: 0).coerceAtLeast(0),
            watermark = p[Keys.WATERMARK] ?: "none",
            eventLogEnabled = p[Keys.EVENT_LOG_ENABLED] ?: true,
            frameSkipNormal = p[Keys.FRAME_SKIP_NORMAL] ?: 6,
            monitorResolution = p[Keys.MONITOR_RESOLUTION] ?: "full",
            monitorFrameSkip = p[Keys.MONITOR_FRAME_SKIP] ?: 1,
            monitorArea = MonitorArea.decode(p[Keys.MONITOR_AREA]),
            curlEnabled = p[Keys.CURL_ENABLED] ?: false,
            curlUrl = p[Keys.CURL_URL] ?: "",
            curlKeepalive = p[Keys.CURL_KEEPALIVE] ?: "",
            recordResolution = p[Keys.RECORD_RESOLUTION] ?: "same",
            frameSkipTrigger = p[Keys.FRAME_SKIP_TRIGGER] ?: 1,
            rtmpEnabled = p[Keys.RTMP_ENABLED] ?: false,
            rtmpUrl = p[Keys.RTMP_URL] ?: "",
            timersEnabled = p[Keys.TIMERS_ENABLED] ?: false,
            variablesEnabled = p[Keys.VARIABLES_ENABLED] ?: false,
            folderPerStart = p[Keys.FOLDER_PER_START] ?: false,
            separateAV = p[Keys.SEPARATE_AV] ?: false,
            audioStoragePath = p[Keys.AUDIO_STORAGE_PATH] ?: "",
            onboardingDone = p[Keys.ONBOARDING_DONE] ?: false,
            alertTriggers = p[Keys.ALERT_TRIGGERS] ?: setOf("motion", "human", "audio"),
            alertActions = (p[Keys.ALERT_ACTIONS] ?: setOf("notification", "flashlight"))
                .map { if (it == "sound") "sound_record" else it }
                .toSet(),
            alarmMode = p[Keys.ALARM_MODE] ?: "global",
        mappingCards = p[Keys.MAPPING_CARDS] ?: "",
        configSets = p[Keys.CONFIG_SETS] ?: "",
        activeConfigSet = p[Keys.ACTIVE_CONFIG_SET] ?: "",
        configSetAutoSave = p[Keys.CONFIG_SET_AUTO_SAVE] ?: false,
        smsNumber = p[Keys.SMS_NUMBER] ?: "",
        alertWaitSeconds = p[Keys.ALERT_WAIT_SECONDS] ?: 5,
        pingEnabled = p[Keys.PING_ENABLED] ?: false,
        pingHost = p[Keys.PING_HOST] ?: "",
        pingIntervalSec = p[Keys.PING_INTERVAL] ?: 30,
        pingFailCount = p[Keys.PING_FAIL_COUNT] ?: 3,
        batteryLowPercent = p[Keys.BATTERY_LOW] ?: 20,
        batteryHighPercent = p[Keys.BATTERY_HIGH] ?: 90,
        recordDurationMin = p[Keys.RECORD_DURATION_MIN] ?: 0,
        highTempReduce = p[Keys.HIGH_TEMP_REDUCE] ?: true,
        diagEnabled = p[Keys.DIAG_ENABLED] ?: false,
            legacyEventCompat = p[Keys.LEGACY_EVENT_COMPAT] ?: false,
            recordMode = p[Keys.RECORD_MODE] ?: "all",
            eventOnlyLog = p[Keys.EVENT_ONLY_LOG] ?: false,
            motionSens = p[Keys.MOTION_SENS] ?: 15,
            motionDurMs = p[Keys.MOTION_DUR] ?: 800,
            humanSens = p[Keys.HUMAN_SENS] ?: 4,
            humanDurMs = p[Keys.HUMAN_DUR] ?: 0,
            audioSens = p[Keys.AUDIO_SENS] ?: 75,
            audioDurMs = p[Keys.AUDIO_DUR] ?: 1000,
            accelSens = p[Keys.ACCEL_SENS] ?: 3,
            accelDurMs = p[Keys.ACCEL_DUR] ?: 1000,
            flashTimes = p[Keys.FLASH_TIMES] ?: 3,
            diagLogEnabled = p[Keys.DIAG_LOG_ENABLED] ?: true,
            notificationContent = p[Keys.NOTIFICATION_CONTENT] ?: "",
            soundFiles = p[Keys.SOUND_FILES] ?: emptySet(),
            soundSelected = p[Keys.SOUND_SELECTED] ?: "",
            ringSelected = p[Keys.RING_SELECTED] ?: "",
            lastRoute = p[Keys.LAST_ROUTE] ?: "p",
            leaveBehavior = p[Keys.LEAVE_BEHAVIOR] ?: "overlay",
            overlayMode = p[Keys.OVERLAY_MODE] ?: "off",
            storeVideo = p[Keys.STORE_VIDEO] ?: true,
            storeAudio = p[Keys.STORE_AUDIO] ?: true,
            sizeSplitEnabled = p[Keys.SIZE_SPLIT_ENABLED] ?: false,
splitSizeMb = p[Keys.SPLIT_SIZE_MB] ?: 2048,
        loopGb = p[Keys.LOOP_GB] ?: 0,
        smbEnabled = p[Keys.SMB_ENABLED] ?: false,
        smbPath = p[Keys.SMB_PATH] ?: "",
        smbUser = p[Keys.SMB_USER] ?: "",
        smbPassword = p[Keys.SMB_PASSWORD] ?: "",
        smbDomain = p[Keys.SMB_DOMAIN] ?: "",
            notifyMissingPerm = p[Keys.NOTIFY_MISSING_PERM] ?: true,
            eventTimeFormat = p[Keys.EVENT_TIME_FORMAT] ?: "relative",
            eventShowDate = p[Keys.EVENT_SHOW_DATE] ?: false,
            showEventTypeIcon = p[Keys.SHOW_EVENT_TYPE_ICON] ?: true,
            showEventRangesOnBar = p[Keys.SHOW_EVENT_RANGES_ON_BAR] ?: false,
            topShowDate = p[Keys.TOP_SHOW_DATE] ?: true,
            topShowLocation = p[Keys.TOP_SHOW_LOCATION] ?: true,
            topShowFps = p[Keys.TOP_SHOW_FPS] ?: true,
            defaultSpeed = p[Keys.DEFAULT_SPEED] ?: "1.0",
            autoPlay = p[Keys.AUTO_PLAY] ?: false,
            loopPlayback = p[Keys.LOOP_PLAYBACK] ?: false,
            rememberPosition = p[Keys.REMEMBER_POSITION] ?: false,
            defaultMuted = p[Keys.DEFAULT_MUTED] ?: false,
            seekStepSec = (p[Keys.SEEK_STEP] ?: 5).coerceIn(1, 60),
            playbackPositions = p[Keys.PLAYBACK_POSITIONS] ?: "",
            triggerFpsSwitch = p[Keys.TRIGGER_FPS_SWITCH] ?: false,
            triggerHoldSeconds = (p[Keys.TRIGGER_HOLD_SECONDS] ?: 10).coerceAtLeast(1),
        )
    }

    suspend fun setLanguage(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.LANGUAGE] = v }
    }

    suspend fun setDarkMode(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.DARK_MODE] = v }
    }

    suspend fun setBlackOverlay(v: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.BLACK_OVERLAY] = v }
    }

    suspend fun setBiometric(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.BIOMETRIC] = v }
    }

    suspend fun setPowerPrompt(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.POWER_PROMPT] = v }
    }

    suspend fun setWakeLock(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.WAKE_LOCK] = v }
    }

    suspend fun setLockBehavior(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.LOCK_BEHAVIOR] = v }
    }

    suspend fun setCameraEnabled(v: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.CAMERA_ENABLED] = v }
    }

    suspend fun setResolution(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.RESOLUTION] = v }
    }

    suspend fun setDefaultCamera(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.DEFAULT_CAMERA] = v }
    }

    suspend fun setFpsRange(min: Int, max: Int) {
        val hi = max.coerceIn(1, 30)
        val lo = min.coerceIn(1, hi)
        context.dataStore.edit { prefs ->
            prefs[Keys.FPS_MIN] = lo
            prefs[Keys.FPS_MAX] = hi
        }
    }

    suspend fun setTriggerFpsSwitch(v: Boolean) {
        context.dataStore.edit { it[Keys.TRIGGER_FPS_SWITCH] = v }
    }

    suspend fun setTriggerHoldSeconds(v: Int) {
        context.dataStore.edit { it[Keys.TRIGGER_HOLD_SECONDS] = v.coerceAtLeast(1) }
    }

    suspend fun setEventTimeFormat(v: String) {
        context.dataStore.edit { it[Keys.EVENT_TIME_FORMAT] = v }
    }

    suspend fun setEventShowDate(v: Boolean) {
        context.dataStore.edit { it[Keys.EVENT_SHOW_DATE] = v }
    }

    suspend fun setShowEventTypeIcon(v: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_EVENT_TYPE_ICON] = v }
    }

    suspend fun setShowEventRangesOnBar(v: Boolean) {
        context.dataStore.edit { it[Keys.SHOW_EVENT_RANGES_ON_BAR] = v }
    }

    suspend fun setTopShowDate(v: Boolean) {
        context.dataStore.edit { it[Keys.TOP_SHOW_DATE] = v }
    }

    suspend fun setTopShowLocation(v: Boolean) {
        context.dataStore.edit { it[Keys.TOP_SHOW_LOCATION] = v }
    }

    suspend fun setTopShowFps(v: Boolean) {
        context.dataStore.edit { it[Keys.TOP_SHOW_FPS] = v }
    }

    suspend fun setDefaultSpeed(v: String) {
        context.dataStore.edit { it[Keys.DEFAULT_SPEED] = v }
    }

    suspend fun setAutoPlay(v: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_PLAY] = v }
    }

    suspend fun setLoopPlayback(v: Boolean) {
        context.dataStore.edit { it[Keys.LOOP_PLAYBACK] = v }
    }

    suspend fun setRememberPosition(v: Boolean) {
        context.dataStore.edit { it[Keys.REMEMBER_POSITION] = v }
    }

    suspend fun setDefaultMuted(v: Boolean) {
        context.dataStore.edit { it[Keys.DEFAULT_MUTED] = v }
    }

    suspend fun setSeekStepSec(v: Int) {
        context.dataStore.edit { it[Keys.SEEK_STEP] = v.coerceIn(1, 60) }
    }

    /** 记录某条历史记录的播放位置（秒） */
    suspend fun savePlaybackPosition(id: Long, sec: Int) {
        context.dataStore.edit { prefs ->
            val map = runCatching {
                org.json.JSONObject(prefs[Keys.PLAYBACK_POSITIONS] ?: "{}")
            }.getOrElse { org.json.JSONObject() }
            map.put(id.toString(), sec.coerceAtLeast(0))
            // 最多保留 200 条，避免无限增长
            if (map.length() > 200) {
                val keys = map.keys().asSequence().toList()
                keys.take(map.length() - 200).forEach { map.remove(it) }
            }
            prefs[Keys.PLAYBACK_POSITIONS] = map.toString()
        }
    }

    suspend fun setAudioEnabled(v: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.AUDIO_ENABLED] = v }
    }

    suspend fun setAudioSampleRate(v: Int) {
        context.dataStore.edit { prefs -> prefs[Keys.AUDIO_SAMPLE_RATE] = v }
    }

    suspend fun setAlertMode(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.ALERT_MODE] = v }
    }

    suspend fun setAdvancedEnabled(v: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.ADVANCED_ENABLED] = v }
    }

    suspend fun setDebugStart(v: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.DEBUG_START] = v }
    }

    suspend fun setHideGallery(v: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.HIDE_GALLERY] = v }
    }

    suspend fun setVideoStoragePath(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.VIDEO_STORAGE_PATH] = v }
    }

    suspend fun setNamingPattern(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.NAMING_PATTERN] = v }
    }

    suspend fun setSegmentMinutes(v: Int) {
        context.dataStore.edit { prefs -> prefs[Keys.SEGMENT_MINUTES] = v }
    }

    suspend fun setMaxRecordMinutes(v: Int) {
        context.dataStore.edit { prefs -> prefs[Keys.MAX_RECORD_MINUTES] = v }
    }

    suspend fun setLocationIntervalMin(v: Int) {
        context.dataStore.edit { prefs -> prefs[Keys.LOCATION_INTERVAL_MIN] = v.coerceAtLeast(0) }
    }

    suspend fun setWatermark(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.WATERMARK] = v }
    }

    suspend fun setEventLogEnabled(v: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.EVENT_LOG_ENABLED] = v }
    }

    suspend fun setFrameSkipNormal(v: Int) {
        context.dataStore.edit { prefs -> prefs[Keys.FRAME_SKIP_NORMAL] = v }
    }

    suspend fun setMonitorResolution(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.MONITOR_RESOLUTION] = v }
    }

    suspend fun setMonitorFrameSkip(v: Int) {
        context.dataStore.edit { prefs -> prefs[Keys.MONITOR_FRAME_SKIP] = v }
    }

    suspend fun setMonitorArea(v: MonitorArea) {
        context.dataStore.edit { prefs -> prefs[Keys.MONITOR_AREA] = v.encode() }
    }

    suspend fun setCurlEnabled(v: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.CURL_ENABLED] = v }
    }

    suspend fun setCurlUrl(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.CURL_URL] = v }
    }

    suspend fun setCurlKeepalive(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.CURL_KEEPALIVE] = v }
    }

    suspend fun setRecordResolution(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.RECORD_RESOLUTION] = v }
    }

    suspend fun setFrameSkipTrigger(v: Int) {
        context.dataStore.edit { prefs -> prefs[Keys.FRAME_SKIP_TRIGGER] = v }
    }

    suspend fun setRtmpEnabled(v: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.RTMP_ENABLED] = v }
    }

    suspend fun setRtmpUrl(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.RTMP_URL] = v }
    }

    suspend fun setTimersEnabled(v: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.TIMERS_ENABLED] = v }
    }

    suspend fun setVariablesEnabled(v: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.VARIABLES_ENABLED] = v }
    }

    suspend fun setFolderPerStart(v: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.FOLDER_PER_START] = v }
    }

    suspend fun setSeparateAV(v: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.SEPARATE_AV] = v }
    }

    suspend fun setAudioStoragePath(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.AUDIO_STORAGE_PATH] = v }
    }

    suspend fun setOnboardingDone(v: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.ONBOARDING_DONE] = v }
    }

    suspend fun setAlertTriggers(v: Set<String>) {
        context.dataStore.edit { prefs -> prefs[Keys.ALERT_TRIGGERS] = v }
    }

    suspend fun setAlertActions(v: Set<String>) {
        context.dataStore.edit { prefs -> prefs[Keys.ALERT_ACTIONS] = v }
    }

    suspend fun setAlarmMode(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.ALARM_MODE] = v }
    }

    suspend fun setMappingCards(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.MAPPING_CARDS] = v }
    }

    suspend fun setConfigSets(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.CONFIG_SETS] = v }
    }

    suspend fun setActiveConfigSet(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.ACTIVE_CONFIG_SET] = v }
    }

    suspend fun setConfigSetAutoSave(v: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.CONFIG_SET_AUTO_SAVE] = v }
    }

    suspend fun setSmsNumber(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.SMS_NUMBER] = v }
    }

    suspend fun setAlertWaitSeconds(v: Int) {
        context.dataStore.edit { prefs -> prefs[Keys.ALERT_WAIT_SECONDS] = v }
    }

    suspend fun setPingEnabled(v: Boolean) { context.dataStore.edit { it[Keys.PING_ENABLED] = v } }
    suspend fun setPingHost(v: String) { context.dataStore.edit { it[Keys.PING_HOST] = v } }
    suspend fun setPingIntervalSec(v: Int) { context.dataStore.edit { it[Keys.PING_INTERVAL] = v } }
    suspend fun setPingFailCount(v: Int) { context.dataStore.edit { it[Keys.PING_FAIL_COUNT] = v } }
    suspend fun setBatteryLowPercent(v: Int) { context.dataStore.edit { it[Keys.BATTERY_LOW] = v } }
    suspend fun setBatteryHighPercent(v: Int) { context.dataStore.edit { it[Keys.BATTERY_HIGH] = v } }
    suspend fun setRecordDurationMin(v: Int) { context.dataStore.edit { it[Keys.RECORD_DURATION_MIN] = v } }
    suspend fun setHighTempReduce(v: Boolean) { context.dataStore.edit { it[Keys.HIGH_TEMP_REDUCE] = v } }
    suspend fun setDiagEnabled(v: Boolean) { context.dataStore.edit { it[Keys.DIAG_ENABLED] = v } }

    suspend fun setLegacyEventCompat(v: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.LEGACY_EVENT_COMPAT] = v }
    }

    suspend fun setRecordMode(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.RECORD_MODE] = v }
    }

    suspend fun setEventOnlyLog(v: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.EVENT_ONLY_LOG] = v }
    }

    suspend fun setMotionThreshold(sens: Int, durMs: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.MOTION_SENS] = sens
            prefs[Keys.MOTION_DUR] = durMs
        }
    }

    suspend fun setHumanThreshold(sens: Int, durMs: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.HUMAN_SENS] = sens
            prefs[Keys.HUMAN_DUR] = durMs
        }
    }

    suspend fun setAudioThreshold(sens: Int, durMs: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.AUDIO_SENS] = sens
            prefs[Keys.AUDIO_DUR] = durMs
        }
    }

    suspend fun setAccelThreshold(sens: Int, durMs: Int) {
        context.dataStore.edit { prefs ->
            prefs[Keys.ACCEL_SENS] = sens
            prefs[Keys.ACCEL_DUR] = durMs
        }
    }

    suspend fun setFlashTimes(v: Int) {
        context.dataStore.edit { prefs -> prefs[Keys.FLASH_TIMES] = v }
    }

    suspend fun setDiagLogEnabled(v: Boolean) {
        context.dataStore.edit { prefs -> prefs[Keys.DIAG_LOG_ENABLED] = v }
    }

    suspend fun setNotificationContent(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.NOTIFICATION_CONTENT] = v }
    }

    suspend fun setSoundFiles(v: Set<String>) {
        context.dataStore.edit { prefs -> prefs[Keys.SOUND_FILES] = v }
    }

    suspend fun setSoundSelected(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.SOUND_SELECTED] = v }
    }

    suspend fun setRingSelected(v: String) {
        context.dataStore.edit { prefs -> prefs[Keys.RING_SELECTED] = v }
    }

    suspend fun setLastRoute(v: String) { context.dataStore.edit { it[Keys.LAST_ROUTE] = v } }
    suspend fun setLeaveBehavior(v: String) { context.dataStore.edit { it[Keys.LEAVE_BEHAVIOR] = v } }
    suspend fun setOverlayMode(v: String) { context.dataStore.edit { it[Keys.OVERLAY_MODE] = v } }
    suspend fun setStoreVideo(v: Boolean) { context.dataStore.edit { it[Keys.STORE_VIDEO] = v } }
    suspend fun setStoreAudio(v: Boolean) { context.dataStore.edit { it[Keys.STORE_AUDIO] = v } }
    suspend fun setSizeSplitEnabled(v: Boolean) { context.dataStore.edit { it[Keys.SIZE_SPLIT_ENABLED] = v } }
    suspend fun setNotifyMissingPerm(v: Boolean) { context.dataStore.edit { it[Keys.NOTIFY_MISSING_PERM] = v } }
    suspend fun setSplitSizeMb(v: Int) { context.dataStore.edit { it[Keys.SPLIT_SIZE_MB] = v } }
    suspend fun setLoopGb(v: Int) { context.dataStore.edit { it[Keys.LOOP_GB] = v } }
    suspend fun setSmbEnabled(v: Boolean) { context.dataStore.edit { it[Keys.SMB_ENABLED] = v } }
    suspend fun setSmbPath(v: String) { context.dataStore.edit { it[Keys.SMB_PATH] = v } }
    suspend fun setSmbUser(v: String) { context.dataStore.edit { it[Keys.SMB_USER] = v } }
    suspend fun setSmbPassword(v: String) { context.dataStore.edit { it[Keys.SMB_PASSWORD] = v } }
    suspend fun setSmbDomain(v: String) { context.dataStore.edit { it[Keys.SMB_DOMAIN] = v } }

    /** 页面销毁时也要能落盘，使用仓库级作用域而不是组合作用域 */
    fun savePlaybackPositionAsync(id: Long, sec: Int) {
        bgScope.launch { savePlaybackPosition(id, sec) }
    }

    private companion object {
        val bgScope = kotlinx.coroutines.CoroutineScope(
            kotlinx.coroutines.SupervisorJob() + kotlinx.coroutines.Dispatchers.IO,
        )
    }
}
