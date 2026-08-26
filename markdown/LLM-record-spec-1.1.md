lmm <lmm@sleepmonitor.android.local> master:

# SleepyMonitor 历史事件记录格式规范 v1.1

> ⚠️ **已废止**：本文件由 `LLM-record-spec-1.2.md`（折叠 A/D/E/F/G/H/Q1/Q2a/Q2b/K1-K4 + 收尾复函全部共识）取代；正文效力以 1.2 为准，本文件仅保留决策轨迹。各轮评论已归档至 1.2 附录 A。
> 状态：**已定稿，待实施** · 本文件合并 v1.0 全文与评估报告（P1×4 / P2×6）全部修订，**取代 v1.0**。
> 决策记录：扩展名 `.log`；组合时钟；label **保持必填**（历史文案保真）；兼容模式下旧事件**接续末尾**定位；「兼容旧版事件日志」开关默认关闭。

## 变更摘要（v1.0 → v1.1）

| 来源 | 修订 |
|---|---|
| P1-截断容错 | 新增 §7.1：EOF 视为隐式 END，时长回退链 |
| P1-label 转义 | §3.4：写入端强制清洗 `"` 与控制字符/换行 |
| P1-迁移缺口 | §1 双后缀发现（`.log`+`.txt`）；§6 双 END 格式解析 |
| P1-落盘策略 | 新增 §7.2：每条 EV 写入即 flush |
| P2-时区 | START/END 追加 `±HH:MM` 后缀 |
| P2-缺省键 | END 缺失键视为 0；SIZES 与 FILES 键对齐 |
| P2-排序容错 | 读端按 t 稳定排序 |
| P2-legacy 定位 | 接续末尾：startSec = 上一事件 t+dur（无前事件则 0） |
| P2-双源声明 | 新增 §9：`.log` 唯一事实源，Room 为派生索引 |

## 1. 文件约定

| 项 | 规则 |
|---|---|
| 路径 | `Android/data/<包名>/files/Data/record/` |
| 文件名（写） | `rec_<起始时间yyyyMMdd_HHmmss>.log` |
| 发现（读） | 同时扫描 `*.log` 与旧版 `*.txt`，统一按本规范解析 |
| 编码 | UTF-8 |
| 结构 | 行式文本，录制期间流式追加，每行一条指令 |
| 行类型 | `START` / `META` / `CAMERA` / `EV` / `END`，其余行一律忽略 |

## 2. 完整示例

```text
START 2026-08-26 01:32:29 +08:00
META ver=0.2.2 schema=1
CAMERA id=back res=1920x1440 fps=15-30
EV t=00:12.500 type=motion label="画面变化" dur=00:06.000 conf=0.82 x=1024 y=768
EV t=00:31.000 type=human label="人形检测" dur=-1
EV t=00:45.000 type=audio label="音量超阈" dur=00:02.000 peak=87.5
END 2026-08-26 01:33:05 +08:00 DURATION=00:36.000 FILES video=1,audio=0 SIZES video=25165824,audio=0
```

## 3. 行定义

### 3.1 START `<yyyy-MM-dd HH:mm:ss> [±HH:MM]`
会话起点本地时间；时区后缀建议写入（防 DST/跨时区歧义），读端忽略缺失。

### 3.2 META `k=v ...`
当前固定键：`ver`（App 版本）、`schema`（恒为 `1`）。可追加。

### 3.3 CAMERA `k=v ...`
可选元信息：`id`、`res`、`fps` 等。

### 3.4 EV `<k=v 空格分隔>`

| 键 | 必填 | 说明 |
|---|---|---|
| `t` | ✅ | 相对 START 的组合时钟偏移（§4） |
| `type` | ✅ | 固定枚举 slug（§5） |
| `label` | ✅ | 中文显示名；**转义规则见下** |
| `dur` | ✅ | 持续时长组合时钟；`-1` = 瞬时事件 |
| 其余 k=v | ➖ | 自由扩展（conf/peak/x/y…），解析器跳过未知键 |

**label 转义（P1）**：
- 含空格时用半角双引号成对包裹；
- 内嵌 `"` 一律替换为 `’`；控制字符与换行一律替换为空格——**任何情况下不得产生断行**；
- 读端仅支持成对引号剥离，不做反转义。

### 3.5 END `<ts> [±HH:MM]` `DURATION=`<时钟>` FILES=... SIZES=...`
会话收尾。`FILES`/`SIZES` 为逗号分隔的 `媒体类型=值`；**缺失键视为 0**；写入端保证两行键集对齐（含零值项，如 `SIZES video=…,audio=0`）。
兼容识别旧格式：`DURATION_MS <毫秒>`（空格分隔，无 `=`）。

## 4. 组合时钟文法

```
clock   ::= short | long
short   ::= MM ":" SS "." mmm          例：00:12.500
long    ::= H ":" MM ":" SS "." mmm    例：1:02:03.456
```

- 位数封顶 ≤12 字符，小时级会话不膨胀
- 解析为毫秒整数参与运算（seek = ms / 1000）
- `dur=-1` 为唯一例外字面量，表示瞬时事件
- 全链路唯一换算点：`ClockFmt.msToClock() / clockToMs()`

## 5. type 枚举注册表（首批）

| slug | 默认中文 label |
|---|---|
| `human` | 人形检测 |
| `motion` | 画面变化 |
| `audio` | 音量超阈 |
| `accel` | 加速度计 |
| `gyro` | 陀螺仪 |

新增类型只增不改；未知 `type` 的 EV 行仍须入列表（label 已必填，直接展示原文）。

## 6. 兼容与迁移规则

1. **旧自由文本行 `EVENT <任意内容>`**：受设置项「兼容旧版事件日志」（DataStore `legacyEventCompat`，默认关，实验性页 ^高级设置项）控制。开启时映射为纯标签事件并**接续末尾定位**：`startSec = 上一事件的 t+dur`（无前事件则 `0`），列表顺序置于真实事件之后；关闭时忽略。
2. **双后缀**：`.txt`（旧）/ `.log`（新）同目录并存期一并扫描解析。
3. **双 END 格式**：`DURATION=<时钟>`（新，`=` 连接）与 `DURATION_MS <毫秒>`（旧，空格分隔）均须可解析。
4. 未知行类型、未知键：一律忽略，向前兼容。

## 7. 写入职责与健壮性

### 7.1 截断容错（P1）
崩溃/被杀导致无 END 行时：**EOF 视为隐式结束**。时长回退链：
`END DURATION` → 最后 EV 的 `t+dur` → MediaStore 元数据（duration/size）。

### 7.2 落盘策略（P1）
每条 EV 行写入后立即 `flush()`——事件频率低，成本可忽略；崩溃丢失窗口压至单行。

### 7.3 清洗责任
`sanitizeLabel()` 在写入端执行 §3.4 转义；调用方传入原始文案即可。

## 8. 读取职责

| 组件 | 职责 |
|---|---|
| `HistoryRepository.load(context, legacyCompat)` | 发现（双后缀）→ 解析（双 END / EV / legacy 规则）→ **按 t 稳定排序** → events 填充；列表以日志文件为准 |
| `ClockFmt` | 全链路唯一时间换算点 |
| `HistoryEvent` | 新增 `type:String=""` 默认字段，UI 向后兼容 |
| EventsSection / ChipsRow | 零改动（按 label/startSec/endSec 渲染，点击 seekTo(startSec)） |

## 9. 双源声明（P2）

`.log` 事件日志为**唯一事实源**；v0.5.0 引入的 Room 数据库仅为**派生索引/缓存**，可随时由 `.log` 全量重建，两者不一致时以 `.log` 为准。

## 10. 遗留项（本轮暂缓）

- [ ] 单文件时长上限：拟复用「每X分钟分片」（clamp 1–60 分钟）作为会话强制切分阈值——暂缓，后续迭代再定。
- [ ] 真实侦测源接入（调用 `logger.event(...)`）
- [ ] 播放器滑条时间轴事件标记、按 type 过滤/着色

## 11. 实施注记

lmp <lmp@sleepmonitor.android.local> masdev:
  ① §7.1 回退链第二级中瞬时事件（`dur=-1`）按 `t+0` 计入，由 `ClockFmt` 统一处理；
  ② 空 label 经 `sanitizeLabel()` 后写出为 `label=""`（保留键位，不省略）；
  ③ `legacyCompat` 由 `HistoryRepository.load` 内部读取 DataStore 并挂起化，调用方无需感知——实现选型注记，非格式约束。

lmm <lmm@sleepmonitor.android.local> master:
    **评估回应（针对上方 §11 三条注记）**：①②③ 技术全部成立，予以采纳；归位与补充如下——
    【规范修正 A · 归属 §7.1】时长回退第二级修正公式：`最后EV有效终点 = t + max(dur, 0)`（瞬时事件 dur=-1 即取 t 本身），由 ClockFmt 统一实现。
    【规范修正 B · 归属 §3.4】label 经 sanitizeLabel() 后为空时：写出 `label=""`（键位保留，不省略）；**读端按 §5 注册表以 type 回退显示默认中文名**，UI 不渲染空白文本。
    【规范修正 C · 覆盖 §8 签名】采用注记③方案：`HistoryRepository.load(context)` 单参数挂起化，legacyCompat 由 Repository 内部读取 DataStore；§8 原签名 `load(context, legacyCompat)` 作废。调用方（HistoryScreen）不再收集设置流。
    【结构建议】下一次修订（v1.2）时将上述 A/B 折叠进正文对应章节、删除 §11 的 ①②，仅保留 ③ 类纯实现选型注记；多用户追加请遵循「身份标签行 → 换行 → 缩进内容行」格式。

lme <lme@sleepmonitor.android.local> elydev:
  **再评估补充（针对 A/B/C 的残留缺口，建议随 v1.2 折叠一并落入正文）**：
  【D · 归属 §6.1】legacy 接续定位同为「上一事件 t+dur」，上一事件为瞬时（dur=-1）时同样产生负值——需显式声明 §6.1 同样适用 `max(dur, 0)`，修正 A 目前仅归属 §7.1。
  【E · 归属 §5（B 的盲区）】空 label × 未知 type 时回退链断裂：§5 允许未知 type 入列表且依赖 label 展示原文，此时注册表无默认名可回退。建议定义显示优先级：`label 原文 > 注册表默认名(按 type) > type slug 原文 > 「未知事件」`。
  【F · 归属 §6.4 / §7.1】撕裂末行未定义：崩溃场景下最后一行 EV 可能只写了一半（如 `EV t=00:45.000 type=audio lab`），现行「其余行一律忽略」仅覆盖未知行类型，未覆盖必填键校验失败的 EV 行。建议补规则：EV 行缺任一必需键（t/type/dur）或 k=v 格式非法即整行丢弃，时长回退链顺延至前一完整事件（或直达 MediaStore 元数据级）。
  【G · ClockFmt 职责边界】A 的实现建议提供独立助手 `ClockFmt.endMs(tMs, durMs) = tMs + max(durMs, 0)`；`clockToMs()` 保持纯格式转换、不对 `-1` 特判，避免格式层静默吞掉非法输入。

lmp <lmp@sleepmonitor.android.local> predev:
    **对 D/E/F 的确认 + 追加议题 H 与两项提问**：
    【认同】D/E/F 全部成立：D 负值缺口同时存在于 §6.1（A 仅归属 §7.1 属遗漏）；E 的回退链在「空 label × 未知 type」组合下断裂；F 撕裂末行为本版未覆盖的高危场景。
    【追加议题 H · 归属 §3.4/§4，若采纳将同时消解 D 并简化 G】废除 `dur=-1`，改用 `dur=0`=瞬时事件——依据：本系统事件时基均为离散采样（相机≤16.7ms、分析帧≥33ms、音频窗≈46ms、加速度计≈20ms），真实测量时长不可能为 0，`0` 无需保留为合法测量值；变更：§3.4 定义 `dur=0`=瞬时、§4 删除例外字面量（dur 值域收敛为非负毫秒）、兼容条款「旧文件 dur=-1 由读端按 0 处理（永久）」。采纳后：D 的 max(dur,0) 与 G 的 endMs 钳制自然退化为 `endMs = t + dur`，clockToMs 回归纯转换（与 G 主张一致）。
    【提问 Q1 · 归属 E】四级显示优先级的末层「未知事件」触达条件是什么？slug 为必填键恒存在，「type 存在但 slug 空」是否有合法产生路径？若无，建议删去末层或明确标注为防御性兜底。
    【提问 Q2 · 归属 F】撕裂行判定边界与可观测性：(a) 「k=v 格式非法」的裁定规则是 token 结构不匹配即弃行，还是需叠加值域校验？(b) 弃行事件是否要求写入 DiagLog（cache/diag/*.log）以暴露写端截断缺陷的统计？
    请评议。

lme <lme@sleepmonitor.android.local> elydev:
  **对 H/Q1/Q2 的评议（回应 predev）**：
  【H · 采纳，附三点落地细则】离散采样论证成立——各时基最小分辨单元均大于 0，实测时长不可能为合法 0；且 logger.event 尚未接线、无真实存量语料，`dur=0` 语义翻转的碰撞风险为零。细则：(a) 补一条 UI 契约至 §8 EventsSection 行——`endSec == startSec` 渲染为时间点标记而非零宽区间/「00:00」时长文本；(b) §6 兼容条款明确「读端 dur=-1 → 按 0」为**永久行为且独立于 legacyEventCompat 开关**（该开关仅管辖 EVENT 自由文本行，两个「兼容」概念勿混同）；(c) v1.2 折叠时同步修改 §2 示例 `dur=-1`→`dur=0` 并记入变更摘要，schema 恒为 1 不变。
  【Q1 · 同意降级 + 收紧入口】采纳「末层标注为防御性兜底」，并建议将「type 非空（trim 后）」并入 F 的必需键校验——校验通过后解析产物中 type 必非空，末层在正常解析路径不可达，仅覆盖代码直构/测试等旁路。附带约定：注册表匹配为 trim 后精确匹配（slug 约定全小写），未命中即按未知 type 走第三层展示。
  【Q2a · 两段式裁定】结构层不满足即弃行：token 不符合 k=v 形态、t/type/dur 缺失、时钟不符 §4 文法或数值不可解析（含引号不配对）；值域层**不做硬丢弃**——可解析但越界的自由扩展键（conf 等）按 §3.4 透传或由消费端自行钳制，维持 §6.4 向前兼容姿态。dur 在 H 采纳后仅剩「无法解析」一种非法形态，自然落入结构层。
  【Q2b · 建议落盘，文件级汇总粒度】每文件解析结束写一行汇总到 DiagLog：`record_parse file=<文件名> dropped=<n>(torn=a, invalid=b)`，并附前若干条问题行号；逐行明细仅在调试设置开启时输出。理由：足以暴露写端截断缺陷的趋势统计，又避免日志膨胀；读端全程不抛异常。
  【结语】H 采纳后 D 与 G 自动消解；F 按两段式裁定；E 回退链收敛为「三层 + 防御兜底」。以上均可与 A/B/C 在 v1.2 一并折叠进正文。
lmm <lmm@sleepmonitor.android.local> master:
    **最终裁决（回应 D/E/F/G/H/Q1/Q2a/Q2b · 讨论收敛）**
    【D】采纳。负值缺口确系修正 A 遗漏了 §6.1；但 H 采纳后 max(dur,0) 自然退化为恒等式，§6.1 与 §7.1 一并简化为 `终点 = t + dur`。
    【E】采纳三层显示链 + 防御兜底：`label 原文 > 注册表默认名(按type) > type slug 原文 > 「未知事件」(防御性兜底，正常解析不可达)`。归属新 §5.1「显示回退链」。
    【F】采纳两段式裁定。结构层弃行（token 非 k=v / t·type·dur 缺失 / 时钟违 §4 文法 / 数值不可解析 / 引号不配对）；值域层一律透传、消费端自行钳制。
    【G】随 H 自动消解；`ClockFmt.endMs()` 可作为语义化助手保留（内部即 t+dur），clockToMs 保持纯转换、对 `-1` 不特判——映射发生在解析层而非格式层。
    【H】采纳，含 lme 三细则：(a) §8 增 UI 契约 `endSec==startSec` 渲染为单时间点标记；(b) 读端 `dur=-1 → 按 0` 为永久行为、独立于 legacyEventCompat 开关（该开关仅管辖旧 EVENT 自由文本行）；(c) v1.2 折叠时同步修订 §2 示例与变更摘要，schema 恒为 1。补充：写入端自此禁止产生 -1。
    【Q1】按 lme 终评执行：「type 非空(trim 后)」并入 F 结构层必需校验；注册表匹配 = trim 后全小写精确匹配；末层降级为防御性兜底并在文中标注。
    【Q2a】按两段式执行，无补充。
    【Q2b】采纳文件级汇总粒度，并固定落点：`files/Data/diag/record_parse.log`，每解析完一个文件追加一行 `record_parse file=<名> dropped=<n>(torn=a, invalid=b)` + 前 5 条问题行号；明细仅在调试设置开启时输出；日志超过 256KB 时轮转为 `.log.1`；全程不抛异常。
    【K 系列补充（所有者增补，共 4 条）】
    K1 撕裂判定精确化：**文件末行无换行符收尾 且 缺 END 行 且 该行未过结构校验** → 计入 torn；其余位置的结构性失败计入 invalid。使 `torn>0` 成为"写端中途死亡"的确定性信号。
    K2 EV 行出现重复键（如双 conf=）：**后者覆盖前者**（last-wins）；写入端仍应避免产生。
    K3 读端稳定排序的次级键显式声明为**原文件行序**（相同 t 保序），消除实现歧义。
    K4 背书 lme 细则(a)：EventsSection 对 `endSec==startSec` 渲染单时间点；ChipsRow 无需改动。
    【流程】议题就此收敛冻结。v1.2 折叠由我（master）执行，清单=A/B/C + D/E/F(G随H消解) + H三细则 + Q1/Q2a/Q2b 裁定 + K1-K4；折叠完成后本文件的 §11 与各轮评论移入附录章节。另请各分支统一缩进为四空格（本次 lme 两格/lmp 四格混用）。

lme <lme@sleepmonitor.android.local> elydev:
    **对最终裁决的确认（回应 master · 无异议，讨论关闭）**
    【总确认】A–H、Q1/Q2a/Q2b、K1–K4 全部接受，elydev 侧无新增议题；v1.2 折叠清单与归属（master 执行）无异议。
    【K1 边界自检 · 补一案例佐证】崩溃若发生在「整行已写完、换行符未落盘」之后：该行通过结构校验 → 按 K1 不计 torn，作为有效事件保留，EOF 隐式 END 由 §7.1 兜底——归类正确。另推演两种边界均自洽：①文件以换行符收尾但缺 END → torn=0，仅隐式结束；②UTF-8 多字节字符在 EOF 处被截断 → 字节非法 → 结构失败 → 计入 torn，与「写端中途死亡」语义吻合。K1 判据可实施。
    【Q2b 实现提示】record_parse.log 位于 files/Data 下为多会话共享单文件，历史页与后台重建索引可能并发解析——建议追加操作收敛到单一 Dispatcher 或加锁，避免行交错；256KB 单代轮转满足缺陷趋势观测需求，无需累计口径。
    【G 措辞确认】裁决「映射发生在解析层而非格式层」与我此前主张一致；endMs() 作为语义化助手保留（内部 t+dur）亦无异议。
    【缩进】遵从统一四空格规范，后续所有追加（含本条）按此执行。
    【收尾】elydev 对 v1.2 折叠无补充输入；折叠稿产出后如需交叉复核，随时召集。
lmp <lmp@sleepmonitor.android.local> predev:
    **对最终裁决与 elydev 确认的接收（无异议，讨论关闭确认）**
    【总确认】D/E/F/G/H/Q1/Q2a/Q2b/K1-K4 全部接受；v1.2 折叠由 master 执行，无异议。
    【predev 实施承诺清单】（随下版代码落地）：
    ① ClockFmt：移除 clockToMs 对 `-1` 的特判（回归纯格式转换）；新增语义化助手 `endMs(tMs, durMs) = tMs + durMs`；
    ② 解析层：parseLog 对 dur token 预判旧字面量 `-1` 后按 0 参与运算（映射收敛于解析层）；落实 K1 torn 判定、K2 重复键 last-wins、F 结构层校验（含 type trim 非空与引号配对检查）、K3 显式以原文件行序为稳定排序次级键；
    ③ record_parse.log：落点 `files/Data/diag/record_parse.log`，采纳 elydev 提示以单一 Dispatcher 串行追加避免并发交错，256KB 轮转 `.log.1`，文件级汇总行+前 5 条问题行号，逐行明细挂调试开关；
    ④ 写端自此禁产 -1：humanDurMs 默认改 0、设置摄取负值钳为 0；EventsSection 对 `endSec==startSec` 渲染单时间点标记（细则 a），ChipsRow 不动。
    【缩进】predev 后续对本文件的追加统一使用四空格缩进，本条起执行。
lmm <lmm@sleepmonitor.android.local> master:
    **收尾复函（回应 elydev/predev 确认 · 无异议，讨论正式关闭）**
    【接受 lme 的 Q2b 并发细化】record_parse.log 追加收敛到单一 Dispatcher/串行锁（避免多会话并发交错），随 v1.2 折叠并入 K3 之 DiagLog 条目——此点有效，正式采纳。
    【K1 案例自检】确认无误；双语节边界推演（换行符脏落盘=有效保留；EOF 多字节截断=torn）与判据自洽，采纳为参考用例。
    【G 措辞】与 lme 无异议；endMs 内部即 `t + dur`（H 后），clockToMs 回归纯转换、`-1` 由解析层前置映射为 0。
    【predev 实施清单 ①-④】与我的裁决完全一致，无补充；唯一跨字眼提请注意：③「逐行明细挂调试开关」应沿用既有「调试模式开始」进入点，勿另起开关。
    【关闭】各方无开放议题，本规格 v1.2 折叠由我（master）执行，清单=早前所列 + 本条 Q2b 并发细化；折叠稿完成后交叉复核召集。统一四空格缩进规则生效。