# MiCode Notes 小组维护成果

本仓库是 [MiCode/Notes](https://github.com/MiCode/Notes) 的课程维护版本。`master` 保留原始项目；**小组最终代码位于 [`develop`](https://github.com/ttt587/Notes/tree/develop)**，请从该分支查看源码和验收材料。

## 四人工作与成果

| 成员 | 维护内容 | 提交记录与说明 |
| --- | --- | --- |
| 钟萱（A） | 编辑页实时字数显示 | [PR #3](https://github.com/ttt587/Notes/pull/3)、[阅读说明](doc/members/a/阶段1：兼容同步+实时字数显示功能/README.md) |
| 胡嘉豪（B） | 快捷提醒、时间边界与设备测试 | [PR #4](https://github.com/ttt587/Notes/pull/4)、[实现与测试](doc/members/b/README.md) |
| 苏可（C） | 统一构建、同步模块兼容修复与质量检查 | [PR #2](https://github.com/ttt587/Notes/pull/2)、[质量报告](docs/member-c/phase2-build-quality.md) |
| 组长 | 便签置顶、批量操作、排序与集成验收 | [PR #5](https://github.com/ttt587/Notes/pull/5)、[实现说明](doc/members/leader/phase-two-pinning.md) |

## 从哪里查看证据

- [最终整体验收](doc/members/c/final-acceptance/README.md)：基于 `a9f5e1f`，含构建结果、API 36 测试、9 张截图和已知限制。
- [置顶功能测试记录](doc/members/leader/test-record.md)、[提醒功能测试记录](doc/members/b/test-record.md)。
- [原始架构包图](组长工作包/原始架构包图.puml)、[用例图](组长工作包/用例图.puml)、[置顶设计类图](组长工作包/置顶功能设计类图.puml)。
- [自动检查源码](tests/)；在 Windows 上运行 `powershell -ExecutionPolicy Bypass -File tests/verify-final.ps1` 可生成本机检查记录。

验收脚本依次运行源码质量检查和 26 项提醒时间边界测试，并把每项日志与提交 SHA 写入仓库外的 `../.work/final-verification/`。加 `-Build` 才运行完整 Android 构建与 lint；如 Python 或 JDK 未加入 PATH，可传入 `-Python 'Python.exe 的完整路径'`、`-JavaHome 'JDK 目录'`。设备测试及截图仍须按下方说明在专用模拟器执行。

## 构建与验证

准备 JDK 21、Android SDK 34 和 Gradle Wrapper 依赖后，在仓库根目录运行：

```powershell
.\gradlew.bat clean assembleDebug lintDebug --console=plain
python -m unittest discover -s tests/quality -p 'test_*.py' -v
```

提醒时间边界及设备验收命令见 [提醒测试说明](tests/reminder/README.md) 和 [置顶测试说明](tests/pinning/README.md)。设备测试会创建测试便签，请使用专用模拟器。

## 最新改动的验收状态

最终整体验收报告针对 `a9f5e1f`。之后 `develop` 又修改了提醒标题，使未过期提醒显示**实际设定的日期与时间**；该修改需要在当前提交上重新构建，并在模拟器核对“两小时后”和“明早 9 点”的选择框预览、保存后标题及提醒时间。完成前不把旧版整体验收结果当作此改动的运行证据。请将新结果补入 [提醒修复复测记录](doc/reminder-header-recheck.md)。

Google Tasks 远端同步依赖旧接口；现有验收只证明同步入口可打开，不宣称远端服务可用。完整限制见[最终验收报告](doc/members/c/final-acceptance/README.md)。
