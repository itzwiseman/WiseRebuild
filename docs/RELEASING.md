# Releasing WiseRebuild

This guide walks the repository maintainer through generating a permanent Android release signing key, configuring GitHub Actions secrets, building and verifying a signed release APK, and publishing an official GitHub Release for **WiseRebuild** (`com.wiserebuild.app`).

---

## 0. How the two build channels work

There are exactly two things a build can be, and only one of them is a GitHub Release:

| Channel | Workflow | Output | Where |
| :--- | :--- | :--- | :--- |
| Development | `latest-apk.yml` (every push) | workflow artifact, debug-signed | run page → *Artifacts* |
| Official | `release-apk.yml` (manual) | GitHub Release, `latest` | `/releases/latest` |

Deleting the pre-release indirection keeps the releases page honest: a user opening it sees one download and cannot pick a debug build by mistake. The in-app updater reads `/releases/latest`, which also means a development build is never offered as an update. If a release is ever published as a draft or pre-release, `latest` keeps pointing at whatever was published before it — check that the row says **Latest** after publishing.

**Signing note.** `v1.1.15` was built by `latest-apk.yml` and is therefore debug-signed — there is no release keystore in Actions yet. When the first release-key-signed build ships, Android sees a different certificate and requires one uninstall before updates resume on the new key.

**Publishing without a keystore.** Until those secrets exist, `latest-apk.yml` also accepts a manual `official_version` input: dispatch it with `1.1.15` and it builds the same debug-signed APK, stamps that `versionName`, and publishes or replaces the `v1.1.15` release with `latest` set. That is the path used to ship the new launcher icon into 1.1.15 without minting a new version. Once signing secrets are configured, use `release-apk.yml` instead — it produces the properly signed build.

---

## 1. Critical Signing Key Warning

> **IMPORTANT — Keep Your Release Keystore Permanent and Backed Up:**
>
> Android identifies application updates by combining the `applicationId` (`com.wiserebuild.app`) with the cryptographic certificate used to sign the APK.
>
> - **Never lose or rotate your release keystore** unless absolutely unavoidable. If a future APK is signed with a different key, Android will reject in-place updates (`INSTALL_FAILED_UPDATE_INCOMPATIBLE`), forcing every user to uninstall the app before installing the new version.
> - **Never commit `.jks` or `.keystore` files, Base64 keystore dumps, or passwords to Git.** Keep your keystore outside the repository directory and store multiple encrypted offline backups.

---

## 2. Generate a Permanent Release Keystore Locally

Use `keytool` (included with JDK 17+) to generate a single permanent release keystore on your local machine **outside** the repository folder.

### Windows (PowerShell or Command Prompt)

```powershell
mkdir "$HOME\AndroidKeystores" -Force

keytool -genkeypair `
  -v `
  -keystore "$HOME\AndroidKeystores\wiserebuild-release.jks" `
  -storetype PKCS12 `
  -alias upload `
  -keyalg RSA `
  -keysize 4096 `
  -validity 10000 `
  -dname "CN=Wise Rebuild, OU=Android, O=WiseRebuild, C=IN"
```

### Linux / macOS

```bash
mkdir -p "$HOME/.android-keystores"
chmod 700 "$HOME/.android-keystores"

keytool -genkeypair \
  -v \
  -keystore "$HOME/.android-keystores/wiserebuild-release.jks" \
  -storetype PKCS12 \
  -alias upload \
  -keyalg RSA \
  -keysize 4096 \
  -validity 10000 \
  -dname "CN=Wise Rebuild, OU=Android, O=WiseRebuild, C=IN"
```

When prompted:
1. Enter a strong **keystore password** (`ANDROID_KEYSTORE_PASSWORD`).
2. Enter the **key password** (`ANDROID_KEY_PASSWORD`) — for PKCS12 keystores, use the same password as the keystore password.
3. Verify the generated certificate fingerprint:
   ```bash
   keytool -list -v -keystore "$HOME/.android-keystores/wiserebuild-release.jks" -alias upload
   ```

---

## 3. Back Up the Keystore Safely

Before configuring CI or building a release, back up all of the following in a trusted password manager and an offline encrypted backup:

- The `.jks` keystore file (`wiserebuild-release.jks`)
- Keystore password (`ANDROID_KEYSTORE_PASSWORD`)
- Key alias (`ANDROID_KEY_ALIAS`, e.g., `upload`)
- Key password (`ANDROID_KEY_PASSWORD`)
- Certificate SHA-256 fingerprint (from `keytool -list -v`)

---

## 4. Base64-Encode the Keystore & Configure GitHub Actions Secrets

The automated release workflow (`.github/workflows/release-apk.yml`) expects four repository secrets in **GitHub → Settings → Secrets and variables → Actions → New repository secret**:

| Secret Name | Value |
| :--- | :--- |
| `ANDROID_KEYSTORE_BASE64` | Single-line Base64 string of `wiserebuild-release.jks` |
| `ANDROID_KEYSTORE_PASSWORD` | Your keystore password |
| `ANDROID_KEY_ALIAS` | Your key alias (for example, `upload`) |
| `ANDROID_KEY_PASSWORD` | Your key password |

### Encode the Keystore on Windows PowerShell

Run the following command in PowerShell to copy the single-line Base64 string directly to your clipboard (without creating a lingering plaintext file in the repo):

```powershell
[Convert]::ToBase64String([IO.File]::ReadAllBytes("$HOME\AndroidKeystores\wiserebuild-release.jks")) | Set-Clipboard
```

Paste the clipboard contents into the `ANDROID_KEYSTORE_BASE64` secret in GitHub.

### Encode the Keystore on Linux / macOS

```bash
base64 -w 0 "$HOME/.android-keystores/wiserebuild-release.jks"
# Or on macOS:
base64 -i "$HOME/.android-keystores/wiserebuild-release.jks" | tr -d '\n'
```

Copy the single-line output into the `ANDROID_KEYSTORE_BASE64` secret in GitHub.

---

## 5. Update `versionName` and `versionCode` Before Each Release

Before triggering a release, check `defaultConfig` in `app/build.gradle.kts`:

```kotlin
defaultConfig {
    applicationId = "com.wiserebuild.app"
    minSdk = 24
    targetSdk = 36
    versionCode = 2
    versionName = "1.1.0"
}
```

For each new release:
1. Increment `versionCode` by at least `+1` (must always be a strictly increasing integer so Android permits upgrading over older installations).
2. Update `versionName` (for example, `"1.0.0"` for `v1.0.0`, `"1.1.0"` for `v1.1.0`).
3. Commit and push the version bump to `main`.

> **Note:** The release workflow automatically checks that the `version_tag` input (such as `v1.0.0`) matches `versionName` (`"1.0.0"`) in `app/build.gradle.kts` and fails early if they do not match or if the tag/release already exists.

---

## 6. Run the Automated Release Workflow

1. Open the repository on GitHub and go to **Actions → Release Signed WiseRebuild APK**.
2. Click **Run workflow** on the `main` branch.
3. Enter the **Release version tag** (for example, `v1.0.0`).
4. Leave **Mark draft release as a pre-release** unchecked for stable releases (or check it for beta/RC builds).
5. Click **Run workflow**.

What the workflow does automatically:
- Validates that all four signing secrets are present and non-empty.
- Verifies that `version_tag` matches `versionName` in `app/build.gradle.kts` and does not overwrite an existing Git tag or GitHub Release.
- Decodes `ANDROID_KEYSTORE_BASE64` into temporary runner storage (`$RUNNER_TEMP`), builds and signs the release APK via `./gradlew :app:assembleRelease --stacktrace`, and deletes the temporary keystore in an `always()` cleanup step.
- Renames the signed APK to `WiseRebuild-latest.apk` so the download URL stays stable across versions.
- Verifies the cryptographic APK signature (`v1`/`v2`/`v3`) using Android SDK `apksigner verify --verbose --print-certs`.
- Generates `WiseRebuild-latest.apk.sha256`.
- Uploads both files as workflow artifacts and creates a **Draft GitHub Release** containing `WiseRebuild-latest.apk` and `WiseRebuild-latest.apk.sha256`.
- Writes the release body from the `CHANGELOG.md` section matching `versionName`, so the notes users read are the user-facing changelog and nothing else.

---

## 7. Verify the Signed APK and Checksum Locally

Before publishing the draft release to users:

1. Open the draft release under **GitHub → Releases** (or download the `WiseRebuild-Release-<version_tag>` workflow artifact).
2. Download both `WiseRebuild-latest.apk` and `WiseRebuild-latest.apk.sha256`.
3. Verify the SHA-256 checksum:
   - **Windows PowerShell:**
     ```powershell
     Get-FileHash .\WiseRebuild-latest.apk -Algorithm SHA256
     Get-Content .\WiseRebuild-latest.apk.sha256
     ```
   - **Linux / macOS:**
     ```bash
     sha256sum --check WiseRebuild-latest.apk.sha256
     ```
4. Verify the signing certificate with `apksigner`:
   ```bash
   apksigner verify --verbose --print-certs WiseRebuild-latest.apk
   ```
   Confirm that the printed `Signer #1 certificate SHA-256 digest` matches your permanent release keystore fingerprint.

---

## 8. Install and Test on a Real Android Device

1. Copy `WiseRebuild-latest.apk` to a physical Android device (or install via `adb install -r WiseRebuild-latest.apk`).
2. If a previous signed release is already installed, verify that the new APK installs cleanly as an **in-place update** without requiring uninstall.
3. Smoke-test core flows:
   - First-launch onboarding and theme selection
   - Persistent folder permission grant in Settings
   - Standard Mode and Rebuild Mode extraction on a sample `.zip` archive
   - Pack Studio archive creation
   - About section GitHub link and Open-source licenses

---

## 9. Publish the Draft GitHub Release

Once you have verified the APK on a real device:

1. Go to **https://github.com/itzwiseman/WiseRebuild/releases**.
2. Click **Edit** on the draft release (`WiseRebuild v1.0`).
3. Review the release title, release notes, and attached assets (`WiseRebuild-latest.apk` and `WiseRebuild-latest.apk.sha256`).
4. Click **Publish release**.
5. Once published, GitHub creates the tag (`v1.0`) and, because the release is not marked pre-release, moves `latest` to it — so `https://github.com/itzwiseman/WiseRebuild/releases/latest/download/WiseRebuild-latest.apk` serves this build.
