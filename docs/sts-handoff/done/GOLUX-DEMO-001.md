# GOLUX-DEMO-001 完成记录

PR: https://github.com/pingcong0901/Golux/pull/2
分支: claude/GOLUX-DEMO-001-demo-polish

## 做了什么
- **演示数据（A）**：`GoluxStore` 双端改为可重复播种：固定 ID（`GoluxId.demo` / `GoluxID.demo`，格式与校验位不变）、固定虚构电话、虚构公司名、马来西亚高端出行场景；「我」→「重置演示数据」；欢迎页与「关于」标注演示版。司机开始 / 完成行程同步「行程中」；司机上线开关与司机列表在线状态统一；完成行程只记一次收入。
- **客户预订（B）**：三语占位提示、常用地点快捷填入、空值拦截（不再写死 "Kuala Lumpur"）、时间（1 小时后 / 3 小时后 / 明天 09:00 / 自选日期时间）、车型（轿车 / MPV / 商务车，座位上限）、费用明细、「确认与支付」模拟支付步骤（标注演示、不扣款）、成功页订单号与「查看订单」；订单详情显示车型与支付方式。
- **司机 / 公司 / 平台（C）**：提现确认 + 成功弹窗；Android 无 `MAPS_API_KEY` 时公司「定位」显示本地示意地图 + 司机列表（在线 / 行程中 / 离线）。平台搜索、审核沿用原功能，已在测试中覆盖新订单可被搜索。
- **界面（D）**：7 个景点自制插画、统一品牌图标（iOS 1024 + Android 自适应）、「通知 / 隐私 / 帮助 / 关于」内容页、聊天三语自动回复、`price_from` 去掉「起」、Android 小屏文字自动缩小。
- **交付（E）**：`docs/DEMO-GUIDE.md`；`docs/screenshots/` 66 张（中文全量 27、英文 13、马来文 13、马来文小屏 13）。

## 怎么验证
- `cd android && ./gradlew :app:assembleDebug :app:assembleRelease :app:testDebugUnitTest`
- `./gradlew :app:recordPaparazziDebug` 重新渲染截图（输出在 `app/src/test/snapshots/images/`，复制到 `docs/screenshots/`）。
- 手动演示步骤见 `docs/DEMO-GUIDE.md`。
- 测试结果：
  - Android：**通过**，76 个测试 0 失败（`GoluxIdTest` 5、`GoluxStoreTest` 5、截图 66）。
  - iOS：**未测试**。本环境没有 macOS / Xcode，Swift 工具链下载被网络策略拦截，代码未编译、`GoluxTests`（含新增 `GoluxDemoStoreTests`）未运行。
  - APK 未在真机 / 模拟器上安装启动（环境无模拟器）；`aapt2 dump badging` 确认包名 `com.golux.app`、启动 Activity、自适应图标。

## 构建产物
- Debug APK（可直接安装）：`android/app/build/outputs/apk/debug/app-debug.apk`
- Release APK：`android/app/build/outputs/apk/release/app-release-unsigned.apk`（R8 压缩后约 2.7 MB）。**未签名**：仓库没有签名配置，keystore 只能通过 Secrets 提供，未签名包不能直接安装。
- 产物不入库，需要在本地或开发会话里重新构建。

## iOS / TestFlight 还缺什么
- 一台装 Xcode 16 的 Mac（或带 macOS runner 的 CI）。
- Apple Developer 账号、Distribution 证书、App Store 描述文件、App Store Connect API Key（只通过 Secrets / 钥匙串提供，不入库）。
- 在 App Store Connect 建 App（Bundle ID `com.golux.app`）。具备后：Xcode → Product → Archive → Distribute → TestFlight。

## 新增依赖
- 无（App 无新增依赖）。插画渲染脚本使用开发机已有的 Node + Playwright，不进入 App。

## 遗留问题
- iOS 需要在 Mac 上编译并运行 `GoluxTests`，重点看 `BookingView`（新预订流程）、`ProfileView`（内容页 / 重置）、`GoluxStore`。
- 三语逐页检查只在 Android（Paparazzi 截图，含 360dp 小屏马来文）上做过；iOS 未看实机效果。
- 演示数据的时间相对启动时刻计算（如「1.5 小时后接机」），日期会随演示当天变化，内容和顺序不变。
- 客户新建订单的 ID 仍按规则实时生成（每次不同），演示数据里的固定 ID 不受影响。
- 公司指派给其他司机（非演示司机 Ahmad Faiz）时，司机端看不到该单——这是正确行为，演示脚本里写明指派给 Ahmad Faiz。
