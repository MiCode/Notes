# 苏可：PR #7 构建与提醒实际时间复核

- 实际测试日期：2026-12-03（北京时间）。
- 实际测试提交：`0f050ed946e731a694a755455a791a8155aae4fb`，PR #7 的 `docs/final-navigation-and-verification` 分支 HEAD。
- 其中提醒标题修复来自 `ede5fd92f014225d8b9053d4c5719e220e67b97d`。
- 负责人：苏可（C）。本材料为本轮新执行结果和新截图，不沿用 `a9f5e1f` 的结果。
- 本材料提交只修改文档和证据，应用与测试代码均保持测试 SHA 原样。

## 1. 结果

| 检查 | 本轮实际结果 | 证据 |
| --- | --- | --- |
| 标准 `clean assembleDebug lintDebug` | BUILD SUCCESSFUL in 1m 13s；40 tasks executed；exit 0 | [完整日志](logs/build.log) |
| lint XML 独立统计 | 0 Error / 132 Warning | [本轮 XML](logs/lint-results-debug.xml) |
| 提醒 instrumentation APK 构建 | BUILD SUCCESSFUL in 42s；31 executed / 21 up-to-date | [完整日志](logs/reminder-build.log) |
| 现有提醒设备验收默认模式 | RESULT: 51 passed, 0 failed | [完整日志](logs/reminder-device.log) |
| PR #7 的 verify-final 脚本 | 源码质量 8/8；JVM 时间边界 26/26；各命令 exit 0 | [源码检查](logs/quality-source.log)、[JVM 测试](logs/reminder-jvm.log) |
| 标题、数据库时间与系统闹钟比对 | 三者表示同一时刻，横屏后保存的时间戳保持 | [时间核对记录](timestamp-evidence.json)、图 1/2 |
| AndroidRuntime | 本轮清空日志后至设备验收和标准 APK 检查结束，无错误输出 | [原始输出](logs/android-runtime.log) |

`reminder-device.log` 同时包含测试进度和结尾再次打印的累计结果，不能把重复 PASS 行计作更多测试；以最后的 **51 passed, 0 failed** 为准。

`crash-buffer.log` 保留了模拟器系统 `com.google.android.bluetooth` 的 HCI 初始化 native 崩溃。该文件不为空，但没有 Notes 包名记录；本报告的无 AndroidRuntime 错误结论针对 Notes 本轮运行，不把系统蓝牙进程错误算作应用错误，也不删除这部分原始证据。

## 2. 运行环境与 APK

| 项目 | 本次值 |
| --- | --- |
| 宿主 | Windows / PowerShell |
| JDK | Java 21.0.10 |
| AGP / Gradle | 8.7.3 / 8.9 |
| compileSdk / targetSdk / minSdk | 34 / 34 / 14 |
| AVD | Pixel_2（Pixel 2），4 核 / 2048 MB |
| Android / ABI | API 36（Android 16）/ x86_64 |
| 设备型号 / 序列号 | sdk_gphone64_x86_64 / emulator-5554 |
| 系统镜像 | google_apis_playstore / android-36 / x86_64 |
| 设备时区 | GMT（模拟器时间比北京时间少 8 小时） |
| 系统 fingerprint | google/sdk_gphone64_x86_64/emu64xa:16/BE2A.250530.026.D1/13818094:user/release-keys |
| 标准 APK 大小 | 1,071,982 bytes |
| 标准 APK SHA-256 | 71FA6AD8C71C3666FBEC314B8FF890726F0207BB100C2AFEE79F350642D534A2 |

先保存标准构建 APK，再按仓库既有提醒验收配置生成带 debug WidgetHost 的设备测试版本；该配置只增加验收入口。51 项运行完成后重新覆盖安装同一提交的标准 APK，再检查标题、数据库和系统闹钟。图 1/2 来自恢复后的标准 APK，图 3/4 来自本轮实际运行的提醒验收。

## 3. 命令

在上述测试提交的干净工作区运行，Gradle 缓存设为本机可写目录：

```powershell
git fetch origin
git fetch origin pull/7/head
git rev-parse HEAD
# 0f050ed946e731a694a755455a791a8155aae4fb

.\gradlew.bat clean assembleDebug lintDebug --stacktrace --console=plain
# 保存标准 APK 与 lint XML 后再构建测试版本：
.\gradlew.bat -I tests/reminder/acceptance.gradle assembleDebug assembleDebugAndroidTest --stacktrace --console=plain

adb -s emulator-5554 install -r build/outputs/apk/debug/Notes-debug.apk
adb -s emulator-5554 install -r build/outputs/apk/androidTest/debug/Notes-debug-androidTest.apk
adb -s emulator-5554 shell pm grant net.micode.notes android.permission.POST_NOTIFICATIONS
adb -s emulator-5554 shell appops set net.micode.notes SCHEDULE_EXACT_ALARM allow
adb -s emulator-5554 shell appwidget grantbind --package net.micode.notes --user 0
adb -s emulator-5554 logcat -c
adb -s emulator-5554 shell am instrument -w net.micode.notes.test/net.micode.notes.tests.ReminderInstrumentation

# 单独执行 PR #7 脚本中的源码和 JVM 检查；标准构建已经在前面执行：
.\tests\verify-final.ps1 -OutputDirectory <本机输出目录>
```

本轮没有修改 `build.gradle`、验收脚本或 Java 源码来取得通过结果。JDK 21 编译 Java 8 的弃用警告仍存在，构建无错误。`build.gradle` 的 `abortOnError false` 仍存在，因此 lint 0 error 的结论来自 XML 计数，不仅依据 Gradle exit 0。

## 4. 提醒实际时间的协助复核

### 实际运行证据

1. `quickUiTests` 在设备上真正打开快捷选择框并点击三个预设，随后通过 `WorkingNote.load(...).getAlertDate()` 读取实际数据库值，与当时 `QuickReminder.calculate(...)` 结果比较。两小时后、明早 9 点、一周后的 `quick-choice-0/1/2-saved-immediately` 全部通过；比较容差为 60 秒，用于跨分钟操作，不是标题字符串断言。
2. 三个预设的取消持久化检查全部通过；`custom-month-end-callback-timestamp` 对指定自定义日期的回调时间做精确相等比较并通过。
3. 本轮还实际通过 `real-background-alarm-notification`、`notification-opens-existing-alert`、`alert-dismiss-clears-notification`，说明短延时测试闹钟完成了系统触发流程。
4. 默认验收最后保留的两小时后测试夹具：便签 ID **4**，测试 SharedPreferences 保存 `date=1796269140000`；随后恢复标准 APK，直接用 `run-as` 导出 SQLite 快照并以 Python sqlite3 只读查询：`SELECT _id,alert_date FROM note WHERE _id=4`，得到 `(4,1796269140000)`。
5. 同一标准 APK 中 `dumpsys alarm` 的活动 `RTC_WAKEUP` 为 `origWhen 1796269140000`、`origWhen=2026-12-03 03:39:00.000`，接收器为 `net.micode.notes/.ui.AlarmReceiver`，window=0。显示头部为 `December 3 at 3:39 AM`，和 GMT 的数据库时间、系统闹钟时间一致。
6. 旋转到横屏后再次导出数据库，只读查询仍是 `1796269140000`，头部仍表示 12 月 3 日 03:39。图 1/2 和原始 XML 均为新抓取。

这证明本轮所测预设、日期回调及保留夹具的实际时间没有因标题显示修复而偏移。标准 APK 的完整数据库快照仅用于本地核对，不提交；公开记录只含测试便签 ID、提醒时间及对应系统闹钟片段。

### 源码检查（与实际运行分开）

对比 `a9f5e1f` 与测试提交：`QuickReminder.java`、`ReminderScheduler.java`、`WorkingNote.java` 无差异。标题修复只将 `showAlertHeader()` 的未来提醒文案从 `getRelativeTimeSpanString` 改为 `formatDateTime`，读取的仍是 `mWorkingNote.getAlertDate()`，没有在该方法新增保存时间或重算预设的逻辑。这是源码结论，设备结论另由上面的时间戳和 51 项实际验收支撑。

## 5. 本轮新截图

图 1：标准 APK 的未来提醒具体时间，GMT 12 月 3 日 03:39。

![新标题与实际提醒](screenshots/c-header.png)

图 2：同一便签横屏后，标题表示同一时刻。

![横屏标题保持](screenshots/c-header-landscape.png)

图 3：本轮快捷选择预览（设备 GMT）。预览时为 01:38，两小时后为 03:38；和默认测试最后重新准备夹具时的 03:39 是两次独立计算，不应混作同一次选择前后比对。

![本轮快捷预览](screenshots/02-quick-options.png)

图 4：明早预览为 12 月 4 日 09:00，保存后标题也为 12 月 4 日 09:00；对应 quick-choice-1 数据检查通过。

![本轮明早标题](screenshots/03-tomorrow-saved.png)

## 6. 范围和限制

- 本报告完成 C 的构建、lint、环境记录和协助核对实际提醒时间；组员 B 在 `doc/reminder-header-recheck.md` 中逐场景填写的独立标题复测仍应由 B 汇总，本报告不把其中待填项全部改成通过。
- 本轮不沿用旧版 43+2 或旧截图作为新结果；51 是本次现有提醒套件的实际结果，8 是源码检查，26 是 JVM 断言，三类分开统计。
- 没有完整重跑权限拒绝、inexact、真实设备重启和全部过期提醒显示场景。默认验收预授予通知、精确闹钟和小组件绑定权限。
- 当前结果只对应测试 SHA 和单一 API 36 GMT 模拟器；不同语言、时区、实体机与云端同步不据此宣称全面通过。
- 本轮只提交结果材料，不修改或合并其他人的功能实现。
