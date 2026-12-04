# Wise Rebuild

An Android archive extractor built around **in-place extraction** — the archive is consumed
as it unpacks, so peak storage is closer to the largest single entry than to the whole
archive.

[![Build APK](https://github.com/itzwiseman/WiseRebuild/actions/workflows/latest-apk.yml/badge.svg)](https://github.com/itzwiseman/WiseRebuild/actions/workflows/latest-apk.yml)
[![Latest APK](https://img.shields.io/github/v/release/itzwiseman/WiseRebuild?label=APK&sort=semver)](https://github.com/itzwiseman/WiseRebuild/releases/latest)

## Install

Download the newest build and open it on the phone:

```
https://github.com/itzwiseman/WiseRebuild/releases/latest/download/WiseRebuild-latest.apk
```

That URL never changes — it always resolves to the latest release. Requires Android 7.0
(API 24) or newer. The build is debug-signed, so it installs over earlier builds of itself
but not over a differently-signed copy; uninstall once if you switch sources.

Wise Rebuild is inspired by the progressive in-place extraction concept demonstrated by
[HatchZip](https://github.com/Fabiannez/HatchZip) by xevrion. It is an independent Android
implementation — the idea is shared, the code and the interface are its own.

---

## Design language — iOS system sheet

| | |
|---|---|
| Ground | true black / `#F2F2F7` grouped, flat |
| Accent | the iOS system tints — blue, green, indigo, pink, orange |
| Corners | 10 / 12 / 16 / 20 / 28 dp, squircle icons |
| Type | Apple's text scale (34 / 28 / 22 / 20 / 17 / 15 / 13 / 11) |
| Navigation | 49 dp tab bar, translucent material, tint-only selection |
| Motion | critically damped springs, `FastOutSlowIn` |

Every corner radius in the app now comes from one scale (`ExpressiveShapes` and
`BenchShapes`), so changing the house style is a two-file edit rather than a hunt.

Colour is split into paired light and dark roles rather than derived from one ramp, because
iOS treats both modes as first-class and expects the same structural contrast in each. Icons
use a true superellipse (`|x/a|⁵ + |y/b|⁵ = 1`), not a rounded rectangle — the difference is
invisible at 4 dp and obvious at 44 dp.

**Hardening.**

- `allowBackup` is off, and the archive password in the resume journal is sealed with an
  AES-256-GCM key that never leaves the Android Keystore. The journal still has to be readable
  after a crash for a resume to work, but a copied journal file opens to nothing without that
  key — which is also why a resume on another device asks for the password again.
- Backup and device-transfer rules exclude every domain explicitly.
- Repository identity lives in one file (`AppIdentity.kt`) instead of being scattered through
  the updater and the About card.

---

## How in-place extraction works

Ordinary extraction needs room for the archive **and** everything inside it. A 1 GB archive
holding 2 GB of files wants roughly 2 GB free before you start.

Wise Rebuild processes eligible entries in reverse physical order:

1. Read the archive index, check that the destination provider supports seekable
   read-write, positional writes, truncation, and `fsync`.
2. Work backwards from the end of the file.
3. Extract an entry, verify its CRC32, `fsync` the output.
4. Commit a recovery checkpoint to disk and `fsync` the journal.
5. Only then truncate the consumed region off the source archive.

The ordering in steps 4–5 is the whole safety story. If the process dies at any point, the
journal describes exactly which regions have been destroyed and which outputs were verified,
so recovery can either resume or rebuild a usable ZIP from what remains.

**This mode is destructive.** The original archive is progressively shrunk and cannot be
recreated in full. Standard mode exists for when the archive matters more than the space.

### Supported

| Format | Standard | In-place |
|---|---|---|
| ZIP / ZIP64 / JAR / APK | yes | yes (STORED and DEFLATE) |
| TAR (uncompressed) | yes | yes |
| 7z (non-solid) | yes | yes* |
| 7z (solid) | yes | no |
| TAR.GZ / TGZ / GZ | yes | no |

\* depends on archive layout and destination provider capability.

---

## Build

Requirements: JDK 17+, Android SDK with API 36, Android Studio or Gradle 9.

```bash
./gradlew :app:assembleDebug
./gradlew :app:testDebugUnitTest
```

Release signing reads `KEYSTORE_PATH`, `STORE_PASSWORD`, `KEY_ALIAS`, and `KEY_PASSWORD` from
the environment and falls back to `my-upload-key.jks` in the project root. Neither keystore is
committed, so a clean checkout builds debug with AGP's generated key and produces an unsigned
release APK if no upload key is present.

### Build on GitHub instead

Push to `main` and you are done. `.github/workflows/latest-apk.yml` builds a debug APK and
publishes it as a versioned release, so both URLs are stable:

```
newest, always current:
https://github.com/<owner>/<repo>/releases/latest/download/WiseRebuild-latest.apk

a specific build:
https://github.com/<owner>/<repo>/releases/download/v1.0.<run>/WiseRebuild-latest.apk
```

Each build stamps `versionCode` and `versionName` from the workflow run number, which is what
lets the in-app updater see a newer version and install it over the running one. Releases
older than the newest five are pruned automatically.

A signed, versioned release for distribution is a separate manual workflow (`release-apk.yml`)
that needs four signing secrets. See `docs/RELEASING.md`.

---

## Before publishing your own build

1. Set `REPO_OWNER` and `REPO_NAME` in `app/src/main/java/com/wiserebuild/app/AppIdentity.kt`.
   The updater validates the APK's SHA-256, package id, versionCode, and signing certificate,
   but it still trusts the named repository to publish the right file.
2. Generate your own signing key. Android refuses to update an installed app whose signing
   certificate changed, so a key you do not own will strand every existing install.
3. Bump `versionCode` in `app/build.gradle.kts` for every release.

---

## Credits and licence

Inspired by xevrion's HatchZip. Licensed under the Apache License 2.0 — the full attribution
record for every component and prior work lives in `NOTICE` and `THIRD_PARTY_NOTICES.md`.
