# FilePocket v1.0.4

**Version name:** 1.0.4 · **versionCode:** 38 · **Package:** com.filepocket.app · **Minimum:** Android 8.0 / API 26

## Changes

- Remove the redundant WebDAV connect/add action from the expanded and compact sidebars. Saved profiles remain available; create connections from **Home → New WebDAV connection** or the WebDAV pane menu.
- ZIP extraction destination selection now uses an internal folder dialog for local and remote archives, with storage roots, breadcrumbs, folder navigation, refresh, cancellation and an explicit **Select this folder** button.
- Only readable, writable folders can be selected. Selection does not create files until confirmed. Stale asynchronous navigation results cannot replace a newer destination.
- Rename folder-grant actions to **Connect additional storage**. Android’s system picker is used only for obtaining new folder/provider access; Android still controls permissions.
- Use the available app viewport for the new dialog, including split-screen windows. English and Korean labels are provided.

## Installation and validation

FilePocket-v1.0.4-build38.apk uses the same release signing key as official v1.0.0–v1.0.3 and supports an in-place update.

Release build, unit tests and Android lint are checked before publishing. Picker state tests cover navigation, cancellation, denied/read-only destinations, provider errors and stale results. These are automated state tests, not device GUI verification. The new dialog, provider grants and extraction destination flow require installation and real-device testing. Existing ZIP extraction safety limits remain in effect.

[English user guide](USER_GUIDE.md) · [한국어 사용 설명서](USER_GUIDE.ko.md)
