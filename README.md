# FilePocket

An Android file manager built with **Kotlin and Jetpack Compose**. Browse local storage, HTTPS WebDAV, SMB, FTP/FTPS and SFTP, work in two panes on a tablet, preview text, Markdown and ZIP archives, and stream WebDAV media to a compatible player.

**Android 8.0+ · v1.4.0 / build73 · English / 한국어**

[Download APK](https://github.com/heemoonc/FilePocket/releases/latest) · [English user guide](docs/USER_GUIDE.md) · [한국어 사용 설명서](docs/USER_GUIDE.ko.md) · [한국어 소개](README.ko.md)

## Screenshots

**Phone proportion: one pane at a time. Tablet: a list and SVG thumbnails side by side.**

<p>
<a href="docs/images/phone-build61-en.png"><img src="docs/images/phone-build61-en.png" width="240" alt="FilePocket narrow portrait window with one pane, compact navigation and file type icons" /></a>
<a href="docs/images/tablet-build61-en.jpg"><img src="docs/images/tablet-build61-en.jpg" width="620" alt="FilePocket tablet with a compact expanded sidebar, local file list and SVG thumbnail grid" /></a>
</p>

Actual **v1.3.9 / build61** captures, taken on 2026-12-07 with the English app UI and public sample files. The portrait image is a real narrow tablet window cropped to its bounds (**990 × 1767**, approximately 9:16), not a physical-phone compatibility test. In the current phone layout, open the navigation drawer and use **1 / 2** to switch panes. The tablet capture shows both panes.

| Markdown preview | ZIP contents and extraction |
| --- | --- |
| ![Built-in Markdown reader showing headings, lists, a table and code](docs/images/markdown-build61-en.jpg) | ![ZIP popup showing a folder, README file and Extract button](docs/images/zip-build61-en.jpg) |

<details>
<summary>Dark theme and app settings</summary>

![Floating settings dialog with appearance choices and settings categories](docs/images/settings-build61-en.jpg)

</details>

These build61 captures predate the build62–73 toolbar, update-screen and grid fixes. The red phone-control button belongs to the capture tool. [Capture details](docs/images/README.md).

## Recent updates

- **More server protocols:** SMB 2/3, FTP, explicit/implicit FTPS and password-authenticated SFTP, with FTPS certificate/hostname validation and SSH host-key approval.
- **Cloud scope:** Google Drive, OneDrive and Dropbox use official-app Android document providers only when those providers offer folder access. Native OAuth login and direct cloud API adapters are not implemented. [Connection and registration guide](docs/NETWORK-CONNECTIONS.md).

- **Adaptive view modes:** phones and windows below 600 dp switch between List and Grid. Wider windows retain Details. A saved Details choice displays as List when narrowed and returns when widened unless you change the view.

- **Pane switching:** expanded navigation places Pane 1 and Pane 2 side by side in one row, with the active pane highlighted. The compact rail retains vertical numeric controls.

- **Phone gallery layout:** windows below 600 dp use a navigation drawer, a compact toolbar and up to three thumbnail columns. Raster previews fill square cells by cropping; filenames and file sizes occupy one line each. Tablet rails and dual panes remain available on wider windows.

- **Cleaner collection header:** removed the persistent Android indexing explanation while retaining the folder breadcrumb.
- **Minimal grid controls:** a 16 dp filled checkbox and 14 dp menu dots, inset 4 dp from the top and side edges, overlay the thumbnail corners without large backgrounds. Independent 48 dp touch targets are retained; a fine outline keeps the controls visible over bright and dark images.

- **Phone grid:** two columns fit from 212 dp of pane content; wider panes gain more columns.
- **View state:** the button depicts the current view; tap to cycle and long-press to see the next action. The top overflow menu aligns to the right.

- **In-app update checks:** compare the installed and latest public builds before opening a browser. Distinguishes an available update, up-to-date installation, a build ahead of the public release, and check failures. Newer releases offer Download update and What's new; downloaded APK installation stays under your control.
- **Phone toolbar:** navigation stays on one row. Buttons that do not fit move into the file menu while preserving 48 dp touch targets; wide panes retain all actions.

- **Denser navigation:** Storage (+), Network (+) and Favorites; Images, Videos and New files under Storage. Tap the logo or app title to collapse, and the compact logo to expand. Logo alignment stays fixed.
- **Saved display choices:** pane layout, active pane, sorting and view modes survive relaunches. New panes default to modification date, descending.
- **File previews:** category colors and extension badges, APK app icons with an Android fallback, brighter yellow folders, and local/SAF raster and SVG thumbnails in list, grid and details views.
- **Refresh:** foreground automatic folder refresh and a manual toolbar refresh button; local folder browsing avoids redundant storage enumeration.
- **View button:** tap to cycle List → Large icons / Thumbnails → Details.
- **WebDAV media streaming:** play and seek in a compatible external player without fully downloading the media. Saved connection names appear in breadcrumbs, and name conflicts propose an editable numbered filename.

## Install

Download `FilePocket-v1.4.0-build73.apk` from [GitHub Releases](https://github.com/heemoonc/FilePocket/releases). Confirm installation in Android. Official APKs are release builds with debugging disabled.

Official v1.0.0 and later releases use the same signing key and can update each other. Development builds up to build33 use a different key and cannot be overwritten by an official APK. Record any needed settings and connection information before switching; uninstalling removes app data. Do not uninstall just to try an update.

## Quick start

1. Open **Home → Internal storage** and grant access if requested.
2. Open a destination folder in the other pane. Choose **Copy** on a source item, then **Paste here** in either pane. Dragging to the opposite folder opens a confirmation before copying.
3. For a server, choose **Home → Network → +**, test the address, then connect. Save a named connection to return to it from the sidebar.
4. Tap TXT/MD/ZIP for built-in viewing, or audio/video on WebDAV to launch a compatible streaming player.

## Features

- Home groups Storage, Network and Favorites as direct destinations; Home is first in the sidebar.
- Browse local files and folders; copy, move, rename, delete and create folders.
- Two independent panes, a shared local copy/move queue, and cross-pane drag to the current folder or a specific folder, with edge scrolling; pane collapse/restore, favorites and a compact sidebar.
- Home/sidebar groups: Storage (+, Images, Videos, New files), Network (+) and Favorites.
- Search the current folder; filter by type; sort by name, modification date or size in either direction; list, thumbnail and details views (tap the view button to cycle).
- HTTPS WebDAV, SMB 2/3, FTP, explicit/implicit FTPS and SFTP connection testing, saved profiles, file upload/download and folder creation.
- WebDAV audio/video streaming with seeking through a temporary read-only URI; credentials stay inside FilePocket.
- TXT and Markdown viewer with Text/Markdown modes, tables, lists, code, quotes, text sizing and encoding selection.
- ZIP contents in a popup, folder navigation and whole-archive extraction into a new local folder.
- Foreground automatic refresh plus a manual refresh button; saved layout, sorting and view preferences.
- Local/SAF image and SVG thumbnails in every view; category/extension icons and APK app icons.
- Light, dark and system appearance; English and Korean; permission settings and offline third-party licenses.

The layout follows the **available app window width**, including split-screen and floating windows. At least 900 dp is required for simultaneous panes; narrower windows show one pane with navigation controls.

## Language

By default, the app uses **Korean when the primary device language is Korean**, and **English for all other device languages**. Open **Settings → Language / 한국어** to choose **Use device language**, **English** or **한국어**. An explicit choice overrides the device language and is saved. Select Use device language to restore automatic selection. File names, server names, passwords and document contents are never translated.

## Permissions and data

All files access allows browsing shared storage. You may also connect individual folders through Android's system folder picker (SAF). Android-protected areas and other apps' private data remain restricted.

Update checks contact the public GitHub releases API only when requested, without account credentials or automatic downloads. Network connections contact the servers you specify. HTTPS WebDAV and FTPS validate certificates; plain FTP is unencrypted. Passwords you choose to save are protected using Android Keystore. No advertising or analytics SDK is included. TXT/MD content is read into memory; ZIP previews use temporary app cache. The viewer does not execute HTML or automatically load external images.

## Current limitations

- No remote folder transfers, remote rename, move or deletion.
- TXT/MD files: up to 2 MiB. Markdown rendering implements a subset, not full CommonMark/GFM.
- ZIP files: up to 256 MiB; 20,000 entries including intermediate folders; each extracted file up to 512 MiB; total extraction up to 1 GiB. Additional path and metadata bounds apply.
- Whole ZIP extraction only. No opening files directly inside ZIP, selected extraction, encrypted ZIP, 7z/RAR or all legacy filename encodings.
- Failed/cancelled extraction removes its newly created incomplete folder when possible. Provider failures may prevent cleanup; the remaining folder is reported.
- Streaming depends on protocol-specific range reads and player codec support; WebDAV requires HTTP byte ranges. After FilePocket process loss, reopen the media file.

## Validation status

Build73 passed **270 JVM tests** and lint with **0 errors**, 42 warnings and 4 informational findings. Tablet checks verified the installed version, SFTP host-key approval, listing and TXT viewing. Actual SMB NAS transfers, cloud-account end-to-end access, physical phones and other Android versions remain unverified. See the [v1.4.0 validation report](docs/VALIDATION-v1.4.0.md). Screenshots remain build61 captures.

## Build

Requires JDK 17, Android SDK 35 and internet access. The Gradle Wrapper is included.

```sh
./gradlew assembleDebug testDebugUnitTest lintDebug
./gradlew assembleRelease testReleaseUnitTest lintRelease
```

Release APKs are unsigned unless signing is configured. Official private keys are not included. To sign with your own key, create a properties file **outside the repository** and set `FILEPOCKET_SIGNING_PROPERTIES` to its absolute path:

```properties
storeFile=/absolute/private/path/release.p12
storePassword=YOUR_PRIVATE_PASSWORD
keyAlias=YOUR_KEY_ALIAS
keyPassword=YOUR_PRIVATE_PASSWORD
```

For an ARM64 Android development environment that supplies its own aapt2, pass `-Pandroid.aapt2FromMavenOverride=/absolute/path/to/aapt2`. Standard desktop builds do not need this option.

## Documentation and licenses

- [User guide](docs/USER_GUIDE.md) · [한국어 사용 설명서](docs/USER_GUIDE.ko.md)
- [v1.3.11 release notes](docs/RELEASE-v1.3.11.md) · [v1.3.9 release notes](docs/RELEASE-v1.3.9.md) · [v1.2.0 release notes](docs/RELEASE-v1.2.0.md) · [v1.0.2 release notes](docs/RELEASE-v1.0.2.md) · [v1.0.1 release notes](docs/RELEASE-v1.0.1.md) · [v1.0.0 release notes](docs/RELEASE-v1.0.0.md)
- Open **Settings → Open-source licenses** for complete offline license texts.
- [Library notices](app/src/main/assets/open-source-libraries.json), [Apache 2.0](app/src/main/assets/APACHE-2.0.txt), [MPL 2.0](app/src/main/assets/MPL-2.0.txt), [Gradle Wrapper license](WRAPPER-LICENSE.txt)
- A license for the project's own source has not yet been designated. Publishing this repository does not grant an additional license to code beyond the included third-party licenses.
