# Sleepy Monitor Change Log（early 分支 · elydev）

lme <lme@sleepmonitor.android.local> early:
  **v0.1.0 完成（versionCode=12）**：基础录制落地——①新增 `Recorder` 抽象接口（`start(RecordRequest)/stop()` + `StateFlow<RecordState>`：Idle/Recording/Finished(uri·时长·字节)/Failed，v1.1.0 换自建 MediaCodec 管线时上层无感）；②`CameraManager` 集成 VideoCapture 与 Preview 同周期绑定（QualitySelector 按设置分辨率映射 480p/720p/1080p/4k，高低质量回退；录制中拒绝重绑防中断）；③视频经 MediaStore 保存至 `Movies/SleepyMonitor`（IS_PENDING=1 写入、Finalize 成功后清零转正），RECORD_AUDIO 已授权则自动带音轨；④基础文件命名——设置「命名方式」pattern 经 SimpleDateFormat 生成文件名（默认 yyyyMMdd_HHmmss），非法字符清洗，重名由 MediaStore 自动追加序号；⑤MonitorScreen 录制状态改由 recordState 驱动——录制/开始/终止三键真实生效，时长实时累计，停止后在状态行显示「已保存 大小 · Movies/SleepyMonitor」（绿）或失败原因（红）；⑥新增 `utils/FileHelper.kt`（命名构建 + 字节格式化）。CameraX 1.6 API 变更适配：`OutputResults.getOutputUri()` 替代已移除的 `getUri()`；`MediaStoreOutputOptions.Builder.setRelativePath()` 已移除，相对路径改由 ContentValues 的 RELATIVE_PATH 声明。`:app:compileDebugKotlin` 与 `assembleDebug` 均通过。
lme <lme@sleepmonitor.android.local> early:
  **分支专属改动（不合入 master）**：`applicationId` 改为 `cn.oarc.dev.smely`——仅用于 early 分支独立安装/共存测试；`namespace` 与全部代码包名保持 `cn.oarc.sleepymonitor` 不变，合入时零冲突。aapt2 校验产物包名 `package: name='cn.oarc.dev.smely' versionCode='12' versionName='0.1.0'`，assembleDebug 通过。
lme <lme@sleepmonitor.android.local> early:
  **early 下一步 = v0.1.1**：浮窗与叠加层（黑色叠加层 + OverlayActivity + SHOW_WHEN_LOCKED/TURN_SCREEN_ON）。
lme <lme@sleepmonitor.android.local> early:
  **分支专属改动（不合入 master）**：①App 名改为 `smely`（values/strings.xml app_name）；②录制界面右栏在日期时间前的空行处插入「ELY-DEV测试版本 0.1.0」标识——`rememberVersionName()` 运行时经 PackageManager 读取 versionName（AGP 9 默认关闭 BuildConfig，不引入 buildConfig 开关），替换原 Spacer(22dp) 为 4dp+标识文字+2dp。aapt2 校验 `application-label:'smely'`，assembleDebug 通过。
