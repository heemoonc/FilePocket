# FilePocket

An Android file manager built with **Kotlin and Jetpack Compose**. Browse local storage and HTTPS WebDAV, work in two panes on a tablet, preview text, Markdown and ZIP archives, and stream WebDAV media to a compatible player.

**Android 8.0+ · v1.2.0 / build50 · English / 한국어**

[Download APK](https://github.com/heemoonc/FilePocket/releases/latest) · [English user guide](docs/USER_GUIDE.md) · [한국어 사용 설명서](docs/USER_GUIDE.ko.md) · [한국어 소개](README.ko.md)

## Screenshots

**Phone proportion: one pane at a time. Tablet: two panes with a shared copy queue.**

<p>
<a href="docs/images/phone-shaped-window-ko.png"><img src="docs/images/phone-shaped-window-ko.png" width="240" alt="FilePocket in a phone-shaped portrait window with one pane and compact navigation" /></a>
<a href="docs/images/tablet-two-pane-en.jpg"><img src="docs/images/tablet-two-pane-en.jpg" width="620" alt="FilePocket tablet layout with two panes and a shared copy queue" /></a>
</p>

The portrait image shows a real narrow tablet window with the Korean UI, cropped to the window bounds (990 × 1768, approximately 9:16). It illustrates the single-pane layout; it is not a physical-phone compatibility test. The landscape capture shows both panes and the same queued file in each. In narrow windows, use **1 / 2** to switch panes.

| Markdown preview | ZIP contents and extraction |
| --- | --- |
| ![Built-in Markdown reader showing headings, lists, a table and code](docs/images/markdown-preview-en.jpg) | ![ZIP popup showing folders, a README file and an Extract button](docs/images/zip-preview-en.jpg) |

<details>
<summary>Dark theme and app settings</summary>

![Floating settings dialog with appearance choices and settings categories](docs/images/settings-dark-en.jpg)

</details>

Actual tablet captures from **v1.1.1 / build48**, using sample files. Landscape captures use the English app UI; the portrait capture uses Korean. The latest release is v1.2.0 / build50; these images illustrate the core interface, not verification of newer streaming features. The red phone-control button belongs to the capture tool. [Capture details](docs/images/README.md).

## Recent updates

- **WebDAV media streaming:** play audio/video and seek without downloading the whole file. Requires a compatible player and server byte-range support. Media streaming has no 256 MiB file-size limit; other viewers keep their documented limits.
- **Readable connection paths:** WebDAV breadcrumbs start with the saved connection name.
- **Name conflicts:** local copy/move/paste and WebDAV file transfers propose an editable `name(1).extension`, advancing to the next available number. Existing files are kept.

## Install

Download `FilePocket-v1.2.0-build50.apk` from [GitHub Releases](https://github.com/heemoonc/FilePocket/releases). Confirm installation in Android. Official APKs are release builds with debugging disabled.

Official v1.0.0 and later releases use the same signing key and can update each other. Development builds up to build33 use a different key and cannot be overwritten by an official APK. Record any needed settings and connection information before switching; uninstalling removes app data. Do not uninstall just to try an update.

## Quick start

1. Open **Home → Internal storage** and grant access if requested.
2. Open a destination folder in the other pane. Choose **Copy** on a source item, then **Paste here** in either pane. Dragging to the opposite folder opens a confirmation before copying.
3. For a server, choose **Home → New WebDAV connection**, test the address, then connect. Save a named connection to return to it from the sidebar.
4. Tap TXT/MD/ZIP for built-in viewing, or audio/video on WebDAV to launch a compatible streaming player.

## Features

- Home groups storage, WebDAV and favorites as direct destinations; Home is first in the sidebar.
- Browse local files and folders; copy, move, rename, delete and create folders.
- Two independent panes, a shared local copy/move queue, and cross-pane drag to the current folder or a specific folder, with edge scrolling; pane collapse/restore, favorites and a compact sidebar.
- Search the current folder; filter by type; sort by name, modification date or size in either direction; list and thumbnail views.
- HTTPS WebDAV connection testing, saved profiles, explicit ports, file upload/download and folder creation.
- WebDAV audio/video streaming with seeking through a temporary read-only URI; credentials stay inside FilePocket.
- TXT and Markdown viewer with Text/Markdown modes, tables, lists, code, quotes, text sizing and encoding selection.
- ZIP contents in a popup, folder navigation and whole-archive extraction into a new local folder.
- Light, dark and system appearance; English and Korean; permission settings and offline third-party licenses.

The layout follows the **available app window width**, including split-screen and floating windows. At least 900 dp is required for simultaneous panes; narrower windows show one pane with navigation controls.

## Language

By default, the app uses **Korean when the primary device language is Korean**, and **English for all other device languages**. Open **Settings → Language / 한국어** to choose **Use device language**, **English** or **한국어**. An explicit choice overrides the device language and is saved. Select Use device language to restore automatic selection. File names, server names, passwords and document contents are never translated.

## Permissions and data

All files access allows browsing shared storage. You may also connect individual folders through Android's system folder picker (SAF). Android-protected areas and other apps' private data remain restricted.

WebDAV connects to the HTTPS server you specify. Passwords you choose to save are protected using Android Keystore. No advertising or analytics SDK is included. TXT/MD content is read into memory; ZIP previews use temporary app cache. The viewer does not execute HTML or automatically load external images.

## Current limitations

- No remote folder transfers, remote rename, move or deletion.
- TXT/MD files: up to 2 MiB. Markdown rendering implements a subset, not full CommonMark/GFM.
- ZIP files: up to 256 MiB; 20,000 entries including intermediate folders; each extracted file up to 512 MiB; total extraction up to 1 GiB. Additional path and metadata bounds apply.
- Whole ZIP extraction only. No opening files directly inside ZIP, selected extraction, encrypted ZIP, 7z/RAR or all legacy filename encodings.
- Failed/cancelled extraction removes its newly created incomplete folder when possible. Provider failures may prevent cleanup; the remaining folder is reported.
- Streaming depends on HTTP byte ranges and player codec support. After FilePocket process loss, reopen the media file.

## Validation status

Release build50 passed **207 JVM unit tests** and Android lint with **0 errors** (33 warnings and 5 informational findings). Real player playback and seeking on build50 still require installed-device validation. The screenshots above are real build48 UI captures and do not establish streaming compatibility. See the [build50 validation report](docs/VALIDATION-v1.2.0.md). Other Android/OEM versions and all accessibility/file-provider scenarios are not covered by these checks.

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
- [v1.2.0 release notes](docs/RELEASE-v1.2.0.md) · [v1.0.2 release notes](docs/RELEASE-v1.0.2.md) · [v1.0.1 release notes](docs/RELEASE-v1.0.1.md) · [v1.0.0 release notes](docs/RELEASE-v1.0.0.md)
- Open **Settings → Open-source licenses** for complete offline license texts.
- [Library notices](app/src/main/assets/open-source-libraries.json), [Apache 2.0](app/src/main/assets/APACHE-2.0.txt), [MPL 2.0](app/src/main/assets/MPL-2.0.txt), [Gradle Wrapper license](WRAPPER-LICENSE.txt)
- A license for the project's own source has not yet been designated. Publishing this repository does not grant an additional license to code beyond the included third-party licenses.
