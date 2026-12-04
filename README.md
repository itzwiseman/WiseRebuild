# Wise Rebuild

An Android archive extractor built around **in-place extraction** — the archive is consumed
as it unpacks, so peak storage is closer to the largest single entry than to the whole
archive.

Wise Rebuild is a fork of [KaiHatch](https://github.com/biplov13b/KaiHatch) by Biplov Biswas,
which in turn ports the extraction model of [HatchZip](https://github.com/Fabiannez/HatchZip)
by xevrion. The extraction engine is theirs. The interface is not.

---

## What this fork changes

**A different design language — "bench instrument".**

| | Upstream | Wise Rebuild |
|---|---|---|
| Ground | blue-slate, soft gradients | ink black, flat plates |
| Accent | cyan / mint | brass, with verdigris as the "done" signal |
| Corners | 12–44 dp, pill nav | 2–8 dp, square rail |
| Type | sans throughout | heavy sans for statements, monospace for every number |
| Navigation | floating pill dock, circular companion button | full-width bolted rail, hairline dividers, sliding underline |
| Motion | bouncy springs, scale-morph | short mechanical slides, no overshoot |

Every corner radius in the app now comes from one scale (`ExpressiveShapes` and
`BenchShapes`), so changing the house style is a two-file edit rather than a hunt.

**Hardening carried over from review.**

- `allowBackup` is off. The resume journal stores the archive password in cleartext because
  an interrupted in-place extraction has to be resumable; that file has no business in a
  cloud backup, and it is useless on another device anyway.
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
publishes it to a rolling pre-release, so the download URL never changes:

```
https://github.com/<owner>/<repo>/releases/download/latest/WiseRebuild-latest.apk
```

A signed, versioned release is a separate manual workflow (`release-apk.yml`) that needs four
signing secrets. See `docs/RELEASING.md`.

---

## Before publishing a fork

1. Set `REPO_OWNER` and `REPO_NAME` in `app/src/main/java/com/wiserebuild/app/AppIdentity.kt`.
   The updater validates the APK's SHA-256, package id, versionCode, and signing certificate,
   but it still trusts the named repository to publish the right file.
2. Generate your own signing key. Do not reuse the upstream one — Android will refuse to
   update an installed app whose signing certificate changed.
3. Bump `versionCode` in `app/build.gradle.kts` for every release.

---

## Credits and licence

Extraction engine, recovery journal, and archive parsers: Biplov Biswas and the KaiHatch
project. Original in-place extraction concept: xevrion's HatchZip.

Licensed under the Apache License 2.0. See `LICENSE`, `NOTICE`, and `THIRD_PARTY_NOTICES.md`.
This fork is not affiliated with or endorsed by either upstream project.
