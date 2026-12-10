# GitHub 上传与发布指南（给第一次发布的你）

目标仓库：[`1AliceLiu/zuozuo-diary`](https://github.com/1AliceLiu/zuozuo-diary)。本指南说明公开源码和发布安卓安装包的步骤，也可用于之后的版本更新。

**当前状态**：v1.3.1 已发布，下面的首次上传步骤保留作参考，不要重新创建或覆盖该标签。当前 App Fair 准备分支新增 GPL 完整条文、隐私及申请说明，应按更新后的 `UPLOAD_MANIFEST.txt` 上传；旧的源码 ZIP 不包含这些新材料。iOS 上架步骤见 [App Fair 申请进度](APP_FAIR.zh-CN.md)。

## 两份材料分别做什么

| 材料 | 用途 | 放在哪里 |
| --- | --- | --- |
| `github-upload/zuozuo-diary-v1.3.1/` 或源码上传 ZIP | README、源码、公开展示图和文档 | 仓库的 Code 页面 |
| `github-release/v1.3.1/` 或发布附件 ZIP | 正式 APK、SHA-256 校验文件、安装说明 | 仓库的 Releases 附件 |

APK 不需要放进 Git 历史。GitHub Releases 专门用于向用户提供安装文件；GitHub 自动生成的 Source code.zip 只是源码压缩包。[GitHub 官方说明](https://docs.github.com/en/repositories/releasing-projects-on-github/about-releases)。

## 第一步：创建仓库

1. 登录你自己的 GitHub，确认用户名是 `1AliceLiu`。
2. 新建仓库，名称填写 `zuozuo-diary`，简介可写：`免费、离线的 Android 宠物照护记录应用，灵感来自小猫左左。`
3. 选择 Public，让别人可以访问和下载。已有 README、LICENSE 和 .gitignore，不要让 GitHub 再自动生成一套。
4. 创建后应得到 `https://github.com/1AliceLiu/zuozuo-diary`。

## 第二步：上传源码材料

对新手，直接使用网页的 **uploading an existing file / Add file → Upload files** 即可：

1. 解压源码上传 ZIP，打开里面的 `zuozuo-diary-v1.3.1` 文件夹。
2. 把**里面的文件和文件夹**拖入上传区，保持 `app/`、`tests/`、`docs/images/` 等目录结构。
3. 确认 README.md 在仓库根目录，不要上传成 `github-upload/.../README.md`，也不要只上传一个 ZIP。
4. 确认 `.gitignore`、`LICENSE.md` 和新 GPL 分支的 `LICENSE.txt` 也在根目录；更新时使用新的分支和提交说明，不覆盖历史发布标签。
5. 查看首页：四张功能图应能打开，English 链接应跳到英文说明。

如果你已经习惯 Git，也可以在准备好的源码目录初始化并提交、添加 remote 后推送；不要直接对原始工作目录执行 `git add .`。

## 第三步：发布安装包

1. 打开仓库 **Releases → Create a new release**。
2. 新建标签 `v1.3.1`，目标选择刚上传源码的默认分支。
3. 标题填写 `左左日记 / Zuozuo Diary v1.3.1`，发布说明可复制 `github-release/v1.3.1/RELEASE_NOTES.md`。
4. 从发布附件目录上传 `zuozuo-diary-1.3.1.apk`、`SHA256SUMS.txt` 和 `INSTALL.zh-CN.md`。
5. 确认附件齐全后发布。访问 Releases/latest 并实际下载 APK，核对 SHA-256 后再分享链接。

发布前，README 中的仓库、Issues、Releases 链接尚未生效，这是因为仓库和 Release 还没创建。发布后这些预设地址才会正常工作。

## 这次应该上传哪些文件

源码包已经按白名单整理，具体列表见 `UPLOAD_MANIFEST.txt`：

```text
README.md
README.en.md
LICENSE.md
CONTRIBUTING.md
.gitignore
build.py
app/                       Android 源码、资源、Manifest
tests/                     当前保留的测试与展示图生成器
assets/README.md
assets/zuozuo-avatar.png    漫画头像，不是原始照片
docs/DEVELOPMENT.md
docs/GITHUB_UPLOAD.zh-CN.md
docs/images/               仅演示数据截图
UPLOAD_MANIFEST.txt
```

本机旧版设计稿、过程文档、历史界面测试和调试截图继续留在原工作目录，不在这份公开包里。

## 这些不能上传

| 内容 | 原因 |
| --- | --- |
| `.signing/`、密钥库、密码、私钥 | 泄露后别人可能伪装官方签名；丢失后你也无法给旧用户正常覆盖更新 |
| `build/`、`.tools/`、缓存、临时目录 | 包含本机路径、调试文件、测试产物和可能的私人数据 |
| 个人备份 ZIP、diary.json、照片附件、导出的个人报告 | 真实私人记录，不属于项目展示材料 |
| 根目录的原始头像照片 | 本次只公开漫画头像，不公开原始照片 |
| 日志、历史 APK、测试 APK | 用户只需要 Releases 中的正式版本，测试包不应当作安装包传播 |

**.gitignore 只帮助 Git 忽略文件，不会替网页上传过滤私密文件。** 所以网页上传时也只使用已经整理好的源码包。若曾把私钥推送到公开仓库，仅删除文件不能清除历史；应立即停止发布并处理密钥泄露。

## 免费来源标识与许可

- 应用顶部、宠物设置里均提供 `1AliceLiu` 的 GitHub 免费下载入口；当前入口链接作者主页 `https://github.com/1AliceLiu`，仓库发布后可从主页进入项目。
- README 提供本仓库 Releases 地址，告诉用户不需要购买安装包、激活码或会员。
- 新版本使用 `GPL-2.0-or-later`，同时上传完整 `LICENSE.txt` 和中英文 `LICENSE.md`。官方免费下载，作者保留版权，允许符合 GPL 条件的收费再分发；历史版本不回写。App Fair 申请见 [发布准备](APP_FAIR.zh-CN.md)。
- 水印与条款不能技术性阻止复制、改包或转售。保持官方签名、公布 SHA-256、持续提供免费入口，能帮助用户辨认原版。
- GitHub 公共仓库仍允许平台条款范围内的查看与 fork，不能承诺「禁止任何人 fork」。[GitHub 许可说明](https://docs.github.com/en/repositories/managing-your-repositorys-settings-and-features/customizing-your-repository/licensing-a-repository)。

## 以后更新

1. 保管好项目外的原始签名备份，不要重新生成正式私钥。
2. 修改 Manifest 的版本名和递增的 versionCode，同时更新构建输出名称、应用版本文字、README 和发布说明。
3. 先在测试模拟器验证覆盖更新与 ZIP 备份，不要拿有重要记录的手机做卸载测试。
4. 新建对应版本的 tag 和 Release；保留旧版 Release，方便追溯。
5. 每次重新生成 APK 后都重新计算校验文件，不能沿用旧版 SHA-256。
