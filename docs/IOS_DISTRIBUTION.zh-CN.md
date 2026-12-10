# iOS 商店外分发说明

本项目的目标是：应用离线运行，宠物档案、记录和照片保存在用户手机；无需应用账号或服务器；不在 App Store 上架。分发方式和本地数据功能相互独立。

当前已完成界面和云端测试，尚未发布面向用户的 iOS 安装版本。手机安装链接所需的签名、设备登记和分发范围尚待确定；未配置或使用用户的苹果账号。

## 安装包的实际限制

GitHub 可以托管 IPA，但普通 iPhone 需要有效签名及对应的安装授权。普通个人 Apple 开发者账号，包括已付费会员，都不能自动让任意用户下载同一个 IPA 后直接安装。请不要将 CI 生成的 `ZuozuoDiary-unsigned.ipa` 标成「通用直装包」。

| 方式 | 用户如何安装 | 条件与限制 |
| --- | --- | --- |
| 公开 IPA，用户自行签名 | 下载后使用自己的苹果身份在电脑上签名并安装 | 用户有额外操作；普通免费账号通常需要 7 天续签，签名工具的安装及账号登录由用户本人完成 |
| Ad Hoc 注册设备 | 先提供设备标识，由维护者登记并签发适用于这些设备的安装包 | 需要付费 Apple Developer Program；每会员年度最多登记 100 台 iPhone；描述文件/签名需要维护，不适合作为无限量公开下载的通用包 |

Ad Hoc 包可以配合 HTTPS 托管的安装清单和手机安装链接，让已经登记的手机从网页确认安装，无需每个用户自己在电脑上签名；这仍不让未登记设备获得安装资格。[Apple：商店外 OTA 安装清单](https://help.apple.com/xcode/mac/current/en.lproj/devde46df08a.html)。

用户选择安装路径前，不进行证书创建、设备登记或签名密钥上传。开发者账号密码、验证码和私钥不要发到聊天、仓库或 Issue。

[Apple：注册设备与 Ad Hoc 分发](https://developer.apple.com/help/account/devices/devices-overview/)，[Apple：创建 Ad Hoc 描述文件](https://developer.apple.com/help/account/provisioning-profiles/create-an-ad-hoc-provisioning-profile/)。Windows 自用签名可查看 [Sideloadly 官方说明](https://sideloadly.io/)；这里只列出一种可选工具，不代表已在真实 iPhone 验证安装。

TestFlight 可用于测试，但构建会在 90 天后失效，外部测试有苹果审核要求，不能把它描述为永久有效的正式安装包。[Apple：TestFlight 概览](https://developer.apple.com/help/app-store-connect/test-a-beta-version/testflight-overview/)。特定地区的替代分发另有资格和地区限制，不作为本项目的通用分发前提。

## 数据仍保存在手机

- 应用代码没有服务器登录、远程数据库或自动云同步；记录保存在本机的应用私有目录。
- GitHub 链接由用户主动打开，和日记存储独立；使用记录、搜索、图表和本地 PDF 不依赖该链接。
- ZIP 备份只有用户主动导出才产生，文件去向由用户选择。ZIP 包含私密记录和照片，且未加密。
- 签名有效期影响应用能否继续启动，不会把日记改成在线存储。更新或续签应保持相同应用标识和签名身份；不要卸载已有数据的应用来处理冲突。
- 本机系统备份由设备设置控制，与应用的自动云同步不是同一项功能。

## English

The intended app is offline, stores diary data privately on the user's device, and will not be submitted to the App Store. GitHub can host an IPA, but an unsigned IPA is not universally installable. A standard personal developer account does not remove iOS signing requirements.

For a public IPA, users need to sign/install it with their own identity; free personal provisioning typically requires renewal after seven days. Ad Hoc distribution requires paid membership and prior device registration, limited to 100 iPhones per membership year. TestFlight is temporary testing, with 90-day build expiry. Distribution selection, credentials and physical-device installation remain separate from the completed local diary features.
