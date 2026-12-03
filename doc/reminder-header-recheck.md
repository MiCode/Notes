# 提醒标题修复独立场景复测记录（B 胡嘉豪）

记录人：胡嘉豪　202430224010。执行日期：2026-12-03。结论：**本轮 42 个设备断言通过，0 失败**；三个未来提醒场景的预览与保存标题表示相同日期、时刻，未出现错误的“一小时后”。提醒时间戳、系统闹钟时间在保存、旋转及重开前后保持一致。

## 实际待测版本与环境

| 项目 | 本次实际值 |
| --- | --- |
| 验收生产代码 SHA | `0f050ed946e731a694a755455a791a8155aae4fb` |
| 版本来源 | [PR #7](https://github.com/ttt587/Notes/pull/7) 的 docs/final-navigation-and-verification 分支；包含 showAlertHeader 具体时间修复 |
| 操作环境 | Windows；Android API 36 Google Play x86_64 专用模拟器 emulator-5556，1080×1920 |
| 语言与时区 | zh-CN；Asia/Shanghai（UTC+08:00）；24 小时制 |
| 本轮运行编号 | `b_header_20261203_02` |
| 实际运行时间 | 2026-12-03 09:49:46 +0800 至 2026-12-03 09:50:26 +0800 |
| 构建环境 | AGP 8.7.3、Gradle 8.9、JDK 21.0.10、compileSdk/targetSdk 34 |
| 原始生产配置 clean assembleDebug lintDebug | BUILD SUCCESSFUL；本次完整 Lint：**0 error、133 warning** |
| 实际安装并复测的生产 APK SHA-256 | `553106fc0560aedb134ba9c81ffb2bcb7dcb364ef9c114472b80e33636a7f61c` |

生产 src/res、主 Manifest、build.gradle 与上述 SHA 一致，没有修改产品代码来通过复测。新增的独立 Instrumentation 仅负责操作实际 UI、读取实际数据库和系统闹钟、采集截图。报告提交 SHA 与待测生产 SHA 区分记录；本页中的全部结果和截图均归属于上述生产 SHA 与运行编号。

## 预览与保存标题的逐项比较

以下文字从实际 UI 读取；预期时间由选择时的设备时钟或实际自定义输入确定，数据库值由重新加载便签获得。

| 场景 | 选择框实际预览 | 保存后实际标题 | 数据库时间（毫秒） | 实际结果及新截图 |
| --- | --- | --- | --- | --- |
| 两小时后 | 12月3日 11:49 | 12月3日 11:49 | `1796269740000` | 通过；[预览](reminder-header-recheck-evidence/20261203-0f050ed/screenshots/01-two-hours-preview.png)、[保存后](reminder-header-recheck-evidence/20261203-0f050ed/screenshots/01-two-hours-saved.png) |
| 明早 9 点 | 12月4日 09:00 | 12月4日 09:00 | `1796346000000` | 通过；[预览](reminder-header-recheck-evidence/20261203-0f050ed/screenshots/02-tomorrow-nine-preview.png)、[保存后](reminder-header-recheck-evidence/20261203-0f050ed/screenshots/02-tomorrow-nine-saved.png) |
| 自定义未来时间 | 2026年12月4日 18:25 | 12月4日 18:25 | `1796379900000` | 通过；[预览](reminder-header-recheck-evidence/20261203-0f050ed/screenshots/03-custom-preview.png)、[保存后](reminder-header-recheck-evidence/20261203-0f050ed/screenshots/03-custom-saved.png) |

自定义时间为 **2026-12-04 18:25**。选择框显示年份、保存标题省略当前年份，日期和时分相同，数据库保存值为 `1796379900000`。不能把这个格式差异判作时间被改变。

“两小时后”保留原有分钟精度规则：本次选择发生在 09:49 分钟内，预览和标题均为 11:49，保存到秒为 11:49:00。标题修复没有把时间重设为一小时后，也未改变已有的秒/毫秒清零规则。

## 其他设备场景

| 场景 | 实际观察 | 结论与证据 |
| --- | --- | --- |
| 三个场景分别取消提醒 | 数据库 alert_date 立即为 0；提醒标题与图标均 GONE；系统活动闹钟中原定时戳记录移除 | 通过；[两小时后取消](reminder-header-recheck-evidence/20261203-0f050ed/screenshots/01-two-hours-cancelled.png)、[明早取消](reminder-header-recheck-evidence/20261203-0f050ed/screenshots/02-tomorrow-nine-cancelled.png)、[自定义取消](reminder-header-recheck-evidence/20261203-0f050ed/screenshots/03-custom-cancelled.png) |
| 已过期提醒 | 准备已有过去时间戳的专用测试便签，再正常打开编辑页，标题仍为“已过期” | 通过；[已过期](reminder-header-recheck-evidence/20261203-0f050ed/screenshots/05-expired.png)、[过期后取消](reminder-header-recheck-evidence/20261203-0f050ed/screenshots/05-expired-cancelled.png) |
| 未来提醒横竖屏切换 | 三个场景均分别横屏、恢复竖屏；标题所指时间、数据库毫秒值均不变 | 通过；[两小时后横屏](reminder-header-recheck-evidence/20261203-0f050ed/screenshots/01-two-hours-landscape.png)、[明早横屏](reminder-header-recheck-evidence/20261203-0f050ed/screenshots/02-tomorrow-nine-landscape.png)、[自定义横屏](reminder-header-recheck-evidence/20261203-0f050ed/screenshots/03-custom-landscape.png) |
| 未来提醒重开便签 | 三个场景都结束编辑页再正常重开，标题和数据库时间一致，系统闹钟仍指向同一时间戳 | 通过；[逐项结果 JSON](reminder-header-recheck-evidence/20261203-0f050ed/result.json)及保存/重开闹钟日志 |
| 取消后旋转与重开 | 取消后横屏、恢复竖屏、重开，提醒仍未设置，数据库仍为 0 | 通过；[取消后横屏](reminder-header-recheck-evidence/20261203-0f050ed/screenshots/04-cancelled-landscape.png)及日志 |

过期场景通过测试数据准备已有过期记录，没有声称从自定义选择器成功选择过去时间；本次自定义选择的是未来日期。所有截图均为 **2026-12-03 本轮新截取的模拟器原始像素**，没有复用 a9f5e1f、10 月或 11 月截图，也未修改图中文字。

## 保存与调度时间核对

| 场景 | 实际本地时间 | 保存时 alert_date | 横竖屏与重开后 alert_date | AlarmManager 核对 |
| --- | --- | --- | --- | --- |
| 两小时后 | 2026-12-03 11:49:00 +0800 | `1796269740000` | `1796269740000` | 两次均匹配；[保存时](reminder-header-recheck-evidence/20261203-0f050ed/logs/01-two-hours-saved-alarm.txt)、[重开后](reminder-header-recheck-evidence/20261203-0f050ed/logs/01-two-hours-reopened-alarm.txt)、[取消后](reminder-header-recheck-evidence/20261203-0f050ed/logs/01-two-hours-cancelled-alarm.txt) |
| 明早 9 点 | 2026-12-04 09:00:00 +0800 | `1796346000000` | `1796346000000` | 两次均匹配；[保存时](reminder-header-recheck-evidence/20261203-0f050ed/logs/02-tomorrow-nine-saved-alarm.txt)、[重开后](reminder-header-recheck-evidence/20261203-0f050ed/logs/02-tomorrow-nine-reopened-alarm.txt)、[取消后](reminder-header-recheck-evidence/20261203-0f050ed/logs/02-tomorrow-nine-cancelled-alarm.txt) |
| 自定义未来时间 | 2026-12-04 18:25:00 +0800 | `1796379900000` | `1796379900000` | 两次均匹配；[保存时](reminder-header-recheck-evidence/20261203-0f050ed/logs/03-custom-saved-alarm.txt)、[重开后](reminder-header-recheck-evidence/20261203-0f050ed/logs/03-custom-reopened-alarm.txt)、[取消后](reminder-header-recheck-evidence/20261203-0f050ed/logs/03-custom-cancelled-alarm.txt) |

系统核对读取实际 `dumpsys alarm`：只匹配仍在活动队列中的 `RTC_WAKEUP #... Alarm{...origWhen <毫秒值>...net.micode.notes}`，避免把历史统计误认为已注册闹钟。日志保留完整系统输出；每个场景同时检查预期输入、数据库与实际系统注册时间，而不只凭标题判断。

## 本轮截图预览

两小时后的预览与保存标题：

<img src="reminder-header-recheck-evidence/20261203-0f050ed/screenshots/01-two-hours-preview.png" width="280" alt="本轮两小时后预览">
<img src="reminder-header-recheck-evidence/20261203-0f050ed/screenshots/01-two-hours-saved.png" width="280" alt="本轮两小时后保存标题">

明早 9 点的预览与保存标题：

<img src="reminder-header-recheck-evidence/20261203-0f050ed/screenshots/02-tomorrow-nine-preview.png" width="280" alt="本轮明早9点预览">
<img src="reminder-header-recheck-evidence/20261203-0f050ed/screenshots/02-tomorrow-nine-saved.png" width="280" alt="本轮明早9点保存标题">

自定义时间的预览与保存标题：

<img src="reminder-header-recheck-evidence/20261203-0f050ed/screenshots/03-custom-preview.png" width="280" alt="本轮自定义预览">
<img src="reminder-header-recheck-evidence/20261203-0f050ed/screenshots/03-custom-saved.png" width="280" alt="本轮自定义保存标题">

## 构建、证据与复现

- [生产构建原始输出](reminder-header-recheck-evidence/20261203-0f050ed/logs/production-build.log)、[本次完整生产 Lint](reminder-header-recheck-evidence/20261203-0f050ed/logs/production-lint.txt)。默认配置直接执行 clean assembleDebug lintDebug，未修改 abortOnError 设置，也未新增忽略规则。Gradle 构建结果与 Lint 诊断数量分别核对。
- [42 项设备断言日志](reminder-header-recheck-evidence/20261203-0f050ed/logs/instrumentation.log)、[结构化结果](reminder-header-recheck-evidence/20261203-0f050ed/result.json)、[APK 与测试来源](reminder-header-recheck-evidence/20261203-0f050ed/build-provenance.json)。日志实时 PASS 与汇总可能重复，断言总数以 RESULT 为准，重复确认轮次不累加。
- [全部 15 张新截图](reminder-header-recheck-evidence/20261203-0f050ed/screenshots/)、[全部证据 SHA-256 清单](reminder-header-recheck-evidence/20261203-0f050ed/evidence-sha256.csv)。清单逐文件绑定本轮待测生产 SHA 和运行编号。截图字节未改动；文本日志只清理行末空白，原输出另存任务工作区。
- [独立测试代码](../tests/reminder/header/ReminderHeaderRecheck.java)、[独立验收配置](../tests/reminder/header-recheck.gradle)、[复现说明](../tests/reminder/header/README.md)。

执行过程中，首次 PowerShell 未给带点号的 Gradle 属性加整体引号，参数被拆开；随后改为固定测试类的独立配置。初次复用包含小组件宿主的完整验收配置时，Lint 出现 MissingClass 和 MissingPermission 额外诊断。最终改用独立标题测试包，并在**原始生产配置**重新 clean 构建得到 0 error、133 warning；本轮最终结果全部来自该生产 APK。[初始参数错误](reminder-header-recheck-evidence/20261203-0f050ed/logs/initial-cli-error.log)与[初始完整夹具配置输出](reminder-header-recheck-evidence/20261203-0f050ed/logs/initial-full-fixture-build.log)保留供追溯。未为消除诊断改动同步生产代码。

本次覆盖提醒标题相关场景及其实际时间保存/调度，没有据此宣称已验证所有机型、后台节电或远端同步行为。本次“提醒标题修复复测”结论为通过。

## C 同学的独立协助复核（保留 develop 已提交记录）

以下为苏可的独立执行结果，B 的 42 项设备断言与 15 张截图均来自前述 B 本人运行，两个运行的数字分别记录。

| 项目 | C 已提交的实际结果 |
| --- | --- |
| 验收提交 SHA | `0f050ed946e731a694a755455a791a8155aae4fb`（PR #7 HEAD） |
| 日期、设备及 Android 版本 | 2026-12-03；Pixel_2 / sdk_gphone64_x86_64；Android API 36；设备 GMT；JDK 21.0.10 / AGP 8.7.3 / Gradle 8.9 / compileSdk 34 |
| clean assembleDebug lintDebug | BUILD SUCCESSFUL in 1m 13s；40 actionable tasks: 40 executed |
| lint error / warning | XML 独立计数：0 Error / 132 Warning |
| 自动检查 | 提醒套件 51/51、源码检查 8/8、JVM 时间边界 26/26 |

C 的完整原始日志、新截图及数据库/AlarmManager 时间戳协助复核见 [苏可复测记录](members/c/pr7-recheck/README.md)。本段保留其已有结果，不计入 B 的独立场景统计。
