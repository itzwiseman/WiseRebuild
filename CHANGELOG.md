# Changelog

What changed for the person using the app. Internal work is not listed here — for that, see
[Git commits](https://github.com/itzwiseman/WiseRebuild/commits/main).

## Unreleased

### Added
- **X-ray** in the explorer: the archive as a grid of tiles instead of rows, sorted by what
  each file is, with real image thumbnails. Tap any tile to open it the same way a row does.
- **Trim**: tick entries in the explorer and write a new ZIP without them. Nothing is
  unpacked and the original archive is not touched — the compressed bytes of the entries you
  keep are copied straight across, so a 4 GB archive is rewritten at disk speed. Encrypted
  archives and other formats are declined with a line in the log for now.
- Extraction shows a **byte tape** instead of a smooth bar — the run as a row of cells, so the
  head is visible between whole-entry updates.
- In rebuild mode the progress card now shows the archive **draining**: the bytes still on disk
  against the bytes it started with, live.
- **Rescue** on a broken archive. When a ZIP will not open because its central directory is
  damaged or truncated, the error card offers to rebuild it from the local file headers — every
  entry is re-read, checked against its own CRC, and written to a fresh ZIP. The damaged file is
  only ever read. Encrypted and unverifiable entries are counted and skipped rather than copied.

### Changed
- Display type is now Sora, bundled with the app, used for every title and heading; body copy
  keeps the system face so long text stays native. A bundled OFL notice lives in
  `docs/THIRD_PARTY_NOTICES.md`.
- The bottom dock has its own glyph set — a tray with the arrow going in, the arrow coming
  out, an archive grid, and a journal clock — instead of the Material archive icons every
  extractor uses.
- Every surface added since 1.3.0 — Convert, Trim, the overwrite prompt, rescue, the saved
  password screen — is translated into all 32 languages the app ships with, instead of falling
  back to English in the middle of a translated screen.

## 1.3.0 — 2026-12-05

### Added
- Encrypted archives can remember their password. Enter it once with **Remember this
  archive's password** ticked and the field is already filled the next time that archive is
  selected, including when it arrives from a share sheet. Passwords are sealed with the Android
  keystore, keyed by archive name and size so a different file with the same name does not
  inherit one, and **Settings → Permissions → Saved archive passwords** lists how many are
  held and can forget them all.

### Fixed
- Extracting the same archive twice no longer replaces files without asking. Before the first
  byte is written, Wise Rebuild now checks the destination folder and, if it already holds
  files this archive would write over, asks once — **Replace** or **Keep existing** — instead
  of reporting success over the top of the old contents. In a shared batch, keeping the
  existing folder skips just that archive and carries on with the rest.

## 1.2.0 — 2026-12-05

### Added
- Sharing several archives at once now works. They queue up: the first opens for review, and
  after one Extract tap the rest run on their own with the same folder and mode. Stop ends the
  batch and discards what is left, and picking a different archive by hand does the same.
- The explorer can unpack a selection. Tick entries in an archive and the selection bar now
  carries an **Unpack N** action that extracts only those, in standard mode, leaving the rest
  of the archive alone.
- Archives inside archives open. Tap a `.zip`, `.7z`, `.tar`, `.apk` or `.jar` entry and the
  explorer descends into it through a cached copy; a **Parent archive** crumb walks back out
  without touching the outer file.

### Fixed
- RAR is gone from the create picker, the share sheet, and the open-with list. It was offered
  in all three, but no RAR decoder was ever linked in, so a `.rar` file failed with a message
  about corruption that pointed at the wrong culprit. Opening one now says plainly that RAR
  is not supported and that the app reads ZIP, TAR and 7z.
- Split archives no longer ask you to reassemble them by hand. Selecting the `.zip.001` volume
  merges the siblings, and the verifier now names a missing volume instead of giving an
  instruction the app was already carrying out.

## 1.1.15 — 2026-12-05

### Changed
- New launcher icon: a white W on the app's blue, replacing the tray-and-arrow mark. Same
  geometry in the adaptive icon, the splash screen, and the notification icon.
- New look: warm neutral surfaces, rounder cards, heavier titles — the Xiaomi HyperOS
  direction rather than the previous iOS-style sheet.
- The bottom bar floats again as a capsule above the content instead of sitting flush
  against the window edge.
- Two download channels. **Release** is the signed stable build; **Development** is the
  pre-release rebuilt on every push. The in-app updater only ever offers release builds.

### Fixed
- A resume journal can no longer leave the archive password readable on disk. It is sealed
  with a key held by the device keystore, and journals are excluded from cloud backup.

## 1.0.0 — 2026-12-04

First build.

### Extract
- **Rebuild mode** unpacks an archive in place, freeing space as it goes, so peak storage is
  roughly the largest single file rather than the archive plus its contents.
- **Standard mode** extracts without touching the source archive.
- **Crash-safe resume.** Each completed entry is CRC32-verified and committed to a journal
  before the source is trimmed, so an interrupted extraction resumes from the last verified
  file instead of starting over.
- **Storage planner** estimates the peak space a rebuild needs and checks it against the free
  space you actually have before anything is written.
- **Restore Remaining ZIP** rebuilds the unextracted remainder of an interrupted ZIP/ZIP64
  archive in place.
- **Verify before rebuild** — a structural quick check, plus a full streaming CRC32 pass when
  you want certainty.
- Supports ZIP/ZIP64/JAR/APK, TAR, non-solid 7z, and TAR.GZ/TGZ for standard extraction.
  Encrypted ZIP and 7z archives work with a password.

### Browse and manage
- Archive preview before extracting.
- File browser with folders, large-file warnings, and multi-select.
- Hex viewer.
- Compression (Pack Studio).
- Extraction history.
- Persistent I/O console.

### App
- In-app updater that checks stable releases, verifies the download, and hands it to the
  system installer.
- Optional All Files Access, in addition to the standard folder picker.
- Dark and light themes, five accent colours.
- 30+ languages, including regional Portuguese and Chinese variants.
- Onboarding with permission cards.

Apache License 2.0. Bundled-library attribution is in `THIRD_PARTY_NOTICES.md`.
