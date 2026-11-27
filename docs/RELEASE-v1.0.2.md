# FilePocket v1.0.2

**Version name:** 1.0.2 · **versionCode:** 36 · **Package:** com.filepocket.app · **Minimum:** Android 8.0 / API 26

## Changes

- The default language now follows the primary device language: Korean for Korean devices, English for all other languages.
- Settings → Language / 한국어 offers Use device language, English and 한국어. Manual selections remain saved and take priority; automatic mode restores device-based selection.
- Existing explicit English/Korean selections are preserved when updating. Installations without an explicit selection adopt the device-based default.
- The in-app user-guide link opens the Korean manual when the app uses Korean, and the English manual otherwise.
- English and Korean documentation reflects the new default.

## Installation and validation

FilePocket-v1.0.2-build36.apk uses the same release signing key as official v1.0.0 and v1.0.1. Earlier development APKs use a different key and cannot update in place. Uninstalling removes app settings and saved connections.

Build, unit/static checks, version/package and signing verification are performed before publishing. New-install and on-device language-switch GUI validation remain pending; automated tests are not device verification.

[English user guide](USER_GUIDE.md) · [한국어 사용 설명서](USER_GUIDE.ko.md)

## Post-install device check

Language selection, activity relaunch and the Korean manual link were subsequently verified on the current Korean-language tablet. See the [device validation report](VALIDATION-v1.0.2.md) for evidence and limits.
