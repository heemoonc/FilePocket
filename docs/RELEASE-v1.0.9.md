# FilePocket v1.0.9

**Version name:** 1.0.9 · **versionCode:** 43 · **Package:** com.filepocket.app

- Keep WebDAV row checkboxes at a stable 48 dp size while busy. Disable interaction with `enabled` instead of removing the callback, which changed the Material component’s layout footprint and file-name wrapping.
- Display connected WebDAV progress and cancellation in the existing toolbar row rather than appending a variable-height footer below the file list.
- Reserve a constant 4 dp progress line and retain explicit list scroll state. Delayed feedback avoids flashing a progress indicator for operations that complete in under 200 ms; interaction is disabled immediately while busy.
- Keep Android’s external-app chooser and normal app transitions unchanged.

Release build, existing unit tests and lint are checked before publishing. On the current device before this update, an image tap reached Android’s app chooser and folder navigation succeeded; these observations do not verify the new layout or establish that every reported visual effect had the same cause. Build43’s busy/idle row bounds, viewport and rapid/slow request behavior require installation and device testing. Other Android versions, large fonts, themes and window sizes are not covered by that observation.

[English user guide](USER_GUIDE.md) · [한국어 사용 설명서](USER_GUIDE.ko.md)
