# 提醒标题修复复测记录

本页用于记录 `showAlertHeader()` 由相对时间改为具体日期时间后的**新版本**验证。先填写实际执行结果，不沿用 `a9f5e1f` 的截图或数字。

| 项目 | 实际填写 |
| --- | --- |
| 验收提交 SHA | C 实测：`0f050ed946e731a694a755455a791a8155aae4fb`（PR #7 HEAD） |
| 日期、设备及 Android 版本 | 2026-12-03；Pixel_2 / sdk_gphone64_x86_64；Android API 36；设备 GMT；JDK 21.0.10 / AGP 8.7.3 / Gradle 8.9 / compileSdk 34 |
| `clean assembleDebug lintDebug` 结果 | C 已执行成功：BUILD SUCCESSFUL in 1m 13s；40 actionable tasks: 40 executed |
| lint error / warning | 本次生成的 XML 独立计数：0 Error / 132 Warning |

C 的完整原始日志、新截图及数据库/AlarmManager 时间戳协助复核见 [苏可复测记录](members/c/pr7-recheck/README.md)。C 的运行结果：提醒套件 51/51，源码检查 8/8，JVM 时间边界 26/26。下方逐场景表保留供 B 填写独立标题复测结果。

## 设备场景

| 场景 | 预期 | 实际结果与截图 |
| --- | --- | --- |
| 选择“两小时后” | 选择框预览时间与保存后标题表示同一日期、时刻；标题不误称“一小时后” | 待测 |
| 选择“明早 9 点” | 标题表示次日 9:00，提醒时间未被标题修改 | 待测 |
| 自定义未来时间 | 标题与选择时间一致 | 待测 |
| 取消提醒 | 标题和提醒图标消失 | 待测 |
| 已过期提醒 | 仍显示“已过期” | 待测 |
| 横竖屏与重开便签 | 标题表示的提醒时间一致 | 待测 |

建议同时查看系统保存的提醒时间戳或 AlarmManager 记录，确认本次修改仅影响标题显示，不影响调度。截图请存入本目录并在表格中填写相对链接。
