# 提醒标题独立复测

本测试通过实际菜单、快捷选项与自定义 NumberPicker 输入操作，读取可见标题、重新加载数据库及 dumpsys alarm。覆盖三个未来时间、逐项取消、旋转、重开和过期标题。生产代码使用 `0f050ed946e731a694a755455a791a8155aae4fb`，2026-12-03 的最终运行有 42 个断言通过。

仅用于专用 API 36 模拟器，会创建一条带独立运行编号的测试便签。输入使用 Accessibility 的焦点、文本设置、滚动和实际屏幕点击；不通过反射修改产品 Calendar，也不直接调用提醒菜单处理方法。

从仓库根目录复现（JDK 21，SDK 已配置）：

```powershell
# 生成独立测试 APK，保存到 clean 操作之外
.\gradlew.bat -I tests/reminder/header-recheck.gradle assembleDebug assembleDebugAndroidTest --console=plain
Copy-Item build/outputs/apk/androidTest/debug/Notes-debug-androidTest.apk ../.work/HeaderRecheckTest.apk

# 用原始生产配置生成实际被测应用
.\gradlew.bat clean assembleDebug lintDebug --console=plain
adb -s emulator-5556 install -r build/outputs/apk/debug/Notes-debug.apk
adb -s emulator-5556 install -r ../.work/HeaderRecheckTest.apk

adb -s emulator-5556 shell cmd alarm set-timezone Asia/Shanghai
adb -s emulator-5556 shell settings put system time_12_24 24
adb -s emulator-5556 shell cmd locale set-app-locales net.micode.notes --user 0 --locales zh-CN
adb -s emulator-5556 shell pm grant net.micode.notes android.permission.POST_NOTIFICATIONS
adb -s emulator-5556 shell appops set net.micode.notes SCHEDULE_EXACT_ALARM allow
adb -s emulator-5556 shell am instrument -w -e tested_sha 0f050ed946e731a694a755455a791a8155aae4fb -e run_id unique_run_id net.micode.notes.test/net.micode.notes.tests.ReminderHeaderRecheck
adb -s emulator-5556 pull /sdcard/Android/data/net.micode.notes/files/header-recheck/unique_run_id ../.work/new-header-evidence
```

每次替换 `unique_run_id`，并先核对真实生产 SHA；不要给变更后的代码继续贴旧 SHA。JSON 输出记录实际 UI 预览、保存标题、预期/数据库毫秒值、旋转重开后的值与时区。自定义预览含年份、保存标题省略当前年份，日期时分相同即符合预期。过期标题通过准备已有过去时间戳的便签验证。
