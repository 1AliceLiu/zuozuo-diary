# App Fair 上架申请进度

[English](APP_FAIR.md)

左左日记正在准备通过 **App Fair 免费上架 iOS App Store**。已于 2026-12-10 提交[首次申请介绍 #11](https://github.com/orgs/appfair/discussions/11)。目前尚未获得接收或上架批准，没有可供用户安装的 App Store 链接。

## 项目介绍

作者为 [1AliceLiu](https://github.com/1AliceLiu)，灵感来自小猫左左。作者不习惯用日历记事，希望有一个简洁、免费、离线的宠物记录工具。应用没有广告、付费功能、分析统计或开发者运营的用户账号。现有界面为简体中文，项目说明提供中英文版。

| 功能 | 已有原生 iOS 实现 |
| --- | --- |
| 宠物与食物 | 多宠物档案、食物管理、常用投喂预设 |
| 日常记录 | 投喂、称重、驱虫、就医、用药、状态，支持照片与备注 |
| 时间线 | 紧凑的类型、关键词、日期筛选，按时间展示记录 |
| 报告 | 可选月份／年份的体重折线图，按时段查询饮食与照护汇总，PDF 预览与下载 |
| 本地保护 | 设备身份验证、后台隐私遮罩、本地通知 |
| 数据迁移 | JSON／ZIP 备份恢复、照片备份、兼容的安卓备份导入 |

现有独立 iOS 工程在 [CI 48467842445](https://github.com/1AliceLiu/zuozuo-diary/actions/runs/48467842445) 中通过了 **18 项核心、13 项原生集成、4 项 UI 测试**。[预览图](IOS_PREVIEW.md)使用合成数据。这些结果不代表新的 Day 宿主已经通过测试。

## 授权与适配

本准备分支的自有源码、文档和素材改用 **GPL-2.0-or-later**，附完整 [GPLv2 条文](../LICENSE.txt)。作者保留版权，欢迎 fork 和共同开发，也允许符合 GPL 条件的收费再分发。历史版本标签和已发布安卓安装包不回写；第三方声明继续保留，包括 ZIPFoundation 的 MIT 许可证。

App Fair 要求标准 Day 项目，不能直接把现有 IPA 交给它重新签名。当前正在评估 Day 官方的 SwiftUI 嵌入方式，以保留已有功能及备份格式。生成项目骨架不等于完成适配。计划先申请 iOS，安卓已有单独的免费版本；这种分阶段方式是否接受，需要 App Fair 审核。网页版本必须如实说明功能，不会把项目介绍页当作完整日记应用。

计划使用的目录标识为 `Zuozuo-Diary`。同名 GitHub 组织／仓库、Publisher 授权、可复现发布、自动生成的项目网站、商店素材和目录 PR 均待完成。此次准备提交没有授予任何 Publisher 权限。

App Fair 要求接入的设置模块含在线目录与链接功能。日记和照片仍保存在本地；相关网络行为单独列在[隐私说明](PRIVACY.md)中，正式提交前还需按实际发行版复核。

## 上架前的步骤

1. **已提交**：[项目介绍 #11](https://github.com/orgs/appfair/discussions/11)，等待维护者确认 iOS 优先、SwiftUI 嵌入及网页初期范围是否可接受。
2. 建立符合要求的仓库，只向指定仓库授予 Publisher 权限。
3. 完成 Day 宿主并测试弹窗、照片、备份恢复、PDF、本地通知和解锁生命周期。
4. 发布项目网站、隐私和支持页面，准备准确的商店文案与真实尺寸截图。
5. 生成公开预发行版，固定源码提交和依赖；完成 App Fair 检查并提交目录 PR。
6. 经过 App Fair 与苹果审核后，再提供安装入口。

问题反馈：[GitHub Issues](https://github.com/1AliceLiu/zuozuo-diary/issues)。请使用虚构示例，不要在公开反馈中上传个人日记、照片、备份或凭据。

当前需要等待的是讨论 #11 中的迁移范围决定。现有原生 iOS 工程没有被未经验证的 Day 骨架替换；只有约定的实现和发布检查全部完成后，才会提交目录 PR。[中英文商店文案与审核说明](APP_FAIR_STORE.md)已为后续阶段准备好。

官方依据：[入门流程](https://appfair.org/docs/getting-started/)、[准入要求](https://appfair.org/docs/inclusion-criteria/)、[分发条款](https://appfair.org/marketplace/distribution/)。
