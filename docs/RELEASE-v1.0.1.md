# FilePocket v1.0.1

**Version name:** 1.0.1 · **versionCode:** 35 · **Package:** com.filepocket.app · **Minimum:** Android 8.0 / API 26

## Changes

- English is the default language, independently of the device language.
- Switch between English and Korean in Settings → Language / 한국어. The choice is saved.
- Translated menus, dialogs, settings, accessibility labels, file-operation feedback, WebDAV errors, TXT/Markdown and ZIP viewer controls.
- File names, server names and document content remain unchanged. Navigation/filter identifiers are independent of the display language.
- English README and full user guide, with Korean versions linked alongside them.
- Settings links to the user guide and GitHub Releases.

## Install and signing

Download FilePocket-v1.0.1-build35.apk and SHA256SUMS.txt from this release. It is signed with the same release key as v1.0.0; official v1.0.0 installations can update in place. Earlier development builds (build33 or lower) use a different key and cannot be updated with an official APK. Uninstalling clears app data; record necessary settings before switching.

Certificate SHA-256: `4b2a60d7973990e8c4f9d7440d265e55e758d0a6fda8e6f763910426fd73a946`

## Validation

Build35 validation passed: signed release build; 136 unit tests (0 failures/errors/skips); Android lint (0 errors, 28 warnings and 3 informational findings); package/version and APK v2 signature checks. The release APK's fresh installation and English/Korean device GUI checks are pending; previous development-build tablet results do not count as verification of this language update. Other Android/OEM versions are not verified.

See the [user guide](USER_GUIDE.md) and [README limitations](../README.md#current-limitations) for supported operations and size limits.
