# GOLUX-FE-001 完成记录

PR: https://github.com/pingcong0901/Golux/pull/5
分支: claude/GOLUX-FE-001-frontend-complete

## 做了什么
- 账号：手机号 + 验证码（演示 123456）登录、注册（客户 / 司机 / 公司）、审核门禁（待审核 / 被拒可重新提交 / 停用）、演示快捷账号、编辑资料、退出登录、注销账号
- 客户：订单进度条（含司机已到达）、打电话 / 发讯息、取消原因、行程评价、常用地址
- 司机：已到达上车点、导航（Android Google 地图 / iOS Apple 地图）、近 7 日收入图、银行账户、提现选账户、我的评价、证件与车辆
- 公司：司机管理（添加 / 停用 / 恢复）、营收（7 日图、分成、结算记录）、改派司机
- 平台：用户详情（审核、停用 / 恢复、相关订单）、发布公告
- 通用：讯息未读红点、订单 / 审核 / 公告通知、三语文案（shared/strings.json 新增约 134 个键）
- Android 与 iOS 两端同构（GoluxStore 函数名一致）

## 怎么验证
- Android：`cd android && ./gradlew testDebugUnitTest`
  - 测试结果：通过（AccountFlowTest 15、GoluxIdTest 5、GoluxStoreTest 5、ScreenshotTest 47、LocaleScreenshotTest 57）
  - 截图：docs/screenshots/android-*.png（新增 33 张）
- iOS：PR 上的「iOS TestFlight / 编译与单元测试」（macOS runner）
  - 测试结果：通过（24 个测试，其中新增 AccountFlowTests 15 个），TEST SUCCEEDED
- 手动：按 docs/DEMO-GUIDE.md 第 2、3 节走一遍

## 新增依赖
- 无

## 遗留问题
- 没有真实短信、支付、推送和后端；数据重启即恢复（演示版设计）
- iOS 没有截图测试（云端无 Mac 模拟器截图流程），UI 需要在 TestFlight 上目测
- Paparazzi 中文截图里的星期 / 日期仍是英文格式（截图工具的区域设置问题，真机正常）
