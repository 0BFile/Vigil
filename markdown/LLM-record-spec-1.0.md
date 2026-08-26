lmm <lmm@sleepmonitor.android.local> master:

# SleepyMonitor 历史事件记录格式规范 v1.0

> ⚠️ **已废止**：本文件由 `LLM-record-spec-1.1.md`（合并评估报告 P1/P2 修订）取代，仅供追溯。
> 状态：**已定稿，待实施** · 本文档为侦测记录写入与播放器回放读取的唯一权威格式定义。
> 决策记录：扩展名 `.log`（弃 `.txt`）；时间采用组合时钟（弃裸毫秒）；单文件时长上限复用「每X分钟分片」——**该条暂缓实施，见文末遗留项**。

## 1. 文件约定

| 项 | 规则 |
|---|---|
| 路径 | `Android/data/<包名>/files/Data/record/` |
| 文件名 | `rec_<起始时间yyyyMMdd_HHmmss>.log` |
| 编码 | UTF-8 |
| 结构 | 行式文本，录制期间流式追加，每行一条指令 |
| 行类型 | `START` / `META` / `CAMERA` / `EV` / `END`，其余行一律忽略 |

## 2. 完整示例

```text
START 2026-08-26 01:32:29
META ver=0.2.2 schema=1
CAMERA id=back res=1920x1440 fps=15-30
EV t=00:12.500 type=motion label="画面变化" dur=00:06.000 conf=0.82 x=1024 y=768
EV t=00:31.000 type=human label="人形检测" dur=-1
EV t=00:45.000 type=audio label="音量超阈" dur=00:02.000 peak=87.5
END 2026-08-26 01:33:05 DURATION=00:36.000 FILES video=1,audio=0 SIZES video=25165824
```

## 3. 行定义

### START `<yyyy-MM-dd HH:mm:ss>`
会话起点（本地时间）。所有 EV 的 `t` 以此为零点。

### META `k=v ...`
写入方信息。当前固定键：`ver`（App 版本）、`schema`（本格式版本，恒为 `1`）。可追加。

### CAMERA `k=v ...`
可选元信息行：`id`（摄像头ID）、`res`、`fps` 等。

### EV `<k=v 空格分隔>`

| 键 | 必填 | 说明 |
|---|---|---|
| `t` | ✅ | 相对 START 的**组合时钟**偏移（见 §4） |
| `type` | ✅ | 固定枚举 slug（见 §5） |
| `label` | ✅ | 中文显示名；含空格时用半角双引号包裹 |
| `dur` | ✅ | 持续时长组合时钟；**`-1` = 瞬时事件** |
| 其余 `k=v` | ➖ | 自由扩展（`conf` 置信度 / `peak` 峰值 / `x`,`y` 坐标…），解析器**跳过未知键** |

### END `<yyyy-MM-dd HH:mm:ss>` `DURATION=`<时钟> `FILES=`... `SIZES=`...
会话收尾。`FILES`/`SIZES` 为逗号分隔的 `媒体类型=数量/字节` 键值（如 `video=1,audio=0`），供列表页免查 MediaStore 直接展示。

## 4. 组合时钟文法

```
clock   ::= short | long
short   ::= MM ":" SS "." mmm          例：00:12.500
long    ::= H ":" MM ":" SS "." mmm    例：1:02:03.456
```

- 位数封顶 ≤12 字符，小时级会话不膨胀
- 解析为毫秒整数参与运算（seek = ms / 1000）
- `dur=-1` 为唯一例外字面量，表示瞬时事件

## 5. type 枚举注册表（首批）

| slug | 默认中文 label |
|---|---|
| `human` | 人形检测 |
| `motion` | 画面变化 |
| `audio` | 音量超阈 |
| `accel` | 加速度计 |
| `gyro` | 陀螺仪 |

新增类型只增不改；未知 `type` 的 EV 行仍须入列表（label 兜底显示 slug 或原文）。

## 6. 兼容规则

- 旧版自由文本行 `EVENT <任意内容>`：受设置项 **「兼容旧版事件日志」** 控制（DataStore `legacyEventCompat`，默认关闭，实验性页高级设置项）。开启时映射为「无时间戳纯标签」事件；关闭时忽略。
- 未知行类型、未知键：一律忽略，向前兼容。

## 7. 读写职责

| 组件 | 职责 |
|---|---|
| `RecordEventLogger v2` | 写入：`.log` 后缀；`start(cameraMeta)` 写 START/META/CAMERA；`event(type,label,durMs=-1,extras)` 写 EV；`end(videoCount,videoBytes)` 写 END/DURATION/FILES/SIZES |
| `ClockFmt` 工具 | `msToClock()` / `clockToMs()` 全链路唯一换算点 |
| `HistoryRepository.load(context, legacyCompat)` | 读取：EV → `HistoryEvent(type,label,startSec,endSec?)`（ms→秒换算）；列表以日志文件为准 |
| `HistoryEvent` | 新增 `type:String=""` 默认字段，UI 向后兼容 |
| 播放器 EventsSection/ChipsRow | 零改动（已按 label/startSec/endSec 渲染，点击 seekTo） |

## 8. 遗留项（本轮暂缓）

- [ ] **单文件时长上限**：规划中拟复用「每X分钟分片」（clamp 1–60 分钟）作为事件日志会话强制切分阈值——按用户指示暂缓，后续迭代再定。
- [ ] 真实侦测源接入（调用 `logger.event(...)`）
- [ ] 播放器滑条时间轴事件标记、按 type 过滤/着色
