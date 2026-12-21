# GOLUX-TF-001 完成记录

PR: https://github.com/pingcong0901/Golux/pull/4
分支: claude/GOLUX-TF-001-ios-testflight
来源: Issue #3

## 做了什么
- 签名配置（`project.pbxproj` + `project.yml`）：`DEVELOPMENT_TEAM = 77LZWATM28`、`CODE_SIGN_STYLE = Automatic`、`INFOPLIST_KEY_ITSAppUsesNonExemptEncryption = NO`、App 类目设为旅行。
- Bundle ID 改为自定义设置 `GOLUX_BUNDLE_ID`（默认 `com.golux.app`）。CI 用仓库变量 `IOS_BUNDLE_ID` 覆盖，例如改成 `com.stellartechstudio.golux`。
- 新增共享 scheme `Golux.xcscheme`（含 GoluxTests）。以前仓库里没有 scheme，CI 跑不了 `xcodebuild -scheme`。
- 新增隐私清单 `PrivacyInfo.xcprivacy`：不追踪、不收集数据，声明 UserDefaults 的使用原因 CA92.1。
- 审核缺项自查：AppIcon 1024×1024 不带 alpha、LaunchScreen 自动生成、只支持 iPhone 竖屏、定位用途说明已有，没发现缺项。
- 新增 `ios/ci/ExportOptions.plist`：app-store-connect / upload / automatic / 77LZWATM28，不含证书和私钥。
- 新增 `.github/workflows/ios-testflight.yml`（macos-15）：
  - 先跑 `xcodebuild test`（GoluxTests）；
  - 测试通过、且三个 ASC Secrets 都在时，archive 后 exportArchive 上传 TestFlight，build number = run_number + offset；
  - 缺 Secrets 时打 warning 并跳过，不报错。
- 审读了 PR #2 的 iOS 代码（BookingView、ProfileView、GoluxStore、GoluxDemoStoreTests），没发现编译问题，Swift 代码没改。演示 ID 测试向量用 Python 复算过，与 Android 一致。

## 怎么验证
- PR 会自动触发 `iOS TestFlight / 编译与单元测试`，结果看 PR 的 Checks。
- 合并后在 Actions 手动运行 `iOS TestFlight`。Secrets 已配置时，TestFlight 里应出现新 build；没配置时，`testflight` job 会显示跳过提示。
- 本地已检查：YAML 能解析，内嵌 Python 能编译，plist 和 scheme XML 格式正确。
- 测试结果：
  - **编译与单元测试：通过**。PR #4 上的 `编译与单元测试` check run（id 156979947638，2026-12-21 17:39–17:43 UTC，macos-15）结论为 success，说明 iOS 工程能编译、GoluxTests 全部通过。代理只能看到 check 结论，看不到详细日志。
  - **archive / 上传 TestFlight：未测试**。PR 事件不会触发这一步，要合并后手动运行，且需要配好 Secrets。

## Secrets 核查结果
- **核查不了**：开发会话访问 `repos/.../actions/secrets` 被代理拒绝（HTTP 403），无法确认 `ASC_KEY_ID`、`ASC_ISSUER_ID`、`ASC_KEY_P8` 是否已经配置。
- 工作流运行时会自己检查。缺 Secrets 的话，Summary 里会写明缺哪几个；Secrets 的内容不会打印出来。
- API Key 角色需要选 **Admin**，自动签名要用它创建分发证书和描述文件。

## 新增依赖
- 无第三方依赖。工作流只用了 GitHub 官方的 `actions/checkout@v4` 和 `actions/upload-artifact@v4`。

## 遗留问题
- 第一次上传如果失败（签名、App 记录、build number 等问题），请把 Actions 日志贴到 Issue，我按日志修。
- Actions 提示 `actions/checkout@v4`、`upload-artifact@v4` 用的是 Node 20（目前只是 warning），以后可以升级大版本。
- App Store Connect 上需要先建好对应 Bundle ID 的 App 记录，否则上传会失败。
- 如果 TestFlight 里已经有手动上传的 build，请把变量 `IOS_BUILD_NUMBER_OFFSET` 设得比现有最大 build number 大，避免编号冲突。
- `com.golux.app` 是否被占用，要等第一次上传才知道。被占用的话，设置变量 `IOS_BUNDLE_ID=com.stellartechstudio.golux` 后重跑即可。
