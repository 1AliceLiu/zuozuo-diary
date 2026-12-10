# 参与共同开发 / Contributing

欢迎 fork、修复问题、改善界面和文档，以及提交 Pull Request。本分支采用 [GPL-2.0-or-later](LICENSE.md)，完整许可证见 [LICENSE.txt](LICENSE.txt)。新贡献按相同许可证发布，贡献者保留版权；第三方内容保留其独立声明。

## 提交步骤

1. Fork `1AliceLiu/zuozuo-diary`，克隆自己的 fork，为每个改动新建分支。
2. 先查已有 Issues；较大的功能或界面调整可以先提 Issue 沟通，减少重复工作。
3. 保持改动集中，参考 [开发说明](docs/DEVELOPMENT.md) 构建；至少运行 `python build.py test`。界面改动请在独立模拟器检查并附演示数据截图。
4. 提交 PR，说明解决的问题、具体改动和验证结果。不要上传私钥、签名密码、真实宠物记录或个人备份。
5. 保留原作者、贡献者的版权和项目来源，继续使用相同授权说明。贡献者保留自己贡献的版权，合并授权见 LICENSE。

分享协作测试安装包（Android APK / iOS IPA）时，请遵守 GPL 的源码和修改声明要求。建议清楚标注「非官方修改版 / 测试版」、修改者与原项目链接，并核对平台的签名要求。这些建议不增加 GPL 以外的许可限制。自行构建的签名不等于官方签名，不要通过卸载有个人数据的正式应用来测试覆盖安装。iOS 开发与测试见 [iOS 指南](ios/README.md)。

## English

Forks, fixes, UI/documentation improvements and Pull Requests are welcome. This branch uses [GPL-2.0-or-later](LICENSE.md), with the complete text in [LICENSE.txt](LICENSE.txt). Contributors retain copyright; new original contributions use the same license and third-party notices must be preserved.

1. Fork the repository, clone your fork and create a branch for each focused change.
2. Check existing Issues; discuss larger features or UI changes before investing substantial work.
3. Follow [development notes](docs/DEVELOPMENT.md), run at least `python build.py test`, and check UI changes on an isolated emulator with demo-data screenshots.
4. Describe the problem, change and validation in your PR. Never submit signing keys, passwords, real pet records or personal backups.
5. Preserve copyright/source notices and the same terms. Contributors keep copyright in their own work; the contribution permission is described in LICENSE.

When sharing collaborative test packages (Android APK / iOS IPA), comply with the GPL source and change-notice requirements. We recommend clear unofficial/modified labels, modifier attribution and a source link, and checking platform signing requirements. These recommendations impose no additional license restrictions. A personal signing key is not the official key: do not uninstall a personal-data-bearing official installation merely to test a different build. See the [iOS guide](ios/README.md) for Apple-platform development and testing.
