# 最终整体验收材料（组员 C：苏可）

- 验收对象：`develop`，`a9f5e1f0a2205d3ec6faf7024343569572aaa0af`。
- 实际构建、安装及运行验收日期：2026-11-24。
- 材料整理与上传日期：2026-12-01。
- 范围：A 实时字数、B 快捷提醒、C 构建与兼容修复、组长置顶功能合并后的整体验收。
- 本次材料提交仅增加本目录文档、原始截图和界面 XML，不修改应用或测试代码。验收对象 SHA 与材料提交 SHA 分开记录：前者固定为上述提交，后者以本目录的 Git 提交历史为准。

## 1. 结论与证据类型

| 项目 | 证据类型 | 实际结果 |
| --- | --- | --- |
| `clean assembleDebug lintDebug` | 实际执行命令 | 成功；40 个任务执行；lint 0 error、132 warning |
| 置顶测试 APK 构建 | 实际执行命令 | 成功；52 个任务，22 executed、30 up-to-date |
| 组长置顶主验收 | 实际运行验证（API 36 instrumentation） | 43/43 通过 |
| 强停后置顶持久化验收 | 实际运行验证（API 36 instrumentation） | 2/2 通过 |
| 字数、提醒、图标、横竖屏、设置入口 | 实际运行验证（界面操作及 XML 核对） | 见第 4 节和截图 |
| AndroidRuntime、应用崩溃与 ANR | 实际运行验证（adb 日志筛查） | 本轮观察窗口未发现 Notes 致命崩溃或 ANR |
| 服务判空、令牌刷新、通知及广播兼容分支 | 源码检查 | 对应代码存在；不能由此推断远端同步接口可用 |

构建和测试命令的终端结果见 [results-excerpts.txt](results-excerpts.txt)。它们是从本次验收会话中保留的终端输出整理的摘录，**不是完整重定向日志**。截图及 `ui/` 中 XML 为验收时实际导出的文件，按原始内容提交；未用其他组员或其他版本的截图替代。

## 2. 构建和运行环境

| 项目 | 值 | 来源 |
| --- | --- | --- |
| 构建宿主 | Windows，PowerShell | 实际命令执行环境 |
| AGP | 8.7.3 | 根目录 `build.gradle` |
| Gradle | 8.9 | `gradle/wrapper/gradle-wrapper.properties` |
| JDK | 21.0.10 | 本机 Java 版本记录 |
| Java source / target | 8 / 8 | `build.gradle` |
| compileSdk / targetSdk / minSdk | 34 / 34 / 14 | `build.gradle` |
| AVD | Pixel_2（Pixel 2） | 本机 AVD 配置 |
| 运行系统 | Android API 36 | 运行时 `getprop ro.build.version.sdk` |
| ABI / 设备型号 | x86_64 / sdk_gphone64_x86_64 | adb 设备输出 |
| 系统镜像 | android-36 / google_apis_playstore / x86_64 | AVD 配置 |
| CPU / RAM | 4 核 / 2048 MB | AVD 配置 |
| 模拟器序列号 | emulator-5554 | adb devices |
| 安装包名 | net.micode.notes | Gradle applicationId |
| 通知和精确闹钟权限 | 按置顶 README 授予 | `pm grant` / `appops set` |

API 36 是运行环境，compileSdk 和 targetSdk 仍是 34。本轮使用团队 Gradle/AGP 环境生成 APK，不采用手工 aapt2/D8 构建代替团队构建。

## 3. 构建、安装与自动验收命令

在仓库根目录执行以下 PowerShell 命令。`GRADLE_USER_HOME` 使用本机可写缓存位置，仅为本地环境设置，不提交本地 SDK 路径或缓存。

```powershell
git fetch origin
git switch develop
git merge --ff-only origin/develop
git rev-parse HEAD
# a9f5e1f0a2205d3ec6faf7024343569572aaa0af

.\gradlew.bat clean assembleDebug lintDebug --stacktrace
# BUILD SUCCESSFUL in 1m 8s
# 40 actionable tasks: 40 executed

.\gradlew.bat -I tests/pinning/acceptance.gradle assembleDebug assembleDebugAndroidTest --stacktrace
# BUILD SUCCESSFUL in 26s
# 52 actionable tasks: 22 executed, 30 up-to-date

adb -s emulator-5554 install -r build/outputs/apk/debug/Notes-debug.apk
adb -s emulator-5554 install -r build/outputs/apk/androidTest/debug/Notes-debug-androidTest.apk
adb -s emulator-5554 shell pm grant net.micode.notes android.permission.POST_NOTIFICATIONS
adb -s emulator-5554 shell appops set net.micode.notes SCHEDULE_EXACT_ALARM allow
adb -s emulator-5554 logcat -c
adb -s emulator-5554 shell am instrument -w net.micode.notes.tests.pin/net.micode.notes.tests.PinInstrumentation
# PIN ACCEPTANCE: 43 passed; retained fixture id=1
adb -s emulator-5554 shell am force-stop net.micode.notes
adb -s emulator-5554 shell am instrument -w -e mode restart net.micode.notes.tests.pin/net.micode.notes.tests.PinInstrumentation
# RESTART ACCEPTANCE: 2 passed
```

本轮运行前清理了该测试模拟器内的旧应用和旧置顶测试 APK，再重新安装；此操作只针对模拟器测试数据。测试步骤依据仓库 [置顶验收 README](../../../../tests/pinning/README.md)。主验收覆盖数据库 v2/v3/v4 升级到 v5、正文/修改时间保持、默认未置顶、批量置顶/取消、文件夹与回收站过滤、排序、实际列表绑定与菜单分派，以及字数和提醒共存。43 个 PASS 名称在结果摘录中逐项列出。

### lint 数量

数量由实际生成的 `build/reports/lint-results-debug.xml` 按 `<issue severity>` 统计，0 error、132 warning。仓库配置 `abortOnError false`，所以**构建成功不能独自证明 lint 无 error**；本结论来自 XML 的独立计数。2026-12-01 整理时再次读取仍保留的 11 月 24 日 XML，数量一致。

| 主要 lint ID | 数量 |
| --- | ---: |
| RtlHardcoded | 34 |
| ContentDescription | 26 |
| TypographyEllipsis | 15 |
| UnusedResources | 9 |
| InflateParams | 6 |
| StaticFieldLeak | 6 |
| ApplySharedPref | 5 |
| 其他 warning | 31 |
| 总计 | 132 |

### APK 标识

- 路径：`build/outputs/apk/debug/Notes-debug.apk`。
- 大小：1,071,999 bytes。
- SHA-256：`7E5B17BD922A64D91F264E8BF156C78229E3B95C0345A2194C5E899B6BC9A13E`。
- 本材料不提交 APK、缓存、签名密钥或本地 SDK 配置。

## 4. 实际运行验证

| 场景及实际操作 | 结果 | 证据 |
| --- | --- | --- |
| 安装 APK 并冷启动列表 | install Success；启动 Status ok，耗时 2412 ms | 终端摘录；图 03 |
| 打开保留的置顶测试便签 | 正文 `abc123` + 换行 + `XYZ`，字数 9 | `ui/final-editor.xml`；图 02 |
| 编辑菜单 → Remind me | 显示两小时后、明早 9 点、一周后、自定义时间 | 图 04；`ui/quick-reminder-dialog.xml` |
| 点击 In 2 hours | 提醒头部和图标出现，字数仍为 9 | 图 05；`ui/reminder-applied.xml` |
| 编辑菜单 → Delete reminder | 提醒头部消失，字数仍为 9；主测试也核对持久化值为 0 | 图 06；`ui/reminder-cancelled.xml` |
| 置顶、取消、批量操作 | 主验收对应 PASS 全部成功，包含真实菜单分派及异步处理 | 43 项结果摘录 |
| 同一便签的置顶与提醒图标 | 两个图标同时显示；instrumentation 同时检查两者 View.VISIBLE | 图 01 |
| 编辑页转横屏 | 正文及换行保留，Characters: 9，NoteEditActivity 保持前台 | 图 07；`ui/editor-landscape.xml` |
| 返回横屏列表，再转回竖屏 | 置顶星标仍在；XML 中对应控件存在 | 图 08；`ui/list-landscape.xml`、`ui/list-portrait-after-rotate.xml` |
| 主菜单 → Settings | Settings 和同步账号控件显示，NotesPreferenceActivity 在前台 | 图 09；`ui/settings-page.xml` |
| 主菜单 → Sync（未配置账号） | 正常进入同步设置页，Sync account 可见 | `ui/sync-route-page.xml` |

图 01、02 由本轮运行的组长 instrumentation 导出；图 03–09 由随后实际界面核验导出。图 01 为创建提醒后状态，图 03 为自动测试取消提醒后的状态，二者属于不同测试步骤。

### 关键截图

图 01：置顶与提醒图标共存。

![置顶与提醒图标共存](screenshots/01-pinned-with-reminder.png)

图 02：置顶便签正文、实时字数与提醒共存。

![字数与提醒](screenshots/02-pinned-note-word-count-reminder.png)

图 03：自动验收后竖屏列表，置顶保留。

![竖屏列表](screenshots/03-final-list-portrait.png)

图 04：快捷提醒选项和具体时间。

![快捷提醒](screenshots/04-quick-reminder-dialog.png)

图 05：选择快捷提醒后。

![创建提醒](screenshots/05-reminder-applied.png)

图 06：取消提醒后。

![取消提醒](screenshots/06-reminder-cancelled.png)

图 07：横屏后正文与字数保持。

![横屏编辑页](screenshots/07-editor-landscape.png)

图 08：横屏后列表置顶保持。

![横屏置顶](screenshots/08-list-landscape-pinned.png)

图 09：设置与同步页面。

![设置同步页](screenshots/09-settings-sync-page.png)

### 崩溃检查

本轮曾在 instrumentation 前清空日志，并在后续界面验收开始前再次清空。最后读取 `logcat -d AndroidRuntime:E '*:S'`、按 Notes 包名筛选进程死亡和 ANR、读取 crash buffer。记录为 `ANDROID_RUNTIME_ERRORS=NONE`、`NOTES_FATAL_OR_ANR=NONE`、`CRASH_BUFFER_NOTES_MATCHES=NONE`；当时 Notes 进程 4524 存活。结论限于本轮测试观察窗口，不代表长期稳定性认证。

## 5. 源码检查（与实际运行验证分开）

以下是对验收提交源文件的阅读核对。不能将这些检查写成云端请求成功、异常路径已在设备触发，或本轮执行了旧阶段的源码回归脚本。

| 文件（仓库根目录起） | 源码检查结论 |
| --- | --- |
| `src/net/micode/notes/gtask/remote/GTaskSyncService.java` | 空 Intent 分支先退出，返回 START_NOT_STICKY |
| `src/net/micode/notes/gtask/remote/GTaskClient.java` | 失效令牌刷新路径返回递归获取的新结果 |
| `src/net/micode/notes/gtask/remote/GTaskASyncTask.java` | 保留通知渠道、按系统版本设置 PendingIntent 标志及通知权限判断 |
| `src/net/micode/notes/ui/NotesPreferenceActivity.java` | 保留 Android 13+ RECEIVER_NOT_EXPORTED 注册分支 |
| `build.gradle` | 统一 AGP/SDK 配置；lint abortOnError false，需要独立统计 XML |

43+2 项置顶测试虽然覆盖部分数据层及界面逻辑，但通过 instrumentation 在实际 API 36 设备进程内执行，属于“实际运行验证”，不是仅搜索源码字符串。

## 6. 已知限制与后续关注

1. Google Tasks 使用旧接口。本轮证明设置/同步入口能正常打开；没有账号登录、远端数据交换成功的证据，不宣称云同步可用。
2. 2 项 restart 测试通过 am force-stop 验证数据库置顶和修改时间持久化；不能替代设备重启、提醒恢复或到点触发测试。本轮也不把组员 B 先前的测试记为 C 本轮执行。
3. 当前运行证据来自单一 API 36 x86_64 模拟器和英文系统。其他 Android 版本、实体机、中文输入、无障碍及长时间运行不由本轮结论覆盖。
4. 提醒权限按 README 预先授予。本轮没有重新验收拒绝通知权限、拒绝精确闹钟权限等所有分支。
5. 图 04 的 In 2 hours 选择项显示具体的两小时后时间；图 05 随后头部显示 In 1 hour。这是实际观察到的相对时间显示，可能与小时取整有关；本轮未诊断或修改 `NoteEditActivity.showAlertHeader()` 的文案逻辑，也没有据此宣称闹钟触发时间错误。需精确核对时应比对保存的时间戳与系统闹钟，而非只看相对文字。
6. 仍有 132 条 lint warning，主要涉及 RTL、无障碍描述和静态引用；没有通过本轮修改关闭规则。JDK 21 编译 Java 8 的弃用提示、`tests/pinning/AndroidManifest.xml` 旧式 package 属性提示均未阻断构建。
7. 本目录保留终端结果摘录、真实截图和 UI XML，不提供不存在的完整原始终端重定向日志。复核时可按第 3 节重新执行。

## 7. 文件与审计

- `README.md`：本报告、环境、命令、结果、证据类型与限制。
- `results-excerpts.txt`：构建、43+2 项验收及崩溃筛查终端输出摘录。
- `screenshots/`：9 张原始 PNG。
- `ui/`：13 份原始 uiautomator XML，便于核对文字、控件和横竖屏。
- `evidence-sha256.csv`：PNG 与 XML 的 SHA-256；复制入仓库时逐项与原导出文件比较一致。

历史阶段材料仍在 `docs/member-c/`，其结果对应旧提交；最终整体验收请以本目录标明的 `a9f5e1f` 为准。
