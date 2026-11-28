# FilePocket v1.0.3

**Version name:** 1.0.3 · **versionCode:** 37 · **Package:** com.filepocket.app · **Minimum:** Android 8.0 / API 26

## Changes

- Home is the first sidebar destination, including when the sidebar is collapsed to icons.
- A pane at Home is titled Home rather than Storage.
- Home presents Storage, WebDAV and Favorites as separate groups with dividers and direct destination rows.
- Internal storage, available external/USB storage, saved WebDAV profiles, an unsaved active WebDAV connection and favorites are listed where available.
- Each Home shortcut opens in the pane containing that Home. The other pane keeps its current location.
- The expanded sidebar follows the same Storage → WebDAV → Favorites order, with WebDAV connection actions inside its group.
- Empty states, folder access and new connection actions remain available; English and Korean are supported.

## Installation and validation

FilePocket-v1.0.3-build37.apk uses the same release signing key as official v1.0.0–v1.0.2 and can update those installations. Development builds with a different signature cannot update in place. Uninstalling clears app settings and saved connections.

Release build, existing unit tests and Android lint are checked before publishing. The changed Home/sidebar GUI and per-pane destination actions require a build37 installation for real-device validation; older device results do not verify this new layout.

[English user guide](USER_GUIDE.md) · [한국어 사용 설명서](USER_GUIDE.ko.md)
