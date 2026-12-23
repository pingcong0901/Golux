# Golux

高端出行 App，一个 App 四种角色：**客户 · 司机 · 公司 · 平台**。原生 iOS（SwiftUI）+ 原生 Android（Jetpack Compose），支持中文 / English / Bahasa Melayu。

| 角色 | 五大页面 |
|---|---|
| 司机 | 首页 · 讯息 · 订单 · 财务 · 我 |
| 公司 | 首页 · 讯息 · 订单 · 定位 · 我 |
| 客户 | 首页 · 讯息 · 景点 · 行程 · 我 |
| 平台 | 首页 · 讯息 · 订单 · 用户 · 我 |

平台端：**首页**看全局数据（GMV、客户/司机/公司数、订单状态）和待审核；**订单**可按订单号、客户或司机 ID 搜索全部订单；**用户**分客户/司机/公司三类，可搜索 ID、审核司机和公司入驻。

每个客户、司机、公司、平台 Admin 和订单都有唯一 ID，规则见 [docs/ID-SPEC.md](docs/ID-SPEC.md)。设计规范见 [docs/DESIGN.md](docs/DESIGN.md)。

## 目录

```
shared/strings.json     三语文案（唯一来源）
tools/gen_strings.py    生成两端的多语言资源
android/                Android 工程（Kotlin, Compose, minSdk 26）
ios/                    iOS 工程（SwiftUI, iOS 17+, Xcode 16+）
docs/                   ID 规范、设计规范
```

## 运行

**Android**：用 Android Studio 打开 `android/`，或者：

```bash
cd android
./gradlew :app:assembleDebug          # 构建
./gradlew :app:testDebugUnitTest      # 单元测试 + 页面截图渲染
./gradlew :app:recordPaparazziDebug   # 在 JVM 上渲染主要页面截图（无需模拟器）
```

公司「定位」页使用 Google 地图，请在 `android/local.properties` 加入 `MAPS_API_KEY=你的key`（不要提交到仓库）；没有 key 时显示本地示意地图，不会空白。

Android 页面截图见 [docs/screenshots](docs/screenshots)（中文全量，`android-en-*` 英文、`android-ms-*` 马来文、`android-ms-small-*` 马来文小屏）。

**iOS**：用 Xcode 16 打开 `ios/Golux.xcodeproj`，选择模拟器运行。若打不开，可用 XcodeGen：`brew install xcodegen && cd ios && xcodegen`。

**iOS 自动测试与 TestFlight**：GitHub Actions 工作流 `.github/workflows/ios-testflight.yml`（macOS 15）先跑 `xcodebuild test`（GoluxTests），通过后用 App Store Connect API Key 自动签名、打包并上传 TestFlight。需要的 Secrets：`ASC_KEY_ID`、`ASC_ISSUER_ID`、`ASC_KEY_P8`；可选变量 `IOS_BUNDLE_ID`、`IOS_BUILD_NUMBER_OFFSET`、`IOS_TESTFLIGHT_ON_PUSH`、`XCODE_VERSION`（说明见工作流文件开头）。

## 当前状态

**演示版（Demo）**：不连网、不接后端，数据来自内置的固定演示数据（`GoluxStore`，人物与公司均为虚构）。客户预订（车型、费用明细、模拟支付）→ 公司指派 / 司机接单 → 开始 / 完成行程 → 司机收入 → 平台搜索与审核，四个角色在同一台设备上状态一致；「我」→「重置演示数据」可一键恢复。演示脚本见 [docs/DEMO-GUIDE.md](docs/DEMO-GUIDE.md)。

下一步是接入后端（登录、真实订单、推送、支付）。插画与图标为自制素材，见 [design/art](design/art/README.md)。
