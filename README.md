# Wise Rebuild

An Android archive extractor that unpacks an archive **in place** — it consumes the archive as
it extracts, so you need room for the files, not for the files *and* the archive.

If your phone has 2 GB free and you want to open a 1 GB ZIP holding 3 GB of photos, the
ordinary answer is "not enough space." Wise Rebuild works backwards through the file, writes
each entry out, verifies it, and only then trims the part of the archive it has already
consumed. Peak storage ends up near the size of the largest single file instead of the whole
archive.

[![Latest release](https://img.shields.io/github/v/release/itzwiseman/WiseRebuild?label=release&sort=semver)](https://github.com/itzwiseman/WiseRebuild/releases/latest)
[![Build](https://github.com/itzwiseman/WiseRebuild/actions/workflows/latest-apk.yml/badge.svg)](https://github.com/itzwiseman/WiseRebuild/actions/workflows/latest-apk.yml)

## Install

- **Release build** — [download the latest release](https://github.com/itzwiseman/WiseRebuild/releases/latest).
- **Development build** — the newest APK from the [Actions workflow](https://github.com/itzwiseman/WiseRebuild/actions/workflows/latest-apk.yml)
  is rebuilt from `main` on every push. Download it from that run's *Artifacts* section. Newer,
  occasionally rougher, kept for 30 days.

Android 7.0 (API 24) or newer. Release builds are signed with a stable key, so they update in
place. Development builds are debug-signed — newer, occasionally rougher, and they will not
install over a release build without uninstalling once. Pick one channel and stay on it.

## What it does

**Extract without doubling your storage.** Rebuild mode chews the archive from the end and
frees the space as it goes. A 4 GB archive of 6 GB of files fits in a phone that could never
hold both.

**Survive a crash mid-extract.** Every completed file is logged with its CRC32 before the
archive is trimmed, and the journal is flushed to disk first. Kill the app, lose power, run out
of battery — reopening it resumes from the last verified entry instead of starting over or
leaving you with a half-written folder.

**Know before you start.** The planner reads the archive, works out what the extraction will
cost, and tells you whether rebuild mode is safe on the free space you actually have.

**Standard extraction when the archive matters.** Not every job should destroy its source.
Standard mode leaves the archive untouched and behaves the way you expect.

**Everything else you reach for.** Archive preview before extracting, a file browser, a hex
viewer, compression, extraction history, dark and light themes, five accent colours, and 30+
languages.

## How in-place extraction works

1. Read the archive index and check that the destination can seek, write at an offset, truncate,
   and `fsync`.
2. Work backwards from the last entry.
3. Extract an entry and verify its CRC32.
4. Flush the output, then commit a recovery checkpoint to disk.
5. Only then cut the consumed region off the source archive.

Steps 4 and 5 in that order are the whole safety story. Because the checkpoint is durable
before anything is destroyed, a crash at any point leaves a journal that says exactly which
regions are gone and which files were verified — enough to resume, or to rebuild a working
archive from what remains.

**Rebuild mode is destructive.** The source archive is progressively shrunk and cannot be
restored in full. That is the trade: the space back, the archive gone. Standard mode exists for
when the archive matters more.

## Supported formats

| Format | Standard | In-place |
|---|---|---|
| ZIP / ZIP64 / JAR / APK | yes | yes (stored and deflate) |
| TAR (uncompressed) | yes | yes |
| 7z (non-solid) | yes | yes* |
| 7z (solid) | yes | no |
| TAR.GZ / TGZ / GZ | yes | no |

\* depends on the archive layout and what the destination supports. Encrypted ZIP and 7z
archives are supported; the password is kept in memory and sealed with a device-bound key if
the journal has to store it for a resume.

## Privacy

No account, no analytics, no network calls except the update check. The app never uploads a
file name, a path, or an archive. Backup is disabled so extraction journals — which describe
your file layout — never leave the device.

## Credits

Inspired by the progressive in-place extraction concept demonstrated by
[HatchZip](https://github.com/Fabiannez/HatchZip) by xevrion. Wise Rebuild is an independent
Android implementation.

Apache License 2.0. The full attribution record for the project and every bundled library is in
`NOTICE` and `THIRD_PARTY_NOTICES.md`.
