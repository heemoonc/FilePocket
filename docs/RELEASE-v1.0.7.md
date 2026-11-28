# FilePocket v1.0.7

**Version name:** 1.0.7 · **versionCode:** 41 · **Package:** com.filepocket.app

- Register FilePocket as an Android USB mass-storage attachment handler, including composite card readers with storage interfaces. Other USB classes are not claimed.
- USB host hardware is optional; devices without USB host support can still install the app.
- Handle cold launches and new USB intents in an existing top activity. Refresh storage and show Home in the active pane when idle. Preserve running tasks and the other pane.
- Android controls the launch chooser, permission prompt and any **Always open** default. FilePocket does not change another app’s defaults or claim direct USB interfaces.
- The OS may show a chooser instead of a single-app confirmation. If another app is already the default, its system default must be cleared manually to choose FilePocket.

The app continues to browse OS-mounted volumes with existing storage access. USB attachment permission alone does not grant filesystem access. There is no raw USB filesystem driver in this release. Mount timing still uses the automatic media-state refresh added in v1.0.6.

Release build, unit tests and lint are checked before publishing. Tests cover storage class/interface matching. Actual USB attachment, system chooser/default persistence and warm/cold activity behavior require build41 installation and physical-device verification.

[Android USB host documentation](https://developer.android.com/develop/connectivity/usb/host) · [English user guide](USER_GUIDE.md) · [한국어 사용 설명서](USER_GUIDE.ko.md)
