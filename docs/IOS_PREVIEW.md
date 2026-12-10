# iOS 界面与验证

左左日记的原生 iOS 17+ 版本，功能对应 Android 1.3.1，当前位于 `feature/ios-app` 开发分支。这里展示 iPhone 16 Pro 模拟器运行的真实画面，记录和头像均为公开演示素材。

| 今天 | 记录 | 报告 | 宠物 |
| :---: | :---: | :---: | :---: |
| <img src="ios-preview/today.png" width="190" alt="iOS 今天页"> | <img src="ios-preview/records.png" width="190" alt="iOS 记录页"> | <img src="ios-preview/reports.png" width="190" alt="iOS 月度与年度体重图"> | <img src="ios-preview/pets.png" width="190" alt="iOS 宠物设置"> |

| 饮食与健康 | PDF 预览 |
| :---: | :---: |
| <img src="ios-preview/insights.png" width="280" alt="连续的饮食与健康汇总模块"> | <img src="ios-preview/pdf-preview.png" width="280" alt="PDF 先预览再下载"> |

下载本分支源码后，可在电脑打开 [截图浏览页](ios-preview/index.html) 切换、放大查看。这是截图浏览器，不是在 Windows 运行 iOS 模拟器。

## 对应功能

- 多宠物档案、饮食/驱虫/就医/用药/体重/状态六类记录、照片与检查单、常用食物。
- 饮食包装热量换算、已记录投喂汇总；缺失数据不猜测。
- 搜索、类型和并排起止日期筛选、记录详情、编辑和删除。
- 月份与年份分别选择的体重图；周/月查询连接食物明细、紧凑健康统计及事件时间线。
- PDFKit 预览后下载同一份报告，费用和个人备注可隐藏。
- 与安卓共用 version 1 完整 ZIP 格式，恢复前展示数量并确认替换；照片恢复使用新文件名后原子提交。
- 已有照护提醒、完成/延后/跳过、称重必须填实际体重、可选设备认证和窗口级隐私遮罩。

## 测试说明

构建与测试由仓库的 [iOS 工作流](https://github.com/1AliceLiu/zuozuo-diary/actions/workflows/ios.yml) 在 macOS 上运行，包括 Foundation 核心测试、iPhone 目标无签名构建、iOS 模拟器集成测试及 UI 测试。具体测试计数及最新验证提交以工作流记录和本次交付说明为准。

历史 [验证记录](https://github.com/1AliceLiu/zuozuo-diary/actions/runs/48467842445) 对应代码提交 `295c4c2`：**18 项核心测试、13 项原生集成测试、4 项 UI 测试全部通过，0 失败**。iPhone 目标无签名构建通过。本页六张截图均来自该轮 iPhone 16 Pro 模拟器运行。当前 App Fair 准备分支另改了“关于”中的授权文字；新 Day 宿主尚未完成，需单独验证。

测试覆盖 Android JSON 往返、单位换算、空白/坏数值、文本长度、日期周期、ZIP 路径与校验、照片缺失/损坏、失败恢复保留旧记录、首次读取完成前拒绝写入、PDF 隐私与多页长备注、通知去重和串行同步、后台锁定、食物增删、重启后持久化，以及页面与 PDF 预览截图。

当前优先交付界面和测试结果，**没有发布可直接安装的 iPhone 正式版本**。CI 中的 unsigned IPA 仍需苹果签名。真实 iPhone 的通知、Face ID / Touch ID、后台行为及签名安装尚需实机验证。原安卓 Release 与签名未改动。

现计划通过 App Fair 申请免费上架 App Store。本页为独立原生工程的历史验证，新的 Day 宿主需另行测试；发布进度见 [iOS 分发说明](IOS_DISTRIBUTION.zh-CN.md)。

构建、数据迁移和安装条件详见 [iOS 开发说明](../ios/README.md)。
