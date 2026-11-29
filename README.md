# FilePocket

An Android file manager built with **Kotlin and Jetpack Compose**. Browse local storage and HTTPS WebDAV, work in two panes on a tablet, and preview text, Markdown and ZIP archives without leaving the app.

**Android 8.0+ · v1.2.0 / build50 · English / 한국어**

[Download APK](https://github.com/heemoonc/FilePocket/releases/latest) · [English user guide](docs/USER_GUIDE.md) · [한국어 사용 설명서](docs/USER_GUIDE.ko.md) · [한국어 소개](README.ko.md)

## Install

Download `FilePocket-v1.2.0-build50.apk` from [GitHub Releases](https://github.com/heemoonc/FilePocket/releases). Confirm installation in Android. Official APKs are release builds with debugging disabled.

Official v1.0.0 and later releases use the same signing key and can update each other. Development builds up to build33 use a different key and cannot be overwritten by an official APK. Record any needed settings and connection information before switching; uninstalling removes app data. Do not uninstall just to try an update.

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
- Previous development builds were tested on one tablet in full, split and floating windows. Build36 language defaults and switching were verified on the current Korean-language tablet, including activity relaunch and the Korean user-guide link; see the [device validation report](docs/VALIDATION-v1.0.2.md). Build45 checkbox appearance was checked during selected/unselected PDF downloads on the current tablet in light theme; see the [limited device report](docs/VALIDATION-v1.0.11.md). Build46 collapse controls were checked in light/dark themes on the current tablet ([report](docs/VALIDATION-v1.0.12.md)). Build50 adds WebDAV media streaming and connection-name breadcrumbs; playback and seeking in a real player require installation and device verification. This does not cover all GUI or file-operation scenarios. Other Android/OEM versions, TalkBack, maximum system font size, actual SAF ZIP extraction and near-limit archives need further testing.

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
