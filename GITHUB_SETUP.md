# LiteKeys — Free Phone-Only APK Build & Release Guide

Everything in this project is configured to build, test, sign, and publish **LiteKeys APKs for free in the cloud** using GitHub Actions and GitHub Releases—no PC, no Android Studio, and no paid hosting required.

---

## 1. Push LiteKeys to a Public GitHub Repository

1. Create a free account at [github.com](https://github.com) if you don't have one.
2. In AI Studio, use the **GitHub** button to push this project to a **new Public repository** (public repositories get **unlimited free GitHub Actions minutes**).
   - Recommended repository name: `LiteKeys`

---

## 2. Enable GitHub Actions Release Permissions (One-Time Setup)

Open your repository in Chrome on your phone (or switch Chrome to **Desktop site** if buttons are hidden):

1. Tap **Settings** → **Actions** → **General**.
2. Scroll down to **Workflow permissions**.
3. Select **Read and write permissions**.
4. Tap **Save**.

This allows the workflow `.github/workflows/android-build.yml` to create GitHub Releases and attach your APK files automatically.

---

## 3. Run Your First Cloud APK Build (No Tag Needed Yet)

1. Tap the **Actions** tab in your repository.
2. Select **LiteKeys Android Build & Release**.
3. Tap **Run workflow** → **Run workflow** (it also runs automatically on every push to `main`).
4. Wait ~3–5 minutes for the green checkmark.
5. Open the completed run → scroll to **Artifacts** → download `LiteKeys-v1.0.0-b1-preview`.
6. Unzip the downloaded file on your phone and tap the `.apk` to install and test it!

---

## 4. Publish a Public Release (Creates Permanent Download Links)

Whenever you're ready to release a new version:

1. **Edit `version.properties`** right inside GitHub on your phone:
   - `1.0.0` (versionCode `1`) → First release
   - `1.0.1` (versionCode `2`) → Bug fix
   - `1.1.0` (versionCode `3`) → New features
   - `2.0.0` (versionCode `4`) → Major update
   - Always increase `versionCode` by at least `+1`. Never reuse an older `versionCode`.
2. Commit the change to `main`.
3. **Create a version tag** matching `version.properties` (for example, `v1.0.0`):
   - In GitHub mobile/browser: tap **Releases** → **Draft a new release** → **Choose a tag** → type `v1.0.0` → **Create new tag: v1.0.0 on publish** → leave the body blank (GitHub Actions fills it automatically!) → tap **Publish release** *(or create the tag under **Code** → **Tags** → **Create tag**)*.
4. GitHub Actions automatically runs tests, builds the APK, generates release notes with your SHA-256 checksum, and attaches the APK to that release!

> **Note:** If you create a tag like `v1.0.1` without updating `version.properties`, the workflow automatically uses the tag version and increments `versionCode` safely so it never reuses a previous number.

---

## 5. Enable Signed Production Releases (Optional, Strongly Recommended)

Without signing secrets, tagged releases are clearly labeled **Preview — Unsigned** and marked as prereleases so they are never mistaken for production builds.

To publish **signed production APKs** so Android lets users update seamlessly without uninstalling first:

1. **Generate a private upload keystore** once (free on Android using **Termux** from F-Droid — no PC needed):
   ```sh
   pkg install openjdk-17 coreutils
   keytool -genkeypair -v -keystore my-upload-key.jks \
     -alias upload -keyalg RSA -keysize 2048 -validity 10000
   base64 -w 0 my-upload-key.jks > keystore.b64.txt
   ```
   - Save `my-upload-key.jks` and your passwords safely in a password manager/cloud backup. **Never commit `.jks` or `.b64.txt` files to GitHub.**
   - Keep `-alias upload` because `app/build.gradle.kts` expects alias `upload`.

2. **Add 3 encrypted GitHub Secrets** in your repo:
   - Go to **Settings** → **Secrets and variables** → **Actions** → **New repository secret**.
   - Create:
     - `KEYSTORE_BASE64` — paste the entire text inside `keystore.b64.txt`
     - `STORE_PASSWORD` — your keystore password
     - `KEY_PASSWORD` — your key password (same password if you pressed Enter when prompted)

3. Next time you publish a `v*` tag (e.g. `v1.0.0`), GitHub Actions automatically builds and verifies a **Signed Production Release** APK and marks it as **Latest**!

---

## 6. Download Links Reference

Replace `YOUR_USER/YOUR_REPO` with your GitHub username and repository name:

- **Latest Release Page:**
  `https://github.com/YOUR_USER/YOUR_REPO/releases/latest`
- **Direct Latest APK Download** (for signed release `v1.0.0`):
  `https://github.com/YOUR_USER/YOUR_REPO/releases/latest/download/LiteKeys-v1.0.0-release-signed.apk`
- **Version-Specific Release Page:**
  `https://github.com/YOUR_USER/YOUR_REPO/releases/tag/v1.0.0`
- **Version-Specific Direct APK Download:**
  `https://github.com/YOUR_USER/YOUR_REPO/releases/download/v1.0.0/LiteKeys-v1.0.0-release-signed.apk`
- **Test Build Artifacts (for every push to `main`):**
  `https://github.com/YOUR_USER/YOUR_REPO/actions`

---

## 7. How the In-App Update System Works

- Open LiteKeys and scroll to **About & Updates**.
- GitHub Actions automatically embeds your repository name (`owner/repo`) into every APK it builds.
- Tap **Check for Updates** to fetch the latest version number and release notes from GitHub's free public API.
- LiteKeys **never** downloads or installs APKs silently—tapping **Open GitHub Release** opens the official release page in your browser so you can review and install updates safely yourself.
