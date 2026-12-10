# 左左日记 iOS / Zuozuo Diary for iOS

原生 SwiftUI iPhone / iPad 版本，最低 iOS 17。功能对应 Android 1.3.1：离线多宠物档案、六类记录、照片、常用食物、热量计算、纵向时间线、月/年体重图、周/月饮食健康报告、PDF 预览保存、完整 ZIP 备份恢复、已有提醒和可选设备认证。

**这是 iOS 开发分支的源码与测试工程。没有苹果签名时，CI 输出的 `ZuozuoDiary-unsigned.ipa` 不能直接安装到 iPhone，也不是 TestFlight 邀请。安卓正式发行包不受影响。**

已完成 [真实界面与验证](../docs/IOS_PREVIEW.md)：18 项核心、13 项原生集成、4 项 UI 测试通过。本项目计划商店外分发，不上 App Store；目前未发布面向用户的 iOS 安装版本，安装条件见 [分发说明](../docs/IOS_DISTRIBUTION.zh-CN.md)。

## 没有 Mac 如何继续

项目的 [GitHub Actions](https://github.com/1AliceLiu/zuozuo-diary/actions) 在 macOS 构建环境中运行核心测试、iOS 真机目标的无签名编译、模拟器集成和 UI 测试，结果及截图可从对应运行记录的 `ios-build-and-test-results` 附件获取。GitHub 下载 Actions 附件通常需要登录。附件保留 14 天；需要时可重新运行工作流。

这能验证代码并生成待签名包，不能代替苹果签名。商店外的公开 IPA 需要用户自行签名；如果要由维护者签好、让用户通过手机安装链接安装，需要预登记设备的 Ad Hoc 分发及付费会员，受设备数量、签名有效期等条件限制。需由账号持有人处理注册、协议和证书。不要把 Apple ID 密码、私钥、证书密码、描述文件上传到仓库或 Issue。

只有普通 Apple ID 时，Apple 允许用 Xcode 的 Personal Team 在自己的设备上测试，但有设备/应用数量及短期描述文件限制，需要定期重新部署。这种方式需要可使用的 Mac，不是供所有用户直接下载的公开发行方式。参见 [Apple 账号说明](https://developer.apple.com/help/account/basics/about-your-developer-account)。

## 有 Mac 的开发者构建

安装 Xcode 16 或更新版本以及 [XcodeGen](https://github.com/yonaskolb/XcodeGen)，在仓库根目录运行：

```sh
swift test --package-path ios
cd ios
xcodegen generate
open ZuozuoDiary.xcodeproj
```

选中 `ZuozuoDiary` target，在 **Signing & Capabilities → Team** 选择自己的团队。若标识被占用，请在自己的 fork 修改 bundle identifier。选择 iPhone 模拟器运行；连接个人 iPhone 后按 Xcode 提示开启开发者模式、选择设备运行。请保留同一标识和签名身份以便后续更新，不要卸载有重要数据的版本来解决签名冲突。

Swift Package Manager 会获取固定版本 ZIPFoundation 0.9.21。iOS 使用该第三方库处理 ZIP，其 MIT 许可显示在应用关于页面，并随资源保留；项目其余代码继续适用根目录 [LICENSE.md](../LICENSE.md)。Android 构建流程不变。

## 从安卓迁移

1. 在 Android 正式版「宠物 → 导出完整备份（含照片）」保存 ZIP。
2. 把 ZIP 传到 iPhone 的「文件」应用，不要只传 PDF。
3. 在已安装的 iOS 版「宠物 → 从备份恢复」选择 ZIP。
4. 核对预览中的宠物、记录、照片等数量；先另存 iPhone 已有数据，再确认替换。

JSON 标识为 `zuozuo-diary`、version 1；ZIP 只含 `diary.json` 与 `photos/*.jpg`。iOS 导出也使用相同格式，可供安卓导入。导入限制为总解压数据 250 MB、单文件 16 MB，拒绝重复路径、目录穿越、符号链接、坏校验、未知格式及缺失/损坏照片。恢复先用新照片名写入，再原子提交数据；失败不覆盖原有记录。无自动云同步。

## 界面与系统能力

| 模块 | iOS 行为 |
| --- | --- |
| 今天 | 简短投喂摘要、六类快捷记录、沿用上一餐、今天时间线 |
| 记录 | 搜索、类型、可折叠且并排的起止日期、编辑/删除、照片 |
| 报告 | 置顶月/年两张体重折线图；下方连续的周期查询、食物明细与健康时间线 |
| 报告保存 | 在 PDFKit 中预览同一份文件，再点下载保存到「文件」；可隐藏费用或备注 |
| 宠物 | 紧凑分组列表、档案切换、常用食物、ZIP 备份、GitHub 免费入口 |
| 提醒 | 保留导入提醒及驱虫/复诊的下次提醒；完成、延后、跳过；称重要填写实际数据 |
| 隐私 | 系统照片选择器、离线存储、设备密码 / Face ID / Touch ID 认证 |

iOS 通知由系统管理，当前优先安排最近的 60 个待办；打开应用或更新记录后重新安排。用户长时间不打开应用时，后续重复事项不会无限自动补排。真机通知、设备认证和签名安装必须在实际设备验证；模拟器测试不能代表所有 iPhone。

## 工程结构与测试

- `Sources/ZuozuoCore/`：共享 Codable 模型、严格校验、周期汇总、提醒逻辑和原子存储 actor。
- `Tests/ZuozuoCoreTests/`：Android v1 格式样本和核心边界测试；样本只有合成演示数据。
- `App/`：SwiftUI 页面、系统能力、ZIP 处理、PDF 和资源。
- `AppTests/`：iOS 照片、ZIP、恢复失败、PDF 隐私与持久化测试。
- `UITests/`：独立临时目录中验证创建宠物、称重、重启持久化、四页与报告预览并截图。
- `project.yml`：XcodeGen 工程定义。生成的工程、构建目录、IPA、签名材料不提交。

CI 不依赖仓库秘密或签名身份，PR 工作流只给予读取仓库权限。调试演示数据只在 DEBUG 构建且显式传入测试参数时使用，正式 Release 首次启动为空。

## English

Native SwiftUI app for iOS 17+, matching the Android diary's offline pet profiles, six record types, photos, food presets/calories, timelines, monthly/yearly weight charts, period reports, PDF preview/export, ZIP backups and existing reminders. Device authentication is optional.

Run `swift test --package-path ios`, generate the Xcode project with XcodeGen, then select your own signing team in Xcode. GitHub macOS CI verifies the core, unsigned device build and simulator tests without credentials. An **unsigned IPA is not directly installable**. The project targets distribution outside the App Store: public IPAs require user signing; phone-based Ad Hoc installation requires paid membership and registered devices. User-facing iOS distribution has not been activated. Do not publish credentials or private signing material.

Android and iOS use the same version-1 JSON/ZIP backup format. Export a full ZIP on Android, transfer it to Files on iPhone, import and inspect the restore preview, then explicitly confirm replacement. Back up existing data first. PDF files cannot restore a diary. Data remains local; the app has no automatic cloud sync. Keep backups private.

The app's custom non-commercial collaboration terms remain in the root license. ZIPFoundation is separately MIT-licensed and retains its own notices. Physical-device signing, authentication and notification behavior require real-device validation.
