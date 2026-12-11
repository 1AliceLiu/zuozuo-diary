# 开发说明 / Development notes

## 技术与范围

这是 Android 原生 Java 应用，Python 仅用于调用本机 JDK、Android SDK 工具。没有 Gradle 工程或后端服务。发行 APK 不包含测试程序、演示记录和 Python 运行环境。

已验证环境：Windows、Python 3.14.6、JDK 25.0.3、Android 平台 `android-37.0`、Build Tools `36.0.0`。应用 minSdk 26 / targetSdk 35；Android 8.0+ 可安装。源码中的 API 用 `--release 8` 编译。

脚本默认路径来自维护者本机，请在其他电脑设置自己的路径，例如：

```powershell
$env:ZUOZUO_JDK = 'C:\Program Files\Android\Android Studio\jbr'
$env:ZUOZUO_SDK = "$env:LOCALAPPDATA\Android\Sdk"
python build.py test
python build.py build
python build.py all
```

`test` 运行核心 Java 断言；`build` 先测试再生成 APK；`all` 额外生成 Android instrumentation 测试 APK。构建会暂存到本机临时目录，以兼容 Windows 中文路径。不要将本机输出、签名文件或临时目录上传到仓库。

## 签名与数据

- 官方包名为 `com.zuozuo.diary`。作者使用同一私钥签名，发布时递增 `versionCode`。
- 首次本地构建会在 `.signing/` 生成你自己的签名材料。它不能替代作者的正式签名，也不能覆盖手机里的官方安装包。
- 请仅在独立模拟器测试自编译包，不要为测试而卸载保存了个人数据的正式应用。
- 维护者必须在仓库之外安全备份 `.signing/`，它不能放进 Git、Release、上传 ZIP 或截图。

## 测试与展示图

```powershell
python build.py all
# 将正式 APK 和 build/device-tests.apk 安装到独立测试模拟器后：
adb -s emulator-5580 shell am instrument -w com.zuozuo.diary.tests/com.zuozuo.diary.DeviceTests
adb -s emulator-5580 shell am instrument -w com.zuozuo.diary.tests/com.zuozuo.diary.ShowcaseScreenshots
python tests/navigation_ui.py
python tests/pets_ui.py
python tests/report_order_ui.py
```

`DeviceTests` 使用隔离的测试目录验证存储、备份、照片、PDF、通知和图表；通知测试要求模拟器通知权限已开启。UI 检查脚本固定使用本机 `emulator-5580`，其中 `tests/today_ui.py` 的 ADB 路径也需按自己的 SDK 修改。部分界面脚本需要先在模拟器中准备记录，不是无条件可运行的 CI 测试。

`tests/reports_ui.py` 会检查保存的 PDF，额外使用 PyMuPDF；普通构建和核心测试不需要它。`tests/upgrade_backup.py before` / `after` 通过真实 ZIP 备份比较覆盖安装前后的数据，不要在中间手动增删记录。

`ShowcaseScreenshots` 将演示记录仅放入 Activity 的内存中，生成六张展示图后恢复页面状态，不调用 `Store.save`。图保存在测试模拟器的应用外部文件目录 `showcase/`；维护者检查后复制到 `docs/images/`。演示数据不进入正式 APK。

已验证的 1.3.2 构建有 104 项核心断言，170 项 Android 集成断言，以及年度体重点选和演示链接检查。实体机覆盖仍有限；不要把单一模拟器检查表述为所有机型都通过。

记录表单调整后的 `DeviceTests` 检查六类记录的输入字号、紧凑按钮、标签关联、多行文本和草稿恢复；另检查饮食常用入口顺序、增删食物，以及编辑后保留旧热量数据。模拟器需已有至少一只宠物；测试数据仅存入隔离目录，不保存到用户日记，六类表单截图保存在应用外部文件目录的 `integration-tests/record-forms/`。`calorie_ui.py`、`calorie_draft_ui.py`、`weekly_energy_ui.py` 是旧版界面的历史验证脚本（含已移除的热量输入和目标入口），不适用于当前界面；历史热量的存储、统计和备份由核心及 Android 集成测试覆盖。

## 许可与协作

源码可按 [LICENSE.md](../LICENSE.md) 进行非商业学习、fork、修改、构建和协作测试，允许保留版权与来源、沿用同一条款公开分享修改后的源码并提交 PR。免费协作测试 APK 须明确标注为非官方版本；商业整合和收费分发仍需另获许可。具体流程见 [贡献指南](../CONTRIBUTING.md)。

## English summary

Native Java Android views; Python orchestrates local SDK/JDK tools. Verified on Windows with Python 3.14.6, JDK 25.0.3, Android platform `android-37.0` and Build Tools `36.0.0`. Set `ZUOZUO_JDK` and `ZUOZUO_SDK` to your own paths, then run the commands above. The installed application needs none of those development tools.

Local builds generate a private `.signing/` identity. Never publish it, and never uninstall a personal-data-bearing official app merely to install a differently signed development build. Official release signing is private to the author.

Run device tests only on an isolated emulator. UI scripts use `emulator-5580`, require a local SDK path and sometimes prepared records. The PDF UI check additionally uses PyMuPDF. Showcase records stay in memory and are not part of the production APK. Public screenshots must not contain a personal diary or backup. Physical-device coverage remains limited.

See the root license and [contribution guide](../CONTRIBUTING.md). Non-commercial forks, modified-source sharing under the same terms and PRs are welcome. Free collaboration APKs must be clearly identified as unofficial; commercial integration and paid distribution still require separate permission.
