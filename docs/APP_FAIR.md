# App Fair submission status

[简体中文](APP_FAIR.zh-CN.md)

Zuozuo Diary is being prepared for a **free iOS App Store release through App Fair**. The [initial introduction was submitted as discussion #11](https://github.com/orgs/appfair/discussions/11) on 2026-12-10. It is not accepted or published yet. There is no App Store installation link at this stage.

## Project

Created by [1AliceLiu](https://github.com/1AliceLiu), inspired by the author's cat Zuozuo. This is a quiet, offline pet diary for people who prefer a simple chronological record to a calendar. There are no ads, paid features, analytics or developer-operated accounts. The interface currently uses Simplified Chinese; project documentation is available in Chinese and English.

| Feature | Existing native iOS implementation |
| --- | --- |
| Pets and food | Multiple pets, pet profiles, food catalogue and feeding presets |
| Records | Feeding, weight, deworming, vet visits, medication and observations; photos and notes |
| Timeline | Compact filters for type, keywords and dates; chronological event display |
| Reports | Selectable month/year weight charts, period-based diet and care summaries, PDF preview and export |
| Local protection | Device authentication, privacy cover and local notifications |
| Portability | JSON/ZIP backup and restore, including photos and compatible Android backups |

The existing standalone iOS app passed **18 core, 13 native integration and 4 UI tests** in [CI run 48467842445](https://github.com/1AliceLiu/zuozuo-diary/actions/runs/48467842445). [Preview images](IOS_PREVIEW.md) use synthetic data. Those results do **not** validate the new Day host.

## Licensing and migration

This preparation branch licenses original code, documentation and original assets under **GPL-2.0-or-later**, with the complete [GPLv2 text](../LICENSE.txt). Copyright remains with its authors. GPL-compliant commercial redistribution is allowed. Historical release tags and previously published Android packages are not rewritten. Third-party notices remain in place, including ZIPFoundation's MIT notice.

App Fair requires a standard Day project. We are evaluating Day's documented SwiftUI embedding to preserve the existing iOS features and backup format. A generated scaffold alone is not a complete adaptation. The intended initial submission is iOS; the separate Android app already has a free public release. Whether this staged approach is accepted is subject to App Fair's review. A web build must accurately describe its supported functions and must not claim to implement the native diary if it only provides project information.

Planned catalog token: `Zuozuo-Diary`. The required matching organization/repository, publisher installation, reproducible release, generated project website, store assets and catalog pull request are still pending. No publisher access has been granted by this preparation commit.

The required App Fair settings module includes online catalog/link functionality. The diary and its photos remain local; the prospective network behavior is described separately in the [privacy disclosure](PRIVACY.md). We will verify it against the actual release before submission.

## Release gates

1. **Submitted:** [initial project introduction #11](https://github.com/orgs/appfair/discussions/11); awaiting maintainer feedback on the iOS-first SwiftUI bridge and the limited initial web scope.
2. Establish the required repository and narrowly scoped App Fair Publisher access.
3. Complete and test the Day host, including sheets, photo selection, backup/restore, PDF export, notifications and authentication lifecycle.
4. Publish the generated website, privacy/support pages, accurate store metadata and real device-size screenshots.
5. Produce a public prerelease with a pinned commit and dependency lock files; run the App Fair checks and submit the catalog PR.
6. Obtain App Fair review and Apple review before presenting an installation link.

Support: [GitHub Issues](https://github.com/1AliceLiu/zuozuo-diary/issues). Please use synthetic data in public reports; do not upload your diary, photos, backups or credentials.

The current external dependency is the scope decision in discussion #11. The original native iOS app has not been replaced with the unverified Day scaffold. A catalog PR will only be made after the agreed implementation and release gates are satisfied. [Store copy and review notes](APP_FAIR_STORE.md) are prepared for that later stage.

Primary requirements: [Getting started](https://appfair.org/docs/getting-started/), [inclusion criteria](https://appfair.org/docs/inclusion-criteria/), [distribution terms](https://appfair.org/marketplace/distribution/).
