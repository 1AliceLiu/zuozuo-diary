# Zuozuo Diary · 左左日记

[简体中文](README.md) · **English**

| Today | Record timeline | Monthly / yearly weight | Pet settings |
| :---: | :---: | :---: | :---: |
| <img src="docs/images/today.png" width="190" alt="Today's feeding summary and quick entries"> | <img src="docs/images/records.png" width="190" alt="Search, filters and a vertical care timeline"> | <img src="docs/images/reports.png" width="190" alt="Independent monthly and yearly weight charts"> | <img src="docs/images/pets.png" width="190" alt="Pet profile and compact settings lists"> |

> Screenshots use demonstration data, not feeding advice. A fresh installation contains no sample records.

**Zuozuo Diary is a free, offline Android app for everyday pet-care records.** Keep feeding, weight, vet visits and observations in a simple timeline, then look back at how you have cared for your pet without filling a calendar with events.

[Download the APK for free](https://github.com/1AliceLiu/zuozuo-diary/releases/latest) · [Repository](https://github.com/1AliceLiu/zuozuo-diary) · [1AliceLiu](https://github.com/1AliceLiu)

Android 8.0+ · No ads · No account · No subscription · Local storage

## Why I made it

<img src="assets/zuozuo-avatar.png" width="88" align="right" alt="Comic portrait of Zuozuo">

This little app began with my cat **Zuozuo**, the cat in my avatar.

I do not enjoy logging everyday events in a calendar, but I still want to remember what he ate, how much he weighed, and when I last took care of something. I wanted a **simple, free place to jot things down**, so I made Zuozuo Diary.

I hope it helps you keep track of everyday life with your pets, too.

## Install on Android

1. Open this repository's [Releases page](https://github.com/1AliceLiu/zuozuo-diary/releases/latest).
2. Under **Assets**, download `zuozuo-diary-1.3.1.apk`. If no APK is available yet, wait for the author's release. **Source code.zip / tar.gz are source archives, not installers.**
3. Open the APK in your phone's file manager, allow that file manager to install apps when Android asks, and finish installation.
4. Open 「左左日记」 and add your first pet from Today / 「今天」. If needed, use Pet / 「宠物」 → Add to home screen / 「添加到手机桌面」.

The app currently has a **Simplified Chinese interface**; documentation is available in Chinese and English. A native iOS version is being developed and verified; see the [iOS guide](ios/README.md) for signing and installation requirements.

### Update without losing your records

1. In the old version, open Pet / 「宠物」 → Export full backup, including photos / 「导出完整备份（含照片）」. Keep the **ZIP backup** somewhere safe.
2. Download an official new APK and **install it over the existing app on the same phone**.
3. **Do not uninstall the old app or clear its data.** Updates with the same package name and signing identity continue using the existing records. No upload, re-entry or preliminary restore is needed.

Restore a backup only when you actually need to: restoring **replaces** the app's current records. A PDF cannot restore your diary. Official updates retain `com.zuozuo.diary` and the original signing identity. If Android reports a signature conflict, keep the old app and report the message instead of uninstalling it.

## Features

| Feature | What it does | Notes |
| --- | --- | --- |
| Multiple pet profiles | Name, species, breed, sex, birthday, arrival date and neuter status; switch the current pet | Browse each pet's records separately |
| Feeding records | One time per meal, multiple foods, category, name, amount offered and optional leftovers | Grams, kilograms, millilitres, bags, cans and pieces |
| Food calories | Enter package energy information in a meal form to see offered and known consumed calories | kcal/kg, kcal/100g, kJ/100g and kcal/serving; missing values are not guessed |
| Saved foods | Reuse saved food details or copy the previous meal | Editing a saved food does not rewrite past meals |
| Everyday care | Deworming, vet visits, medication, weight and observations, with notes and photos | Includes appetite, energy and stool observations |
| Record timeline | Browse, backdate, edit, delete and inspect entries | Filter by type, date range and keywords |
| Weight charts | Independently choose a month and a year for two line charts, then inspect the weigh-ins | Empty periods stay empty; one weigh-in is one point |
| Food and health reports | Weekly/monthly queries, food totals by name/category/unit, health events and entered medical costs | Grams and kilograms are combined; cans and other units remain separate; report queries are independent of the charts |
| PDF reports | Choose whether to include costs and private notes, preview pages, then download that same PDF | Includes the chosen monthly and yearly weight charts, without original photo attachments |
| Full backup and restore | ZIP containing records, saved foods, reminders and photos | Validates imports and confirms replacement; backups are not encrypted |
| Existing reminders | Review and complete, postpone or skip saved reminders; check notifications and send a test notification | The current UI has no create-reminder entry point; phone background policies affect delivery |
| Appearance and privacy | Icon navigation, compact settings, system dark mode and text size, optional device-lock authentication | No account or automatic cloud sync |
| Official source notice | A `1AliceLiu` GitHub free-download link in the header and settings | A provenance notice, not DRM or a technical resale block |

<details>
<summary>Food and care report module</summary>

<img src="docs/images/insights.png" width="320" alt="One connected module for period selection, food totals and health care">

</details>

## Your data

- Records stay on your phone; the app does not upload them to a server. Make backups: uninstalling, clearing data, or losing or damaging the phone can make unbacked records unrecoverable.
- ZIP backups contain private records and photos and are **not encrypted**. Keep them private; never attach personal backups to a public repository or Issue.
- An unrecorded event is not proof that nothing happened. Food offered is not necessarily food consumed. Calorie calculations use the package information you enter and do not replace veterinary advice.
- Android notifications and background restrictions affect reminders. Delivery is not guaranteed on every phone; more physical-device testing is still needed.

## Free downloads and copyright

Official APKs are free from [this project's Releases](https://github.com/1AliceLiu/zuozuo-diary/releases). **You do not need to buy an APK, download link, activation code or membership.** Sharing the official project link is welcome.

The custom [Free Use and Copyright Notice](LICENSE.md) permits free use of the official APK and restricts unauthorized resale. **Forks, modifications, public collaboration branches and Pull Requests are welcome.** Retain copyright and original-source notices and use the same terms; unofficial test APKs must be free and clearly identified. The author and contributors retain their respective copyrights. Commercial integration or paid distribution requires separate permission. **This is not a project licensed under MIT, Apache, GPL or another standard open-source license.**

A watermark or notice cannot technically prevent copying, repackaging or resale. Release assets include SHA-256 checksums so you can compare a downloaded file with the author's published copy.

## iOS version

A native iOS 17+ version is being developed and verified; see the [iOS build, migration and installation guide](ios/README.md). It shares the Android ZIP backup format. iPhone installation requires Apple signing; an APK or unsigned IPA is not directly installable on iPhone. The Android release remains available above.

See [real iOS screenshots and validation notes](docs/IOS_PREVIEW.md). The current delivery focuses on UI preview and testing; physical-device installation is deferred.

## Development and feedback

The app uses **native Android Java views**. A Python script invokes local Android SDK/JDK tools. The installed app needs no Python, Gradle, server or runtime third-party library.

```powershell
python build.py test
python build.py build
python build.py all
```

See [development notes](docs/DEVELOPMENT.md) for tool paths, tested versions, signing and tests. A locally generated signing key is different from the official key: do not use a personal build to update the official app on a phone with important records.

| Path | Purpose |
| --- | --- |
| `app/` | Android source, resources and Manifest |
| `tests/` | Core, Android integration and emulator UI checks; showcase data stays in memory |
| `assets/` | Zuozuo's comic avatar and attribution; no original photo |
| `docs/images/` | Real UI screenshots used in these READMEs |
| `build.py` | Local build and test script |
| `LICENSE.md` | Free-use and copyright terms |

You are welcome to [fork the project](https://github.com/1AliceLiu/zuozuo-diary/fork) and submit a Pull Request; see [Contributing](CONTRIBUTING.md). For bugs or suggestions, open an [Issue](https://github.com/1AliceLiu/zuozuo-diary/issues) with your phone model, Android/app versions and reproduction steps. Redact private details from screenshots. Maintainer publication steps are in the [Chinese GitHub upload guide](docs/GITHUB_UPLOAD.zh-CN.md).
